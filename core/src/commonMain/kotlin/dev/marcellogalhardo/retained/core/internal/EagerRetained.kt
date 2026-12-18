package dev.marcellogalhardo.retained.core.internal

import androidx.lifecycle.ViewModelStoreOwner
import dev.marcellogalhardo.retained.core.Retained
import dev.marcellogalhardo.retained.core.RetainedEntry
import kotlin.reflect.KClass
import kotlin.reflect.KProperty

@PublishedApi
internal class EagerRetained<out T : Any>(
    key: String,
    retainedClass: KClass<T>,
    owner: ViewModelStoreOwner,
    instantiate: (RetainedEntry) -> T,
) : Retained<T> {
    override val value: T = owner.getOrCreateRetained(key, retainedClass, instantiate)

    override fun getValue(
        thisRef: Any?,
        property: KProperty<*>,
    ): T = value
}
