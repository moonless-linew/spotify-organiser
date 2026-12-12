# Project map

Android, iOS, desktop and web share the same Compose screens. Start with [App.kt](../app/src/commonMain/kotlin/ru/linew/spotify/organiser/navigation/App.kt) to see how the app chooses between onboarding, sign-in and the review deck.

| Where | What lives there |
| --- | --- |
| [androidApp](../androidApp) and [iosApp](../iosApp) | Native launchers, storage and packaging |
| [app](../app/src) | Desktop and web launchers, the iOS bridge and shared application code |
| [app · di](../app/src/commonMain/kotlin/ru/linew/spotify/organiser/di/AppGraph.kt) | Koin bindings and platform storage callbacks |
| [app · navigation](../app/src/commonMain/kotlin/ru/linew/spotify/organiser/navigation/ReviewHome.kt) | Drawer, back stack and screen ViewModels |
| [feature](../feature) | Screens grouped by feature, plus the review rules and store in `review-core` |
| [core/network](../core/network) | Spotify API clients and platform HTTP engines |
| [core/resources](../core/resources/src/commonMain) | Translations and UI text types |
| [core/designsystem](../core/designsystem/src/commonMain) | Theme, icons and reusable Compose components |

## Follow a swipe

1. [ReviewScreen](../feature/review/src/commonMain/kotlin/ru/linew/spotify/organiser/review/ReviewScreen.kt) resolves the gesture and sends a `SwipeCard` intent.
2. [ReviewViewModel](../feature/review/src/commonMain/kotlin/ru/linew/spotify/organiser/review/ReviewViewModel.kt) calls `ReviewStore.perform`. The [reducer](../feature/review-core/src/commonMain/kotlin/ru/linew/spotify/organiser/reviewcore/presentation/ReviewReducer.kt) determines what the gesture means.
3. [ReviewStore](../feature/review-core/src/commonMain/kotlin/ru/linew/spotify/organiser/reviewcore/presentation/ReviewStore.kt) updates the deck and saves the decision for the current account. [SyncReview](../feature/review-core/src/commonMain/kotlin/ru/linew/spotify/organiser/reviewcore/presentation/SyncReview.kt) sends queued changes to Spotify in order.

## Build conventions

[settings.gradle.kts](../settings.gradle.kts) lists the modules and includes [build-logic](../build-logic). The [organiser.kmp](../build-logic/src/main/kotlin/organiser.kmp.gradle.kts) plugin configures Android, desktop JVM, iOS and browser Wasm. [organiser.compose](../build-logic/src/main/kotlin/organiser.compose.gradle.kts) adds the Compose plugins, Foundation, UI and Material 3. Each module declares its Android namespace, extra dependencies and any target-specific settings. Both builds read the same [version catalog](../gradle/libs.versions.toml).

After [local setup](../README.md#run-locally), run the Android host tests and static checks from the repository root.

```sh
./gradlew :feature:auth:testAndroidHostTest :feature:review-core:testAndroidHostTest \
    :feature:review:testAndroidHostTest :androidApp:testDebugUnitTest detekt
```
