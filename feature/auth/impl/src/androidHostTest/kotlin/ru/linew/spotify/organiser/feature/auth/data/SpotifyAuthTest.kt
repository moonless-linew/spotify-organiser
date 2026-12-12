package ru.linew.spotify.organiser.feature.auth.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import ru.linew.spotify.organiser.feature.auth.SpotifyAuthStore.Companion.REDIRECT_URI
import ru.linew.spotify.organiser.feature.auth.data.AuthorizationAttempt.Companion.base64Url
import ru.linew.spotify.organiser.feature.auth.data.DefaultSpotifyAuthStore.Companion.LIBRARY_SCOPES
import ru.linew.spotify.organiser.network.SpotifyAccountsApi
import ru.linew.spotify.organiser.network.spotifyWebClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SpotifyAuthTest {
    @Test
    fun challengeMatchesRfc7636() {
        val verifier = "dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"
        assertEquals(
            "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM",
            base64Url(sha256(verifier.encodeToByteArray())),
        )
    }

    @Test
    fun onlyTheMatchingCallbackCanExchangeOnceAndRestoreASession() = runTest {
        val redirect = "http://127.0.0.1:43821/spotify/callback"
        var calls = 0
        var verifier = ""
        val client =
            HttpClient(
                MockEngine { request ->
                    calls++
                    assertEquals("https://accounts.spotify.com/api/token", request.url.toString())
                    val form = (request.body as FormDataContent).formData
                    assertEquals("issued-code", form["code"])
                    assertEquals(redirect, form["redirect_uri"])
                    verifier = assertNotNull(form["code_verifier"])
                    respond(
                        """{"access_token":"test-token","token_type":"Bearer",
                        "expires_in":60,"refresh_token":"test-refresh"}"""
                    )
                }
            )
        try {
            var saved: String? = null
            fun newStore() =
                DefaultSpotifyAuthStore(
                    SpotifyRegistration("test-client", redirect),
                    SpotifyAccountsApi(client),
                    { saved },
                    { saved = it },
                    backgroundScope,
                )
            val store = newStore()
            runCurrent()
            val request = Url(assertNotNull(store.begin())).parameters
            assertEquals(
                setOf(
                    "user-library-read",
                    "user-library-modify",
                    "playlist-read-private",
                    "playlist-modify-private",
                    "playlist-modify-public",
                    "ugc-image-upload",
                    "user-modify-playback-state",
                    "user-read-playback-state",
                ),
                request["scope"]?.split(" ")?.toSet(),
            )
            assertEquals(redirect, request["redirect_uri"])
            val state = assertNotNull(request["state"])
            store.complete("$redirect?state=wrong&code=ignored")
            store.complete("other://spotify/callback?state=$state&code=ignored")
            assertFalse(store.state.value.exchanging)
            assertEquals(0, calls)
            val callback = "$redirect?state=$state&code=issued-code"
            store.complete(callback)
            assertTrue(store.state.value.exchanging)
            store.complete(callback)
            store.state.first { it.signedIn }
            assertEquals(1, calls)
            assertEquals(request["code_challenge"], base64Url(sha256(verifier.encodeToByteArray())))
            assertEquals("test-token", store.tokenForRequest(null))
            val restored = newStore()
            restored.state.first { it.signedIn }
            assertEquals("test-token", restored.tokenForRequest(null))
            assertTrue(restored.permitsPlayback)
            assertTrue(restored.signOut())
            assertNull(saved)
            assertFalse(restored.state.value.signedIn)
            assertFailsWith<IllegalStateException> { restored.tokenForRequest(null) }
            val restarted = newStore()
            restarted.state.first { !it.restoring }
            assertFalse(restarted.state.value.signedIn)
            assertEquals(1, calls)
        } finally {
            client.close()
        }
    }

    @Test
    fun oldLibraryOnlySessionAsksForPlaylistConsent() = runTest {
        val raw = HttpClient(MockEngine { error("Refresh cannot extend permissions") })
        try {
            val store =
                DefaultSpotifyAuthStore(
                    SpotifyRegistration("test"),
                    SpotifyAccountsApi(raw),
                    { """{"clientId":"test","access":"a","refresh":"r","expires":1000}""" },
                    {},
                    backgroundScope,
                )
            runCurrent()
            assertFalse(store.state.value.signedIn)
            assertNotNull(store.state.value.error)
            assertTrue(
                "playlist-read-private" in
                    Url(assertNotNull(store.begin())).parameters["scope"].orEmpty()
            )
        } finally {
            raw.close()
        }
    }

    @Test
    fun deniedAndCancelledAttemptsCanBeRetried() = runTest {
        val client = HttpClient(MockEngine { error("Unexpected token exchange") })
        try {
            var saved: String? = null
            fun newStore() =
                DefaultSpotifyAuthStore(
                    SpotifyRegistration("test-client"),
                    SpotifyAccountsApi(client),
                    { saved },
                    { saved = it },
                    backgroundScope,
                )
            val store = newStore()
            runCurrent()
            val state = Url(assertNotNull(store.begin())).parameters["state"]
            store.complete("$REDIRECT_URI?state=$state&error=access_denied")
            assertNotNull(store.state.value.error)
            val second = Url(assertNotNull(store.begin())).parameters["state"]
            assertTrue(state != second)
            store.browserClosed()
            store.complete("$REDIRECT_URI?state=$second&code=late-code")
            assertFalse(store.state.value.exchanging)
            assertNull(saved)
        } finally {
            client.close()
        }
    }

    @Test
    fun webClientSharesRefreshRotatesTokensAndOnlyAuthorizesSpotify() = runTest {
        var saved: String? =
            """{"clientId":"test","access":"expired","refresh":"r1","expires":50,"scope":"$LIBRARY_SCOPES"}"""
        var now = 100L
        var refreshes = 0
        var apiCalls = 0
        var rejectNext = false
        var revoke = false
        val raw =
            HttpClient(
                MockEngine { request ->
                    if (request.url.host == "accounts.spotify.com") {
                        assertNull(request.headers[HttpHeaders.Authorization])
                        val form = (request.body as FormDataContent).formData
                        assertEquals("refresh_token", form["grant_type"])
                        assertEquals("test", form["client_id"])
                        assertEquals(if (refreshes == 0) "r1" else "r2", form["refresh_token"])
                        delay(10)
                        refreshes++
                        when {
                            revoke ->
                                respond("""{"error":"invalid_grant"}""", HttpStatusCode.BadRequest)
                            refreshes == 1 ->
                                respond(
                                    """{"access_token":"a1","refresh_token":"r2",
                                        "expires_in":120,"token_type":"Bearer"}"""
                                )
                            else ->
                                respond(
                                    """{"access_token":"a2","expires_in":120,"token_type":"Bearer"}"""
                                )
                        }
                    } else {
                        assertEquals("https://api.spotify.com/v1/me/tracks", request.url.toString())
                        assertEquals(
                            if (refreshes == 1) "Bearer a1" else "Bearer a2",
                            request.headers[HttpHeaders.Authorization],
                        )
                        apiCalls++
                        if (rejectNext) {
                            rejectNext = false
                            respond("", HttpStatusCode.Unauthorized)
                        } else {
                            respond("ok")
                        }
                    }
                }
            )
        val store =
            DefaultSpotifyAuthStore(
                SpotifyRegistration("test"),
                SpotifyAccountsApi(raw),
                { saved },
                { saved = it },
                backgroundScope,
                now = { now },
            )
        val client = raw.spotifyWebClient(store::tokenForRequest)
        try {
            listOf(async { client.get("me/tracks") }, async { client.get("me/tracks") }).awaitAll()
            assertEquals(1, refreshes)
            assertEquals(2, apiCalls)
            rejectNext = true
            assertEquals(HttpStatusCode.OK, client.get("me/tracks").status)
            assertEquals(2, refreshes)
            assertEquals(4, apiCalls)
            val invalidUrls = listOf(
                "https://example.com/",
                "http://api.spotify.com/",
                "https://api.spotify.com:8443/",
            )
            for (url in invalidUrls) {
                assertFailsWith<IllegalArgumentException> { client.get(url) }
            }
            assertEquals(4, apiCalls)
            now += 200
            revoke = true
            assertFailsWith<ru.linew.spotify.organiser.network.SpotifyGrantExpired> {
                client.get("me/tracks")
            }
            assertNull(saved)
            assertFalse(store.state.value.signedIn)
        } finally {
            client.close()
            raw.close()
        }
    }
}
