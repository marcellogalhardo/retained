package dev.marcellogalhardo.retained.core.internal

import androidx.lifecycle.ViewModelStoreOwner
import dev.marcellogalhardo.retained.core.Retained
import dev.marcellogalhardo.retained.core.RetainedEntry
import kotlin.reflect.KClass
import kotlin.reflect.KProperty

@PublishedApi
internal class LazyRetained<out T : Any>(
    private val key: String,
    private val retainedClass: KClass<T>,
    private val findOwner: () -> ViewModelStoreOwner,
    private val instantiate: (RetainedEntry) -> T,
) : Retained<T> {
    // UI delegates run on the main thread, so lock-free lazy init is safe.
    override val value: T by lazy(LazyThreadSafetyMode.NONE) {
        findOwner().getOrCreateRetained(key, retainedClass, instantiate)
    }

    override fun getValue(
        thisRef: Any?,
        property: KProperty<*>,
    ): T = value
}
