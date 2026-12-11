<img src="shared/ui/src/commonMain/composeResources/files/icons/stack-vinyl.svg" width="112" height="112" alt="Spotify Organiser logo">

# Spotify Organiser

I built this because my Spotify Liked Songs had grown to around 2,000 tracks. Shuffle could jump from Frank Sinatra to something I barely remembered saving. Sorting it all into playlists meant searching for the same songs again. Spotify Organiser puts each track on a card so I can review my library one swipe at a time.

This is a personal project I work on for fun and to learn **Kotlin Multiplatform (KMP)**. The Android, iOS, desktop and web apps share the review logic in Kotlin and the screens in Compose Multiplatform.

## Run locally

Use JDK 21. Add `spotifyClientId` from your Spotify Developer Dashboard to the root `local.properties`. [Configuration example](local.properties.example)

| Platform | Build or run | Spotify redirect URI |
| --- | --- | --- |
| Android | `./gradlew :androidApp:assembleDebug` | `ru.linew.spotify.organiser.auth://spotify/callback` |
| iOS | Open `iosApp/SpotifyOrganiser.xcodeproj` in Xcode | `ru.linew.spotify.organiser.auth://spotify/callback` |
| Desktop | `./gradlew :app:run` | `http://127.0.0.1:43821/spotify/callback` |
| Web | `./gradlew :app:wasmJsBrowserDistribution` | `http://127.0.0.1:8080/` |

Register the URI for each platform you run. For local web development, run `python3 -m http.server 8080 --bind 127.0.0.1 --directory app/build/dist/wasmJs/productionExecutable` and open `http://127.0.0.1:8080/`.

[MIT License](LICENSE)
