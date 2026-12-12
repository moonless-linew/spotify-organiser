<img src="shared/ui/src/commonMain/composeResources/files/icons/stack-vinyl.svg" width="112" height="112" alt="Spotify Organiser logo">

# Spotify Organiser

[![Try it now](docs/media/try-it-now.svg)](https://moonless-linew.github.io/spotify-organiser/)

I usually hit shuffle on my Liked Songs. The tracks don’t always fit the same mood, and some of them I’d happily take out of my collection altogether. Removing one song from Liked Songs takes me three clicks in Spotify. I wanted to do it in one swipe and sort the keepers into playlists while I’m at it.

This is a personal project I work on for fun and to learn **Kotlin Multiplatform (KMP)**. The Android, iOS, desktop and web apps share the review logic in Kotlin and the screens in Compose Multiplatform.

<table>
  <tr>
    <td><img src="docs/media/swipe-and-undo.gif" width="360" alt="Swipe a track into a playlist, then undo the swipe to bring the card back."></td>
    <td><img src="docs/media/multiple-playlists.gif" width="360" alt="Hold a card, select two playlists with swipes, and swipe up to add the track to both."></td>
  </tr>
  <tr>
    <td><img src="docs/media/configure-a-swipe.gif" width="360" alt="Assign the Night jazz playlist to the upward swipe."></td>
    <td><img src="docs/media/spotify-connect.gif" width="360" alt="Tap the cover to play the track from a quarter of the way in on your active Spotify Connect device, then tap again to pause."></td>
  </tr>
</table>

## Downloads

All ready-to-run builds are in [GitHub Releases](https://github.com/moonless-linew/spotify-organiser/releases/latest). Grab the APK for Android, the Windows x64 installer, a macOS ZIP (Apple Silicon or Intel), or the Linux amd64 package (`.deb` or `.tar.gz`). On macOS, unzip the download and drag **Spotify Organiser** to Applications.

If you installed an older `-debug.apk`, Android requires a one-time uninstall before installing the first `-release.apk`. This clears local swipe history. Later release APKs signed with the same key can update in place.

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
