package ru.linew.spotify.organiser.ui.icons

enum class StorySymbol(internal val path: String) {
    Shuffle(StoryPath.SHUFFLE),
    Library(StoryPath.LIBRARY),
    Swipe(StoryPath.SWIPE),
    Playlist(StoryPath.PLAYLIST),
    Gestures(StoryPath.GESTURES)
}

private object StoryPath {
    const val SHUFFLE =
        "M3 6h2c6 0 8 12 14 12h2m-3-3 3 3-3 3 M3 18h2c2 0 3.5-1.5 5-3.5 M14 9.5C15.5 7.5 17 6 19 6h2l-3-3m3 3-3 3"
    const val LIBRARY =
        "M9 17V6l11-2v11 M9 8l11-2 M9 17a3 2.5 0 1 1-6 0a3 2.5 0 1 1 6 0 M20 15a3 2.5 0 1 1-6 0a3 2.5 0 1 1 6 0"
    const val SWIPE =
        "M12 20S2 14 2 8.5C2 3 9 2 12 7c3-5 10-4 10 1.5C22 14 12 20 12 20Z"
    const val PLAYLIST =
        "M3 5h13 M3 10h10 M3 15h5 M16 17V9l5-1 M16 17a3 2.5 0 1 1-6 0a3 2.5 0 1 1 6 0"
    const val GESTURES =
        "M4 6h5m5 0h6 M4 12h9m5 0h2 M4 18h3m5 0h8 M9 4v4h5V4Z M13 10v4h5v-4Z M7 16v4h5v-4Z"
}
