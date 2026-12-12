package ru.linew.spotify.organiser.feature.auth

import io.ktor.http.URLBuilder
import io.ktor.http.Url
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.put
import org.koin.dsl.module
import org.koin.dsl.onClose
import ru.linew.spotify.organiser.network.SpotifyAccountsApi
import ru.linew.spotify.organiser.network.SpotifyGrantExpired
import ru.linew.spotify.organiser.strings.Res
import ru.linew.spotify.organiser.strings.ResourceText
import ru.linew.spotify.organiser.strings.allow_access
import ru.linew.spotify.organiser.strings.consent_library
import ru.linew.spotify.organiser.strings.interrupted
import ru.linew.spotify.organiser.strings.login_failed
import ru.linew.spotify.organiser.strings.missing_client
import ru.linew.spotify.organiser.strings.missing_code
import ru.linew.spotify.organiser.strings.restore_failed
import ru.linew.spotify.organiser.strings.revoked
import kotlin.io.encoding.Base64
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

private const val REFRESH_WINDOW_SECONDS = 30
private const val STATE_BYTES = 32
private const val VERIFIER_BYTES = 64

internal const val LIBRARY_SCOPES =
    "user-library-read user-library-modify playlist-read-private " +
        "playlist-modify-private playlist-modify-public ugc-image-upload"

private const val PLAYBACK_SCOPES = "user-modify-playback-state user-read-playback-state"
private const val REQUESTED_SCOPES = "$LIBRARY_SCOPES $PLAYBACK_SCOPES"

private fun permitsLibrary(granted: String?) =
    granted.orEmpty().split(" ").containsAll(LIBRARY_SCOPES.split(" "))

const val REDIRECT_URI = "ru.linew.spotify.organiser.auth://spotify/callback"

internal expect fun randomBytes(size: Int): ByteArray

internal expect fun sha256(bytes: ByteArray): ByteArray

internal fun base64Url(bytes: ByteArray) =
    Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT).encode(bytes)

fun authModule(
    read: suspend () -> String?,
    write: suspend (String?) -> Unit,
    redirectUri: String = REDIRECT_URI,
) = module {
    single {
        SpotifyAuthStore(SpotifyRegistration(SPOTIFY_CLIENT_ID, redirectUri), get(), read, write)
    } onClose { it?.close() }
}

