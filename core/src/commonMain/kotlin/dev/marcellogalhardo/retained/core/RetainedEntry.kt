package dev.marcellogalhardo.retained.core

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CoroutineScope
import kotlin.reflect.KClass

/**
 * Context for a retained instance hosted in a [androidx.lifecycle.ViewModel].
 */
public interface RetainedEntry {
    /**
     * Unique key identifying this retained entry within its [androidx.lifecycle.ViewModelStore].
     */
    public val key: String

    /**
     * Class of the retained instance.
     */
    public val retainedClass: KClass<out Any>

    /**
     * [CoroutineScope] backed by [androidx.lifecycle.viewModelScope] (`SupervisorJob` +
     * `Dispatchers.Main.immediate`). Cancelled when the retained entry is cleared.
     *
     * @see [androidx.lifecycle.viewModelScope]
     */
    public val coroutineScope: CoroutineScope

    /**
     * [SavedStateHandle] for saving and restoring state across process death.
     */
    public val savedStateHandle: SavedStateHandle

    /**
     * [AutoCloseable] instances closed automatically when the backing
     * [androidx.lifecycle.ViewModel] clears.
     *
     * Register entries inside the `instantiate` factory lambda. This list is read once during
     * creation; items added after creation are not registered with the backing `ViewModel`.
     */
    public val closeables: MutableList<AutoCloseable>
}
