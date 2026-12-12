# Project map

Android, iOS, desktop and web share the same Compose screens. Start with [App.kt](../app/src/commonMain/kotlin/ru/linew/spotify/organiser/navigation/App.kt) to see how the app chooses between onboarding, sign-in and the review deck.

| Where | What lives there |
| --- | --- |
| [androidApp](../androidApp) and [iosApp](../iosApp) | Native launchers, storage and packaging |
| [app](../app/src) | Desktop and web launchers, the iOS bridge and shared application code |
| [app · di](../app/src/commonMain/kotlin/ru/linew/spotify/organiser/di/AppGraph.kt) | Koin bindings and platform storage callbacks |
| [app · navigation](../app/src/commonMain/kotlin/ru/linew/spotify/organiser/navigation/ReviewHome.kt) | Drawer, back stack and route composition |
| [feature](../feature) | Screens grouped by feature, plus the review rules and store in `review-core` |
| [core/common](../core/common) | Coroutine-aware error handling and StateFlow helpers |
| [testing/review-fixtures](../testing/review-fixtures) | English sample data for tests, Android previews and the iOS simulator demo |
| [core/network](../core/network) | Spotify API clients and platform HTTP engines |
| [core/resources](../core/resources/src/commonMain) | Translations and UI text types |
| [core/designsystem](../core/designsystem/src/commonMain) | Theme, icons and reusable Compose components |

## Feature boundaries

Each of the nine features has two Gradle modules. The `:api` module exposes contracts and the types callers need. The `:impl` module provides the implementation. Screens own their ViewModels. The app selects the implementations and supplies them to the routes. For example, the review route accepts a `CompletionEntry` so it can show the completion screen through its API.

## Screen state

Inside each screen implementation, `presentation` holds the ViewModel, events, state and mappers. The `ui` package contains the route and screen. The review screen keeps its card and gesture components in `ui/components`. Authentication keeps its Spotify client code in `data` and its Koin bindings in `di`.

Each ViewModel exposes one read-only `state` flow and accepts screen events through `onEvent`. The route collects it with the screen lifecycle. The ViewModel maps the store model to a separate UI model and combines it with local inputs such as playback or the playlist editor.

[SettingsViewModel](../feature/settings/impl/src/commonMain/kotlin/ru/linew/spotify/organiser/settings/presentation/SettingsViewModel.kt) exposes just `canReset` and `failed`. [ReviewUiMapper](../feature/review/impl/src/commonMain/kotlin/ru/linew/spotify/organiser/review/presentation/ReviewUiMapper.kt) selects the three visible cards, prepares gesture labels and provides recent history rows on demand. [ReviewUiState](../feature/review/impl/src/commonMain/kotlin/ru/linew/spotify/organiser/review/presentation/ReviewUiState.kt) combines the deck and playback controls.

## Follow a swipe

1. [DeckInput](../feature/review/impl/src/commonMain/kotlin/ru/linew/spotify/organiser/review/ui/components/DeckInput.kt) turns the drag into a `ReviewEvent.Swipe`. [ReviewViewModel](../feature/review/impl/src/commonMain/kotlin/ru/linew/spotify/organiser/review/presentation/ReviewViewModel.kt) maps it to `SwipeCard` and calls `ReviewStore.dispatch`.
2. [DefaultReviewStore](../feature/review-core/impl/src/commonMain/kotlin/ru/linew/spotify/organiser/reviewcore/presentation/DefaultReviewStore.kt) checks the intent with [ReviewReducer](../feature/review-core/impl/src/commonMain/kotlin/ru/linew/spotify/organiser/reviewcore/presentation/ReviewReducer.kt) and applies the transition. [ReviewHistory](../feature/review-core/impl/src/commonMain/kotlin/ru/linew/spotify/organiser/reviewcore/presentation/ReviewHistory.kt) keeps decisions for the current account.
3. [ReviewSyncQueue](../feature/review-core/impl/src/commonMain/kotlin/ru/linew/spotify/organiser/reviewcore/presentation/ReviewSyncQueue.kt) saves the change locally. [SyncReview](../feature/review-core/impl/src/commonMain/kotlin/ru/linew/spotify/organiser/reviewcore/presentation/SyncReview.kt) sends pending operations to Spotify in order. A new swipe can join the queue during a save. Undo waits for the queue to become idle.

[ReviewState](../feature/review-core/api/src/commonMain/kotlin/ru/linew/spotify/organiser/reviewcore/presentation/ReviewState.kt) exposes `SyncState`. A write moves from `Idle` to `Writing`, then back to `Idle` or to `Failed`. If a later local save fails during a request, `FinishingAfterFailure` blocks further input until the request finishes. Retry resumes the pending save or undo.

## Local history

[History.sq](../app/src/commonMain/sqldelight/ru/linew/spotify/organiser/history/History.sq) defines the SQLite schema and queries for Android, iOS and desktop. SQLDelight generates the Kotlin API used by [SqlHistoryRows](../app/src/commonMain/kotlin/ru/linew/spotify/organiser/history/SqlHistoryRows.kt). A decision belongs to one account and track. Updating a pending operation preserves its original position. Undo removes the row once Spotify confirms the change.

The first load imports the account’s old JSON array and marks the migration complete in one transaction. Reset clears decisions for that account and keeps the marker. Web stores individual decisions in local storage with a separate ordered index of track IDs.

## Build conventions

[settings.gradle.kts](../settings.gradle.kts) lists the modules and includes [build-logic](../build-logic). The [organiser.kmp](../build-logic/src/main/kotlin/organiser.kmp.gradle.kts) plugin configures Android, desktop JVM, iOS and browser Wasm. [organiser.compose](../build-logic/src/main/kotlin/organiser.compose.gradle.kts) adds the Compose plugins, Foundation, UI and Material 3. [organiser.feature](../build-logic/src/main/kotlin/organiser.feature.gradle.kts) adds shared UI, lifecycle and ViewModel dependencies for screen implementations. Each module declares its Android namespace, extra dependencies and any target-specific settings. Both builds read the same [version catalog](../gradle/libs.versions.toml).

The KMP convention rejects dependencies on another feature’s implementation. [Custom Detekt rules](../quality/src/main/kotlin/ru/linew/spotify/organiser/quality/ArchitectureRules.kt) check ViewModel properties, event handlers, screen parameters and error handling. The root `:check` task runs Detekt and the desktop SQLite tests.

After [local setup](../README.md#run-locally), run the Android host tests and static checks from the repository root.

```sh
./gradlew :core:common:testAndroidHostTest \
    :feature:auth:impl:testAndroidHostTest :feature:review-core:impl:testAndroidHostTest \
    :feature:review:impl:testAndroidHostTest :androidApp:testDebugUnitTest :check
```
