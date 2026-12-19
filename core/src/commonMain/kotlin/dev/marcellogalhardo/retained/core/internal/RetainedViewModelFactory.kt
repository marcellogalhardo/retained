package dev.marcellogalhardo.retained.core.internal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import dev.marcellogalhardo.retained.core.RetainedEntry
import kotlin.reflect.KClass

internal class RetainedViewModelFactory(
    private val retainedClass: KClass<out Any>,
    private val instantiate: (RetainedEntry) -> Any,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        modelClass: KClass<T>,
        extras: CreationExtras,
    ): T =
        RetainedViewModel(
            key = requireNotNull(extras[ViewModelProvider.VIEW_MODEL_KEY]),
            retainedClass = retainedClass,
            savedStateHandle = extras.createSavedStateHandle(),
            creationExtras = extras,
            createRetainedObject = instantiate,
        ) as T
}

@Suppress("UNCHECKED_CAST")
internal fun <T : Any> ViewModelStoreOwner.getOrCreateRetained(
    key: String,
    retainedClass: KClass<T>,
    instantiate: (RetainedEntry) -> T,
): T {
    val provider = ViewModelProvider.create(this, RetainedViewModelFactory(retainedClass, instantiate))
    return provider[key, RetainedViewModel::class].retainedInstance as T
}
