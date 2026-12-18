# Retained

A lightweight Kotlin Multiplatform library built on top of AndroidX `ViewModel` to retain arbitrary object instances across configuration changes.

## Modules

- `retained-core`: `Retained`, `RetainedEntry`, and `retain`.
- `retained-activity`: `ComponentActivity.retain` and `retainInActivity`.
- `retained-fragment`: `Fragment.retain`, `retainInFragment`, and `Fragment.retainInActivity` (includes `retained-activity`).
- `retained-navigation`: `NavBackStackEntry.retain` and `retainInNavGraph`.
- `retained-navigation-fragment`: `Fragment.retainInNavGraph` (includes `retained-navigation`).
- `retained-compose`: `retain` and Android `retainInActivity` for Jetpack Compose.
- `retained-view`: `View.retain`, `retainInView`, and `View.retainInActivity`.
- `retained-navigation-view`: `View.retainInNavGraph`.

## Installation

```kotlin
dependencies {
    // Core Kotlin Multiplatform support
    implementation("dev.marcellogalhardo:retained-core:{Tag}")

    // Activity support
    implementation("dev.marcellogalhardo:retained-activity:{Tag}")

    // Fragment support (includes Activity support)
    implementation("dev.marcellogalhardo:retained-fragment:{Tag}")

    // Navigation support
    implementation("dev.marcellogalhardo:retained-navigation:{Tag}")

    // Navigation with Fragment support (includes Navigation support)
    implementation("dev.marcellogalhardo:retained-navigation-fragment:{Tag}")

    // Compose support
    implementation("dev.marcellogalhardo:retained-compose:{Tag}")

    // View support
    implementation("dev.marcellogalhardo:retained-view:{Tag}")
    implementation("dev.marcellogalhardo:retained-navigation-view:{Tag}")
}
```

(Replace `{Tag}` with the [latest release version](https://github.com/marcellogalhardo/retained/releases))

## Quick Start

All examples use this class:

```kotlin
class Presenter(var counter: Int = 0)
```

### Activities & Fragments

```kotlin
// Scope to an Activity
class CounterActivity : AppCompatActivity() {
    private val presenter: Presenter by retain { Presenter() }
}

// Scope to a Fragment
class CounterFragment : Fragment() {
    private val presenter: Presenter by retain { Presenter() }
}

// Share across Fragments scoped to the host Activity
class CounterFragment : Fragment() {
    private val sharedPresenter: Presenter by retainInActivity { Presenter() }
}

// Share across Fragments scoped to a Navigation graph
class CounterFragment : Fragment() {
    private val presenter: Presenter by retainInNavGraph(R.navigation.nav_graph) { Presenter() }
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

    // Scope to a specific ViewModelStoreOwner (such as NavBackStackEntry)
    val scopedPresenter = retain(owner = navBackStackEntry) { Presenter() }
}
```

Because `retain` reads `LocalViewModelStoreOwner.current` by default, it also works with Compose `ViewModelStoreOwner` scoping APIs (such as `rememberViewModelStoreOwner`) and `SaveableStateHolder` (`rememberSaveableStateHolder`):

```kotlin
@Composable
fun TabContainer(activeTab: String) {
    val saveableStateHolder = rememberSaveableStateHolder()
    saveableStateHolder.SaveableStateProvider(activeTab) {
        val owner = rememberViewModelStoreOwner(key = activeTab)
        CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
            val presenter = retain { entry ->
                Presenter(savedStateHandle = entry.savedStateHandle)
            }
            TabContent(presenter)
        }
    }
}
```

### `RetainedEntry` (`SavedStateHandle` & `CoroutineScope`)

The factory lambda receives a `RetainedEntry` backed by the host `ViewModel`, exposing `savedStateHandle`, `coroutineScope` (`viewModelScope`), `key`, and `retainedClass`:

```kotlin
class Presenter(
    private val savedStateHandle: SavedStateHandle,
    private val scope: CoroutineScope,
)

class CounterFragment : Fragment() {
    private val presenter: Presenter by retain { entry ->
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
        // Called automatically when the backing ViewModel clears
    }
}
```

### Views

`retained-view` provides `View.retain`, `retainInView`, and `View.retainInActivity`. `retained-navigation-view` provides `View.retainInNavGraph` to scope instances to a Navigation graph. All View delegates default their key to `<typeName>:<viewId>` so multiple instances of the same `View` stay isolated by ID.

## Design Highlights

- **Plain Kotlin classes**: retain any type while delegating storage and lifecycle to AndroidX `ViewModel`.
- **Direct `ViewModel` context**: `RetainedEntry` provides `savedStateHandle` and `coroutineScope` (`viewModelScope`) directly in the factory lambda.
- **Automatic cleanup**: `AutoCloseable` instances register with the backing `ViewModel` and close once when cleared.
- **Scoped delegates**: consistent `retain` API across `ComponentActivity`, `Fragment`, `NavBackStackEntry`, `View`, and Compose.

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
