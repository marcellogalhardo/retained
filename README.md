# Retained

A lightweight Kotlin Multiplatform library built on top of AndroidX `ViewModel` to retain arbitrary object instances across configuration changes.

## Modules

- `retained-core`: `Retained`, `RetainedEntry`, and `retain`.
- `retained-activity`: `ComponentActivity.retain` and `retainInActivity`.
- `retained-compose`: `retain` and Android `retainInActivity` for Jetpack Compose (works out of the box with Navigation 3).
- `retained-fragment`: `Fragment.retain`, `retainInFragment`, and `Fragment.retainInActivity` (includes `retained-activity`).
- `retained-navigation`: `NavBackStackEntry.retain` and `retainInNavGraph`.
- `retained-navigation-fragment`: `Fragment.retainInNavGraph` (includes `retained-navigation`).
- `retained-view`: `View.retain`, `retainInView`, and `View.retainInActivity`.
- `retained-navigation-view`: `View.retainInNavGraph`.

## Targets

`retained-core` and `retained-compose` support Kotlin Multiplatform / Compose Multiplatform:

- Android (`minSdk = 23`)
- JVM (JDK 17)
- iOS (`iosArm64`, `iosSimulatorArm64`)
- macOS (`macosArm64`)
- Linux (`linuxX64`, `linuxArm64`, `retained-core` only)
- Web (`js`, `wasmJs`)

`retained-activity`, `retained-fragment`, `retained-navigation`, `retained-navigation-fragment`, `retained-view`, and `retained-navigation-view` target Android (`minSdk = 23`).

## Installation

```kotlin
dependencies {
    // Core Kotlin Multiplatform support
    implementation("dev.marcellogalhardo.retained:retained-core:{Tag}")

    // Activity support
    implementation("dev.marcellogalhardo.retained:retained-activity:{Tag}")

    // Compose support (includes Navigation 3 via LocalViewModelStoreOwner)
    implementation("dev.marcellogalhardo.retained:retained-compose:{Tag}")

    // Fragment support (includes Activity support)
    implementation("dev.marcellogalhardo.retained:retained-fragment:{Tag}")

    // Navigation 2 support
    implementation("dev.marcellogalhardo.retained:retained-navigation:{Tag}")

    // Navigation 2 with Fragment support (includes Navigation support)
    implementation("dev.marcellogalhardo.retained:retained-navigation-fragment:{Tag}")

    // View support
    implementation("dev.marcellogalhardo.retained:retained-view:{Tag}")
    implementation("dev.marcellogalhardo.retained:retained-navigation-view:{Tag}")
}
```

