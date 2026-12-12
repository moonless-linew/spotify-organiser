package ru.linew.spotify.organiser

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.browser.customtabs.CustomTabsIntent
import ru.linew.spotify.organiser.navigation.App

class MainActivity : ComponentActivity() {
    private val graph get() = (application as SpotifyOrganiserApplication).graph

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleCallback(intent)
        setContent { App(graph, ::openSpotifyLogin) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleCallback(intent)
    }

    private fun handleCallback(intent: Intent) {
        if (intent.action == Intent.ACTION_VIEW) intent.dataString?.let(graph::finishSpotifyLogin)
    }

    private fun openSpotifyLogin(url: String) {
        try {
            CustomTabsIntent.Builder().build().launchUrl(this, Uri.parse(url))
        } catch (_: ActivityNotFoundException) {
            graph.spotifyBrowserClosed()
        }
    }
}
