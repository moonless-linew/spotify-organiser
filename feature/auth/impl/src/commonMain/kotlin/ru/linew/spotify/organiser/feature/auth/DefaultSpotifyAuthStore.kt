package ru.linew.spotify.organiser.feature.auth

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
import org.koin.dsl.bind
import org.koin.dsl.module
import org.koin.dsl.onClose
import ru.linew.spotify.organiser.common.runCatchingCancellable
import ru.linew.spotify.organiser.feature.auth.SpotifyAuthStore.Companion.REDIRECT_URI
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
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

internal expect fun randomBytes(size: Int): ByteArray

internal expect fun sha256(bytes: ByteArray): ByteArray

fun authModule(
    read: suspend () -> String?,
    write: suspend (String?) -> Unit,
    redirectUri: String = REDIRECT_URI,
) = module {
    single {
        val registration = SpotifyRegistration(SpotifyConfig.CLIENT_ID, redirectUri)
        DefaultSpotifyAuthStore(registration, get(), read, write)
    } onClose { it?.close() } bind SpotifyAuthStore::class
}

@OptIn(ExperimentalTime::class)
internal class DefaultSpotifyAuthStore(
    private val registration: SpotifyRegistration,
    private val accounts: SpotifyAccountsApi,
    private val read: suspend () -> String?,
    private val write: suspend (String?) -> Unit,
    private val scope: CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
    private val now: () -> Long = { Clock.System.now().epochSeconds },
) : SpotifyAuthStore {
    private val _state = MutableStateFlow(AuthState(restoring = true))
    override val state = _state.asStateFlow()
    private var pending: AuthorizationAttempt? = null
    private val lock = Mutex()
    private var session: SpotifySession? = null

    override val permitsPlayback: Boolean
        get() = session?.scopes.orEmpty().split(' ').containsAll(PLAYBACK_SCOPES.split(' '))

    private var pendingSave = false
    private val restoration =
        scope.launch {
            runCatchingCancellable {
                val saved = read()?.let { Json.parseToJsonElement(it).jsonObject }
                if (saved != null && saved[SAVED_CLIENT_ID]?.jsonPrimitive?.content == registration.clientId) {
                    val scopes = saved[AuthorizationAttempt.SCOPE]?.jsonPrimitive?.content
                    if (!permitsLibrary(scopes)) {
                        _state.value =
                            AuthState(error = ResourceText(Res.string.consent_library))
                        return@launch
                    }
                    val access = saved.getValue(ACCESS).jsonPrimitive.content
                    val refresh = saved.getValue(REFRESH).jsonPrimitive.content
                    require(access.isNotBlank() && refresh.isNotBlank())
                    session =
                        SpotifySession(
                            access,
                            refresh,
                            saved.getValue(EXPIRES).jsonPrimitive.long,
                            requireNotNull(scopes),
                        )
                }
                _state.value = AuthState(signedIn = session != null)
            }.onFailure {
                _state.value = AuthState(error = ResourceText(Res.string.restore_failed))
            }
        }

    private suspend fun save(value: SpotifySession) {
        write(
            buildJsonObject {
                put(SAVED_CLIENT_ID, registration.clientId)
                put(ACCESS, value.access)
                put(REFRESH, value.refresh)
                put(AuthorizationAttempt.SCOPE, value.scopes)
                put(EXPIRES, value.expires)
            }
                .toString()
        )
    }

    override suspend fun tokenForRequest(rejected: String?): String {
        restoration.join()

        return lock.withLock {
            val current = checkNotNull(session) { LOGIN_REQUIRED }
            if (pendingSave) {
                save(current)
                pendingSave = false
            }
            if (current.expires > now() + REFRESH_WINDOW_SECONDS && current.access != rejected) {
                return@withLock current.access
            }

            val replacement = refreshSession(current)
            session = replacement
            pendingSave = true
            save(replacement)
            pendingSave = false

            replacement.access
        }
    }

    private suspend fun refreshSession(current: SpotifySession): SpotifySession {
        val result =
            runCatchingCancellable {
                accounts.refresh(registration.clientId, current.refresh)
            }.onFailure { failure ->
                if (failure is SpotifyGrantExpired) {
                    invalidateSession(ResourceText(Res.string.revoked))
                }
            }.getOrThrow()

        val scopes = result.scope ?: current.scopes
        if (!permitsLibrary(scopes)) {
            invalidateSession(ResourceText(Res.string.consent_library))
            throw SpotifyGrantExpired()
        }

        return SpotifySession(
            result.value,
            result.refreshToken ?: current.refresh,
            now() + result.lifetimeSeconds,
            scopes,
        )
    }

    private suspend fun invalidateSession(error: ResourceText) {
        session = null
        _state.value = AuthState(error = error)
        write(null)
    }

    override suspend fun signOut(): Boolean {
        restoration.join()

        return lock.withLock {
            runCatchingCancellable { write(null) }.getOrElse { return@withLock false }

            pending = null
            pendingSave = false
            session = null
            _state.value = AuthState()
            true
        }
    }

    override fun begin(): String? {
        if (
            _state.value.restoring ||
            _state.value.exchanging ||
            _state.value.signedIn
        ) {
            return null
        }

        return if (registration.clientId.isBlank()) {
            _state.value = AuthState(error = ResourceText(Res.string.missing_client))
            null
        } else {
            val attempt = AuthorizationAttempt.create()
            pending = attempt
            _state.value = AuthState()

            attempt.authorizationUrl(registration, REQUESTED_SCOPES)
        }
    }

    override fun browserClosed() {
        if (pending != null) {
            pending = null
            _state.value = AuthState(error = ResourceText(Res.string.interrupted))
        }
    }

    override fun complete(callback: String) {
        val attempt = pending ?: return
        val params = attempt.validatedCallback(callback, registration.redirectUri) ?: return

        pending = null
        val code = params.getAll(AuthorizationAttempt.CODE)?.singleOrNull()

        when {
            attempt.deadline.hasPassedNow() || params.contains(ERROR) ->
                _state.value = AuthState(error = ResourceText(Res.string.login_failed))
            code.isNullOrBlank() ->
                _state.value = AuthState(error = ResourceText(Res.string.missing_code))
            else -> exchangeCode(code, attempt)
        }
    }

    private fun exchangeCode(code: String, attempt: AuthorizationAttempt) {
        _state.value = AuthState(exchanging = true)
        scope.launch {
            runCatchingCancellable {
                val result = accounts.exchange(registration.clientId, registration.redirectUri, code, attempt.verifier)

                lock.withLock {
                    val scopes = result.scope ?: REQUESTED_SCOPES
                    if (!permitsLibrary(scopes)) {
                        _state.value =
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
                    _state.value = AuthState(signedIn = true)
                }
            }.onFailure {
                _state.value = AuthState(error = ResourceText(Res.string.login_failed))
            }
        }
    }

    internal fun close() {
        scope.cancel()
        pending = null
    }

    companion object {
        private const val REFRESH_WINDOW_SECONDS = 30
        internal const val LIBRARY_SCOPES =
            "user-library-read user-library-modify playlist-read-private " +
                "playlist-modify-private playlist-modify-public ugc-image-upload"
        private const val PLAYBACK_SCOPES = "user-modify-playback-state user-read-playback-state"
        private const val REQUESTED_SCOPES = "$LIBRARY_SCOPES $PLAYBACK_SCOPES"

        private const val ACCESS = "access"
        private const val REFRESH = "refresh"
        private const val EXPIRES = "expires"
        private const val ERROR = "error"
        private const val SAVED_CLIENT_ID = "clientId"
        private const val LOGIN_REQUIRED = "Spotify sign-in required"

        private fun permitsLibrary(granted: String?) =
            granted.orEmpty().split(' ').containsAll(LIBRARY_SCOPES.split(' '))
    }
}
