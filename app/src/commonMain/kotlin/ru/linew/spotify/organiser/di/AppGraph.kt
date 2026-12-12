package ru.linew.spotify.organiser.di

import io.ktor.client.HttpClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.qualifier.named
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.koin.dsl.onClose
import ru.linew.spotify.organiser.feature.auth.SpotifyAuthStore
import ru.linew.spotify.organiser.feature.auth.SpotifyAuthStore.Companion.REDIRECT_URI
import ru.linew.spotify.organiser.feature.auth.di.authModule
import ru.linew.spotify.organiser.feature.onboarding.OnboardingStore
import ru.linew.spotify.organiser.feature.onboarding.data.DefaultOnboardingStore
import ru.linew.spotify.organiser.network.SpotifyAccountsApi
import ru.linew.spotify.organiser.network.SpotifyLibraryApi
import ru.linew.spotify.organiser.network.SpotifyPlaybackApi
import ru.linew.spotify.organiser.network.platformHttpClient
import ru.linew.spotify.organiser.network.spotifyWebClient
import ru.linew.spotify.organiser.reviewcore.data.LocalReviewSettings
import ru.linew.spotify.organiser.reviewcore.data.SpotifyLibraryMetadata
import ru.linew.spotify.organiser.reviewcore.data.SpotifyLikedTracks
import ru.linew.spotify.organiser.reviewcore.data.SpotifyTrackPlayer
import ru.linew.spotify.organiser.reviewcore.domain.LikedTracksRepository
import ru.linew.spotify.organiser.reviewcore.domain.ReviewSettingsRepository
import ru.linew.spotify.organiser.reviewcore.domain.ReviewStorage
import ru.linew.spotify.organiser.reviewcore.domain.TrackPlayer
import ru.linew.spotify.organiser.reviewcore.presentation.DefaultReviewStore
import ru.linew.spotify.organiser.reviewcore.presentation.ReviewSessionStore

class AppGraph internal constructor(
    onboardingCompleted: Boolean,
    session: PlatformSession,
    readReviewSettings: () -> String?,
    saveReviewSettings: (String) -> Unit,
    private val storage: ReviewStorage,
    saveOnboardingCompletion: () -> Unit,
) {
    constructor(
        onboardingCompleted: Boolean,
        secureStorage: SecureSessionStorage,
        readReviewSettings: () -> String?,
        saveReviewSettings: (String) -> Unit,
        history: HistoryStorage,
        saveOnboardingCompletion: () -> Unit,
    ) : this(
        onboardingCompleted,
        PlatformSession(
            redirectUri = REDIRECT_URI,
            read = { withContext(Dispatchers.Default) { secureStorage.read().ifEmpty { null } } },
            write = { value -> withContext(Dispatchers.Default) { secureStorage.write(value) } },
        ),
        readReviewSettings,
        saveReviewSettings,
        history.reviewStorage(),
        saveOnboardingCompletion = saveOnboardingCompletion,
    )

    internal val onboarding: OnboardingStore = DefaultOnboardingStore(onboardingCompleted, saveOnboardingCompletion)

    private val application = koinApplication {
        modules(
            networkModule,
            authModule(session.read, session.write, session.redirectUri),
            module {
                single<ReviewSettingsRepository> {
                    LocalReviewSettings(readReviewSettings, saveReviewSettings, live = true)
                }
                single<TrackPlayer> {
                    SpotifyTrackPlayer(
                        SpotifyPlaybackApi(get()),
                        get<SpotifyAuthStore>()::permitsPlayback
                    )
                }
                single { SpotifyLibraryApi(get()) }
                single<LikedTracksRepository> { SpotifyLikedTracks(get()) }
                single { SpotifyLibraryMetadata(get()) }
                single<ReviewSessionStore> {
                    DefaultReviewStore(
                        get(),
                        get(),
                        metadata = get<SpotifyLibraryMetadata>(),
                        writer = get<SpotifyLibraryMetadata>(),
                        storage = storage,
                    )
                }
            },
        )
    }

    internal val koin
        get() = application.koin

    internal val auth: SpotifyAuthStore
        get() = koin.get()

    internal val review: ReviewSessionStore
        get() = koin.get()

    fun finishSpotifyLogin(callback: String) = auth.complete(callback)

    fun spotifyBrowserClosed() = auth.browserClosed()

    fun close() {
        application.close()
        storage.history.close()
    }

    private companion object {
        const val SPOTIFY_TRANSPORT = "spotifyTransport"

        val networkModule = module {
            val transport = named(SPOTIFY_TRANSPORT)
            single(transport) { platformHttpClient() } onClose { it?.close() }
            single { SpotifyAccountsApi(get(transport)) }
            single {
                get<HttpClient>(transport).spotifyWebClient(get<SpotifyAuthStore>()::tokenForRequest)
            } onClose { it?.close() }
        }
    }
}