@OptIn(ExperimentalTime::class)
class SpotifyAuthStore
internal constructor(
    private val registration: SpotifyRegistration,
    private val accounts: SpotifyAccountsApi,
    private val read: suspend () -> String?,
    private val write: suspend (String?) -> Unit,
    private val scope: CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
    private val now: () -> Long = { Clock.System.now().epochSeconds },
) {

    private val mutableState = MutableStateFlow(AuthState(restoring = true))
    val state = mutableState.asStateFlow()
    private var pending: AuthorizationAttempt? = null
    private val lock = Mutex()
    private var session: SpotifySession? = null
    val permitsPlayback: Boolean get() = session?.scopes.orEmpty().split(" ").containsAll(PLAYBACK_SCOPES.split(" "))

    private var pendingSave = false
    private val restoration =
        scope.launch {
            try {
                val saved = read()?.let { Json.parseToJsonElement(it).jsonObject }
                if (saved != null && saved["clientId"]?.jsonPrimitive?.content == registration.clientId) {
                    val scopes = saved["scope"]?.jsonPrimitive?.content
                    if (!permitsLibrary(scopes)) {
                        mutableState.value =
                            AuthState(error = ResourceText(Res.string.consent_library))
                        return@launch
                    }
                    val access = saved.getValue("access").jsonPrimitive.content
                    val refresh = saved.getValue("refresh").jsonPrimitive.content
                    require(access.isNotBlank() && refresh.isNotBlank())
                    session =
                        SpotifySession(
                            access,
                            refresh,
                            saved.getValue("expires").jsonPrimitive.long,
                            requireNotNull(scopes),
                        )
                }
                mutableState.value = AuthState(signedIn = session != null)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutableState.value = AuthState(error = ResourceText(Res.string.restore_failed))
            }
        }

    private suspend fun save(value: SpotifySession) {
        write(
            buildJsonObject {
                put("clientId", registration.clientId)
                put("access", value.access)
                put("refresh", value.refresh)
                put("scope", value.scopes)
                put("expires", value.expires)
            }
                .toString()
        )
    }

    suspend fun tokenForRequest(rejected: String?): String {
        restoration.join()
        return lock.withLock {
            val current = checkNotNull(session) { "Spotify sign-in required" }
            if (pendingSave) {
                save(current)
                pendingSave = false
            }
            if (current.expires > now() + REFRESH_WINDOW_SECONDS && current.access != rejected) {
                return@withLock current.access
            }

            val result =
                try {
                    accounts.refresh(registration.clientId, current.refresh)
                } catch (e: SpotifyGrantExpired) {
                    session = null
                    mutableState.value = AuthState(error = ResourceText(Res.string.revoked))
                    write(null)
                    throw e
                }
            val scopes = result.scope ?: current.scopes
            if (!permitsLibrary(scopes)) {
                session = null
                mutableState.value = AuthState(error = ResourceText(Res.string.consent_library))
                write(null)
                throw SpotifyGrantExpired()
            }
            val replacement =
                SpotifySession(
                    result.value,
                    result.refreshToken ?: current.refresh,
                    now() + result.lifetimeSeconds,
                    scopes,
                )
            session = replacement
            pendingSave = true
            save(replacement)
            pendingSave = false
            replacement.access
        }
    }

    suspend fun signOut(): Boolean {
        restoration.join()
        return lock.withLock {
            try {
                write(null)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                return@withLock false
            }
            pending = null
            pendingSave = false
            session = null
            mutableState.value = AuthState()
            true
        }
    }

    fun begin(): String? {
        if (
            mutableState.value.restoring ||
            mutableState.value.exchanging ||
            mutableState.value.signedIn
        ) {
            return null
        }
        return if (registration.clientId.isBlank()) {
            mutableState.value = AuthState(error = ResourceText(Res.string.missing_client))
            null
        } else {
            startAuthorization()
        }
    }

    private fun startAuthorization(): String {
        val attempt =
            AuthorizationAttempt(
                base64Url(randomBytes(STATE_BYTES)),
                base64Url(randomBytes(VERIFIER_BYTES)),
            )
        pending = attempt
        mutableState.value = AuthState()
        return URLBuilder("https://accounts.spotify.com/authorize")
            .apply {
                parameters.append("response_type", "code")
                parameters.append("client_id", registration.clientId)
                parameters.append("redirect_uri", registration.redirectUri)
                parameters.append("scope", REQUESTED_SCOPES)
                parameters.append("state", attempt.state)
                parameters.append("code_challenge_method", "S256")
                parameters.append(
                    "code_challenge",
                    base64Url(sha256(attempt.verifier.encodeToByteArray())),
                )
            }
            .buildString()
    }

    fun browserClosed() {
        if (pending != null) {
            pending = null
            mutableState.value = AuthState(error = ResourceText(Res.string.interrupted))
        }
    }

    fun complete(callback: String) {
        val attempt = pending ?: return
        val params = validatedCallback(callback, attempt) ?: return
        pending = null
        val code = params.getAll("code")?.singleOrNull()
        when {
            attempt.deadline.hasPassedNow() || params.contains("error") ->
                mutableState.value = AuthState(error = ResourceText(Res.string.login_failed))
            code.isNullOrBlank() ->
                mutableState.value = AuthState(error = ResourceText(Res.string.missing_code))
            else -> exchangeCode(code, attempt)
        }
    }

    private fun validatedCallback(
        callback: String,
        attempt: AuthorizationAttempt,
    ): io.ktor.http.Parameters? {
        if (callback.substringBefore('?') != registration.redirectUri || '#' in callback) return null
        return runCatching { Url(callback).parameters }
            .getOrNull()
            ?.takeIf { it.getAll("state")?.singleOrNull() == attempt.state }
    }

    private fun exchangeCode(code: String, attempt: AuthorizationAttempt) {
        mutableState.value = AuthState(exchanging = true)
        scope.launch {
            try {
                val result = accounts.exchange(registration.clientId, registration.redirectUri, code, attempt.verifier)
                lock.withLock {
                    val scopes = result.scope ?: REQUESTED_SCOPES
                    if (!permitsLibrary(scopes)) {
                        mutableState.value =
                            AuthState(error = ResourceText(Res.string.allow_access))
                        return@withLock
                    }
                    val value =
                        SpotifySession(
                            result.value,
                            requireNotNull(result.refreshToken),
                            now() + result.lifetimeSeconds,
                            scopes,
                        )
                    save(value)
                    session = value
                    pendingSave = false
                    mutableState.value = AuthState(signedIn = true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutableState.value = AuthState(error = ResourceText(Res.string.login_failed))
            }
        }
    }

    internal fun close() {
        scope.cancel()
        pending = null
    }
}
