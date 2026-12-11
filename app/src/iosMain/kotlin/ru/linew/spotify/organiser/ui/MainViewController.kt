package ru.linew.spotify.organiser.ui

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController
import ru.linew.spotify.organiser.di.AppGraph

fun mainViewController(graph: AppGraph, openSpotifyLogin: (String) -> Unit): UIViewController =
    ComposeUIViewController {
        App(graph, openSpotifyLogin)
    }
