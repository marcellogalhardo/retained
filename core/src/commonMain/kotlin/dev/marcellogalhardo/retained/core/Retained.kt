package dev.marcellogalhardo.retained.core

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStoreOwner
import dev.marcellogalhardo.retained.core.internal.LazyRetained
import dev.marcellogalhardo.retained.core.internal.canonicalName
import kotlin.properties.ReadOnlyProperty

/**
 * Holds a value retained across configuration changes with lazy initialization.
 *
 * Create instances with [retain].
 */
public interface Retained<out T : Any> : ReadOnlyProperty<Any?, T> {
    /**
     * Returns the lazily initialized retained value.
     * Once initialized, the value does not change for the lifetime of this [Retained] instance.
     */
    public val value: T
}

/**
 * Returns a [Retained] delegate scoped to a [ViewModelStoreOwner].
 * Calls [instantiate] once on first access and reuses that instance across configuration changes
 * until the owner is cleared (for example, when an `Activity` finishes).
 *
 * ```
 * class MyComponentActivity : ComponentActivity() {
 *     val presenter by retain { Presenter() }
 * }
 * class Presenter(val name: String = "")
 * ```
 *
 * Access this property only after the [ViewModelStoreOwner] is ready to provide a [ViewModel].
 * Earlier access throws [IllegalStateException].
 *
 * @param findOwner Supplies the [ViewModelStoreOwner] that scopes the retained instance.
 * @param key Unique key identifying the retained instance within the owner scope.
 * @param instantiate Factory that creates the retained instance on first access.
 */
@InternalRetainedApi
public inline fun <reified T : Any> retain(
    noinline findOwner: () -> ViewModelStoreOwner,
    key: String = T::class.canonicalName ?: "RetainedInstance",
    noinline instantiate: (RetainedEntry) -> T,
): Retained<T> =
    LazyRetained(
        key = key,
        retainedClass = T::class,
        findOwner = findOwner,
        instantiate = instantiate,
    )
