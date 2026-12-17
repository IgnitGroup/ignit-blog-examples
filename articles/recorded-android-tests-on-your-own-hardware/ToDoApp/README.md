# ToDoApp

A to-do list app for Android, built with Jetpack Compose, clean architecture and Kotlin coroutines. It stores tasks locally in a Room database and has its own Compose design system.

## Features

- **Create** tasks with a title, an optional description, a priority (Low, Medium or High) and an optional due date.
- **Read** tasks in a list with progress (e.g. "1 of 2 completed"), filters (All, Active, Done) and a detail screen.
- **Update** tasks: edit any field, or mark a task complete with its checkbox or the button on the detail screen.
- **Delete** tasks:
  - Swipe a task to the left. A snackbar offers Undo, and several deletes queue their own Undo snackbars.
  - Delete from the detail screen, after a confirmation dialog.
  - Clear all completed tasks from the list menu, after a confirmation dialog.
- Tasks are sorted with open tasks first, then by priority, due date and newest first.
- Overdue tasks are highlighted. Due dates show as "Today", "Tomorrow" or "Yesterday" when close.
- Light and dark themes. Weeks in the date picker start on Monday.
- An animated splash screen that stays up until the first tasks are loaded.

## Requirements

| | Version |
|---|---|
| Android Studio | A version that supports **AGP 9.5.1** |
| JDK | 17 or newer (the Gradle JDK in Android Studio) |
| Android SDK | Platform 37 (compileSdk / targetSdk 37) |
| Device or emulator | Android 12 (API 31) or newer (minSdk 31) |

## Getting started

Open the `ToDoApp` folder in Android Studio and run the `app` configuration, or use the command line:

