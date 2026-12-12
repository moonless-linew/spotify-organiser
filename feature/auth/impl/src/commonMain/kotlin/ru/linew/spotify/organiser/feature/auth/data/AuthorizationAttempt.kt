package ru.linew.spotify.organiser.feature.auth.data

import io.ktor.http.Parameters
import io.ktor.http.URLBuilder
import io.ktor.http.Url
import ru.linew.spotify.organiser.common.tryCatching
import kotlin.io.encoding.Base64
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeSource

internal class AuthorizationAttempt(val state: String, val verifier: String) {
    val deadline = TimeSource.Monotonic.markNow() + 10.minutes

    fun authorizationUrl(registration: SpotifyRegistration, scopes: String): String {
        return URLBuilder(AUTHORIZE_URL)
            .apply {
                parameters.append(RESPONSE_TYPE, CODE)
                parameters.append(CLIENT_ID, registration.clientId)
                parameters.append(REDIRECT_URI, registration.redirectUri)
                parameters.append(SCOPE, scopes)
                parameters.append(STATE, state)
                parameters.append(CODE_CHALLENGE_METHOD, PKCE_METHOD)
                parameters.append(
                    CODE_CHALLENGE,
                    base64Url(sha256(verifier.encodeToByteArray())),
                )
            }
            .buildString()
    }

    fun validatedCallback(
        callback: String,
        redirectUri: String,
    ): Parameters? {
        if (callback.substringBefore('?') != redirectUri || '#' in callback) return null

        return tryCatching { Url(callback).parameters }
            .getOrNull()
            ?.takeIf { it.getAll(STATE)?.singleOrNull() == state }
    }

    companion object {
        private const val STATE_BYTES = 32
        private const val VERIFIER_BYTES = 64
        const val SHA_256 = "SHA-256"
        const val CODE = "code"
        const val SCOPE = "scope"
        private const val RESPONSE_TYPE = "response_type"
        private const val CLIENT_ID = "client_id"
        private const val REDIRECT_URI = "redirect_uri"
        private const val STATE = "state"
        private const val CODE_CHALLENGE = "code_challenge"
        private const val CODE_CHALLENGE_METHOD = "code_challenge_method"
        private const val AUTHORIZE_URL = "https://accounts.spotify.com/authorize"
        private const val PKCE_METHOD = "S256"

        fun base64Url(bytes: ByteArray) =
            Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT).encode(bytes)

        fun create() =
            AuthorizationAttempt(
                base64Url(randomBytes(STATE_BYTES)),
                base64Url(randomBytes(VERIFIER_BYTES)),
            )
    }
}