Published on [Maven Central](https://central.sonatype.com/namespace/dev.marcellogalhardo.retained). Replace `{Tag}` with the [latest release version](https://github.com/marcellogalhardo/retained/releases).

## Quick Start

All examples use this class:

```kotlin
class Presenter(var counter: Int = 0)
```

### Activity

```kotlin
// Scope to a ComponentActivity (survives configuration changes until finish)
class CounterActivity : ComponentActivity() {
    private val presenter: Presenter by retain { Presenter() }
}
```

### Compose

```kotlin
@Composable
fun CounterScreen() {
    // Scope to LocalViewModelStoreOwner (default)
    val presenter = retain { Presenter() }

    // Scope to the host ComponentActivity (Android)
    val activityPresenter = retainInActivity { Presenter() }

    // Scope to an explicit ViewModelStoreOwner (such as NavBackStackEntry)
    val scopedPresenter = retain(owner = navBackStackEntry) { Presenter() }
}
```

#### Custom `ViewModelStoreOwner` & `SaveableStateHolder`

Because `retain` delegates to `ViewModelStoreOwner` (and reads `LocalViewModelStoreOwner.current` in Compose), it works with AndroidX `ViewModelStoreProvider` and `ViewModelStoreOwner` scoping APIs both inside and outside Compose. In Compose, combine `rememberViewModelStoreOwner` with `rememberSaveableStateHolder`:

```kotlin
@Composable
fun TabContainer(activeTab: String) {
    val saveableStateHolder = rememberSaveableStateHolder()
    saveableStateHolder.SaveableStateProvider(activeTab) {
        // Create or reuse a ViewModelStoreOwner scoped to this tab key
        val owner = rememberViewModelStoreOwner(key = activeTab)
        CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
            // Scoped to the active tab owner and backed by its SavedStateHandle
            val presenter = retain { entry ->
                Presenter(savedStateHandle = entry.savedStateHandle)
            }
            TabContent(presenter)
        }
    }
}
```

Outside Compose, any `ViewModelStoreOwner` (including owners created by `ViewModelStoreProvider`) works directly with `retain(findOwner = { owner })` from `retained-core`.

#### Navigation 3

Navigation 3 uses the same mechanism: `rememberViewModelStoreNavEntryDecorator()` provides a per-entry `ViewModelStoreOwner` via `LocalViewModelStoreOwner`, so `retained-compose` works out of the box with no extra module:

```kotlin
@Composable
fun AppNavDisplay(backStack: List<Any>) {
    NavDisplay(
        backStack = backStack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            // Provides a per-entry ViewModelStoreOwner via LocalViewModelStoreOwner
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<CounterRoute> {
                // Scoped to this Navigation 3 entry; cleared when popped
                val presenter = retain { entry ->
                    Presenter(savedStateHandle = entry.savedStateHandle)
                }
                CounterScreen(presenter)
            }
        },
    )
}
```

### Fragment

```kotlin
// Scope to a Fragment (cleared when the Fragment is destroyed)
class CounterFragment : Fragment() {
    private val presenter: Presenter by retain { Presenter() }
}

// Share across Fragments scoped to the host Activity
class CounterFragment : Fragment() {
    private val sharedPresenter: Presenter by retainInActivity { Presenter() }
}

// Share across Fragments scoped to a Navigation 2 graph
class CounterFragment : Fragment() {
    private val presenter: Presenter by retainInNavGraph(R.navigation.nav_graph) { Presenter() }
}
```

### Views

`retained-view` provides `View.retain`, `retainInView`, and `View.retainInActivity`. `retained-navigation-view` provides `View.retainInNavGraph`. All View delegates default their key to `<qualifiedName>:<viewId>` so multiple instances of the same `View` stay isolated by ID:

```kotlin
class CounterView(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {
    // Scope to the nearest ViewTreeViewModelStoreOwner (Fragment, Activity, or NavBackStackEntry)
    private val presenter: Presenter by retain { Presenter() }

    // Scope directly to the host ComponentActivity (available before attach)
    private val activityPresenter: Presenter by retainInActivity { Presenter() }

    // Scope to a Navigation 2 graph (requires retained-navigation-view)
    private val navPresenter: Presenter by retainInNavGraph(R.navigation.nav_graph) { Presenter() }
}
```

### `RetainedEntry` (`SavedStateHandle` & `CoroutineScope`)

The factory lambda receives a `RetainedEntry` backed by the host `ViewModel`, exposing `savedStateHandle`, `coroutineScope` (`viewModelScope`), `creationExtras`, `closeables`, `key`, and `retainedClass`:

```kotlin
class Presenter(
    private val savedStateHandle: SavedStateHandle,
    private val scope: CoroutineScope,
)

class CounterActivity : ComponentActivity() {
    private val presenter: Presenter by retain { entry ->
        // Reuse the backing ViewModel SavedStateHandle and viewModelScope
        Presenter(
            savedStateHandle = entry.savedStateHandle,
            scope = entry.coroutineScope,
        )
    }
}
```

### Automatic Resource Cleanup (`AutoCloseable`)

If a retained instance implements `AutoCloseable`, it closes automatically when the backing `ViewModel` clears:

```kotlin
class ResourcePresenter : AutoCloseable {
    override fun close() {
        // Called once automatically when the backing ViewModel clears
    }
}
```

You can also register extra `AutoCloseable` resources inside the factory via `entry.closeables`:

```kotlin
val presenter by retain { entry ->
    val resource = openResource()
    // Closed automatically when the backing ViewModel clears
    entry.closeables += resource
    Presenter(resource)
}
```

## Design Highlights

- **Plain Kotlin classes**: retain any type while delegating storage and lifecycle to AndroidX `ViewModel`.
- **Direct `ViewModel` context**: `RetainedEntry` provides `savedStateHandle` and `coroutineScope` (`viewModelScope`) directly in the factory lambda.
- **Automatic cleanup**: `AutoCloseable` instances register with the backing `ViewModel` and close once when cleared.
- **Scoped delegates**: consistent `retain` API across `ComponentActivity`, `Fragment`, `NavBackStackEntry`, `View`, Compose, Navigation 3, and `ViewModelStoreProvider`.

## License

```
Copyright 2019 Marcello Galhardo

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

   http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```