```bash
./gradlew :app:assembleDebug        # build the debug APK
./gradlew :app:installDebug         # install it on a connected device or emulator
./gradlew :app:testDebugUnitTest    # run the unit tests
./gradlew :app:lintDebug            # run Android lint
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Tech stack

| Area | Library | Version |
|---|---|---|
| Build | Android Gradle Plugin / Gradle | 9.5.1 / 9.9.0 |
| Language | Kotlin (compiled by AGP's built-in Kotlin support), KSP | 2.4.21, 2.3.13 |
| UI | Jetpack Compose (BOM), Material 3 | 2026.09.00 |
| Navigation | Navigation Compose with type-safe routes (kotlinx.serialization) | 2.10.2 |
| Dependency injection | Hilt, including assisted injection for ViewModels | 2.60.1 |
| Persistence | Room | 2.8.5 |
| Async | Kotlin coroutines and Flow | 1.11.0 |
| Lifecycle | ViewModel, `collectAsStateWithLifecycle` | 2.11.0 |
| Splash screen | AndroidX Core SplashScreen | 1.2.0 |
| Tests | JUnit 4, kotlinx-coroutines-test, Compose UI test, Hilt testing | 4.13.2, 1.11.0, BOM, 2.60.1 |

All versions are kept in `gradle/libs.versions.toml`.

## Architecture

The app follows clean architecture in a single `app` module, split into layers by package. Dependencies point inward: UI → domain ← data.

```
┌──────────────────────────────────────────────┐
│ feature/*      Compose screens + ViewModels  │  UI layer
│ navigation/    NavHost and type-safe routes  │
├──────────────────────────────────────────────┤
│ domain/        Task model, TaskRepository    │  Domain layer (plain Kotlin,
│                interface, use cases          │  no Android dependencies)
├──────────────────────────────────────────────┤
│ data/          Room entity, DAO, database,   │  Data layer
│                OfflineTaskRepository         │
└──────────────────────────────────────────────┘
  di/            Hilt modules that bind the layers together
```

- **Domain:** `Task`, `Priority` and `TaskFilter`, the `TaskRepository` interface, and one use case per action, for example `ObserveTasksUseCase` (which also sorts) and `SaveTaskUseCase` (which validates the title and sets the creation time from an injected `Clock`).
- **Data:** `OfflineTaskRepository` implements `TaskRepository` with Room. Entities are mapped to domain models, so Room types never leave this layer. Room runs queries off the main thread, so no dispatcher switching is needed.
- **UI:** each screen has a stateful composable that gets its ViewModel from Hilt and a stateless `…Content` composable that only takes state and callbacks, for previews and tests. ViewModels expose a single `StateFlow` of UI state built with `stateIn(WhileSubscribed(5_000))`.

### Coroutines and Flow

- The DAO returns `Flow`s, so the list and detail screens update automatically when data changes.
- One-off actions (save, toggle, delete, restore) are `suspend` functions launched in `viewModelScope`.
- Snackbar messages are kept as a queue in the UI state, not in a `Channel`. The screen takes each message off the queue as soon as it shows it, so a message is never shown twice and a new one never cancels another's Undo.

### State that survives

- **Rotation and configuration changes:** ViewModels keep their state.
- **Process death:**
  - The add/edit form mirrors its fields into `SavedStateHandle`, so typed text comes back.
  - Navigation restores the route arguments, so each screen gets its task id again.
- **Task id:** routes are decoded with `toRoute()` in the NavHost and passed to the ViewModels through Hilt assisted injection (`@AssistedInject` + `@AssistedFactory`). There are no string argument keys to keep in sync.

## Design system

The design system lives in `core/designsystem` and is the only place screens get colors, type, shapes and spacing from.

- **Tokens:** a raw palette (`TodoPalette`), light and dark Material 3 color schemes, extra colors Material has no slot for (`priorityHigh`, `overdue`, `card` and so on), typography, shapes, and a 4dp-based spacing scale.
- **Access:** through `TodoTheme`, e.g. `TodoTheme.colors.primary`, `TodoTheme.extendedColors.priorityHigh`, `TodoTheme.spacing.lg`.
- **Dynamic color:** off by default to keep the brand colors. `TodoTheme(dynamicColor = true)` switches to wallpaper colors.
- **Components:** `TodoPrimaryButton`, `TodoSecondaryButton`, `TodoTextButton`, `TodoFloatingActionButton`, `TodoTextField`, `TodoCheckbox`, `TodoCard`, `TodoTag`, `TodoFilterChip`, `TodoSegmentedControl`, `TodoConfirmDialog`, `TodoEmptyState`, `TodoLoadingIndicator` and `TodoTopAppBar`. Each has a `@Preview`.
- **Icons:** `TodoIcons`, backed by Material Symbols vector drawables in `res/drawable`.

Task-specific UI pieces that use the design system, such as `PriorityTag`, `DueDateTag` and date formatting, are in `core/ui`.

## Splash screen

The app uses the [AndroidX SplashScreen API](https://developer.android.com/develop/ui/views/launch/splash-screen) rather than a separate splash Activity or composable:

- `MainActivity` uses `Theme.ToDoApp.Starting` (parent `Theme.SplashScreen`) with an animated vector icon. A ring draws itself, then a check mark.
- `installSplashScreen()` is called before `super.onCreate()` and switches to the app theme afterwards.
- `setKeepOnScreenCondition` keeps the splash visible until `MainViewModel` has loaded the first tasks, so the list never flashes an empty state. A 2-second timeout and error handling make sure the splash always ends.
- Background and icon colors have light and dark variants (`values/colors.xml`, `values-night/colors.xml`). The launcher icon uses the same mark.

## Project structure

```
app/src/main/java/com/ignitgroup/todoapp/
├── TodoApplication.kt            Hilt application
├── MainActivity.kt               Splash screen + Compose entry point
├── MainViewModel.kt              Decides when the splash screen ends
├── core/
│   ├── designsystem/
│   │   ├── theme/                Colors, typography, shapes, spacing, TodoTheme
│   │   ├── component/            Reusable Compose components
│   │   └── icon/                 TodoIcons
│   └── ui/                       Task-specific UI helpers (tags, date formatting)
├── domain/
│   ├── model/                    Task, Priority, TaskFilter
│   ├── repository/               TaskRepository interface
│   └── usecase/                  Use cases
├── data/
│   ├── local/                    Room entity, DAO, database, mappers
│   └── repository/               OfflineTaskRepository
├── di/                           Hilt modules (database, repository, clock)
├── feature/
│   ├── tasklist/                 List screen, task row, ViewModel
│   ├── taskdetail/               Detail screen, ViewModel
│   └── addedittask/              Add/edit form, ViewModel
└── navigation/                   NavHost and @Serializable routes

app/schemas/                      Exported Room schemas (keep in git for migrations)
```

## Testing

Unit tests run on the JVM (`app/src/test`) and use a `FakeTaskRepository` instead of Room:

| Test | Covers |
|---|---|
| `ObserveTasksUseCaseTest` | Sort order |
| `SaveTaskUseCaseTest` | Title validation, trimming, creation time, editing, missing task |
| `TaskListViewModelTest` | Filters, counts, toggling, delete + Undo, queued messages, clear completed |
| `TaskDetailViewModelTest` | Loading by id, not found after delete |
| `AddEditTaskViewModelTest` | Form survives process death, saving |
| `MainViewModelTest` | Splash ends after loading, and also when loading fails |

`MainDispatcherRule` replaces `Dispatchers.Main` with a test dispatcher so `viewModelScope` can run in tests.

### Instrumented UI tests

`app/src/androidTest` has 39 end-to-end Compose UI tests that drive the real app on a device or emulator:

| Test class | Tests | Covers |
|---|---|---|
| `AppLaunchTest` | 3 | Empty state, existing tasks, progress messages |
| `AddTaskTest` | 9 | Title, description, priority, due date, validation, trimming, cancel |
| `TaskListTest` | 11 | Completing tasks, filters and their empty states, sort order, overdue tags |
| `TaskDetailTest` | 5 | Details, placeholders, mark complete / active, back navigation |
| `EditTaskTest` | 5 | Editing title, priority and due date, validation, cancel |
| `DeleteTaskTest` | 6 | Swipe to delete, Undo, delete from detail, clear completed, cancelling dialogs |

How they work:

- **Runner:** `com.ignitgroup.todoapp.HiltTestRunner` starts the app with `HiltTestApplication`.
- **Isolation:** `TestDatabaseModule` replaces the real database with an empty in-memory Room database, so every test starts from a clean state and tests can run in any order or shard.
- **Structure:** `TodoAppTest` is the base class (Hilt and Compose rules, `givenTasks(...)` to seed data). Robots (`TaskListRobot`, `AddEditTaskRobot`, `TaskDetailRobot`) keep the tests readable.
- **Timing:** tests wait for UI conditions with `waitUntil…` instead of sleeping, so they don't depend on device speed.
- **Selectors:** they find elements by visible text and content descriptions, plus a few test tags from `core/ui/TestTags.kt`.

Run them with Gradle, or directly with `am instrument`:

```bash
./gradlew :app:connectedDebugAndroidTest       # all connected devices

./gradlew :app:installDebug :app:installDebugAndroidTest
adb shell am instrument -w -r com.ignitgroup.todoapp.test/com.ignitgroup.todoapp.HiltTestRunner

# One shard of three (run shardIndex 0, 1 and 2 on three devices)
adb shell am instrument -w -r -e numShards 3 -e shardIndex 0 \
    com.ignitgroup.todoapp.test/com.ignitgroup.todoapp.HiltTestRunner
```

Turn off device animations before running (Developer options, or `adb shell settings put global window_animation_scale 0`, and the same for `transition_animation_scale` and `animator_duration_scale`).

## Notes

- The main activity is locked to portrait (`android:screenOrientation="portrait"` in `AndroidManifest.xml`).
- The Room database has version 1 and its schema is exported to `app/schemas/`. Add a migration before changing the `tasks` table.
- Release builds aren't minified yet (`isMinifyEnabled = false`), and no signing config is set up.
