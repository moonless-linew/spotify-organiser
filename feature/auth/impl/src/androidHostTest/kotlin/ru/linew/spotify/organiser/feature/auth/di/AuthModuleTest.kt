package ru.linew.spotify.organiser.feature.auth.di

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import ru.linew.spotify.organiser.feature.auth.SpotifyAuthStore
import ru.linew.spotify.organiser.feature.auth.data.DefaultSpotifyAuthStore
import ru.linew.spotify.organiser.network.SpotifyAccountsApi
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertSame

@OptIn(ExperimentalCoroutinesApi::class)
class AuthModuleTest {
    @Test
    fun loginAndNetworkResolveTheSameSession() = runTest {
        val client = HttpClient(MockEngine { error(UNEXPECTED_REQUEST) })
        val app = koinApplication {
            modules(
                module { single { SpotifyAccountsApi(client) } },
                authModule(read = { null }, write = {}),
            )
        }
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))

        try {
            val store = app.koin.get<SpotifyAuthStore>()
            runCurrent()

            assertSame(store, app.koin.get<DefaultSpotifyAuthStore>())
            assertFalse(store.state.value.restoring)
            assertFalse(store.state.value.signedIn)
        } finally {
            app.close()
            Dispatchers.resetMain()
            client.close()
        }
    }

    private companion object {
        const val UNEXPECTED_REQUEST = "Empty storage should not trigger a network request"
    }
}
