package dev.marcellogalhardo.retained.core.internal

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import dev.marcellogalhardo.retained.core.RetainedEntry
import kotlin.reflect.KClass

internal class RetainedViewModel(
    override val key: String,
    override val retainedClass: KClass<out Any>,
    override val savedStateHandle: SavedStateHandle,
    override val creationExtras: CreationExtras = CreationExtras.Empty,
    createRetainedObject: (RetainedEntry) -> Any,
) : ViewModel(),
    RetainedEntry {
    override val coroutineScope get() = viewModelScope

    override val closeables: MutableList<AutoCloseable> = mutableListOf()

    val retainedInstance = createRetainedObject(this)

    init {
        // ViewModel.clear() closes all registered closeables automatically once.
        if (retainedInstance is AutoCloseable) {
            addCloseable(retainedInstance)
        }
        closeables.forEach(::addCloseable)
    }
}
