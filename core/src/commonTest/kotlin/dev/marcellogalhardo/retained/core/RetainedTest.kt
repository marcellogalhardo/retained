@file:OptIn(InternalRetainedApi::class)

package dev.marcellogalhardo.retained.core

import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.SAVED_STATE_REGISTRY_OWNER_KEY
import androidx.lifecycle.VIEW_MODEL_STORE_OWNER_KEY
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.enableSavedStateHandles
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import dev.marcellogalhardo.retained.core.internal.canonicalName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame

internal class RetainedTest {
    @Test
    fun retain_isLazyAndMemoizesInstance() {
        val owner = TestRetainedOwner()
        var findOwnerCount = 0
        var instantiateCount = 0

        val retained =
            retain(
                findOwner = {
                    findOwnerCount++
                    owner
                },
                instantiate = { entry ->
                    instantiateCount++
                    TestPayload(entry)
                },
            )

        assertEquals(0, findOwnerCount)
        assertEquals(0, instantiateCount)

        val first = retained.value
        val second = retained.value

        assertEquals(1, findOwnerCount)
        assertEquals(1, instantiateCount)
        assertSame(first, second)
        assertEquals(TestPayload::class.canonicalName, first.entry.key)
        assertEquals(TestPayload::class, first.entry.retainedClass)
    }

    @Test
    fun retain_reusesInstanceAcrossDelegatesWithSameKey() {
        val owner = TestRetainedOwner()
        var instantiateCount = 0

        val first by retain(key = "shared", findOwner = { owner }) { entry ->
            instantiateCount++
            TestPayload(entry)
        }
        val second by retain(key = "shared", findOwner = { owner }) { entry ->
            instantiateCount++
            TestPayload(entry)
        }

        assertSame(first, second)
        assertEquals(1, instantiateCount)
    }

    @Test
    fun retain_separatesInstancesByKey() {
        val owner = TestRetainedOwner()

        val first by retain(key = "a", findOwner = { owner }) { entry -> TestPayload(entry) }
        val second by retain(key = "b", findOwner = { owner }) { entry -> TestPayload(entry) }

        assertNotSame(first, second)
        assertEquals("a", first.entry.key)
        assertEquals("b", second.entry.key)
    }
}

private class TestPayload(
    val entry: RetainedEntry,
)

private class TestRetainedOwner :
    ViewModelStoreOwner,
    SavedStateRegistryOwner,
    HasDefaultViewModelProviderFactory {
    override val viewModelStore: ViewModelStore = ViewModelStore()

    private val lifecycleRegistry = LifecycleRegistry.createUnsafe(this)

    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override val defaultViewModelProviderFactory: ViewModelProvider.Factory
        get() = error("Not used")

    override val defaultViewModelCreationExtras: CreationExtras
        get() =
            MutableCreationExtras().apply {
                set(SAVED_STATE_REGISTRY_OWNER_KEY, this@TestRetainedOwner)
                set(VIEW_MODEL_STORE_OWNER_KEY, this@TestRetainedOwner)
            }

    init {
        savedStateRegistryController.performAttach()
        enableSavedStateHandles()
        savedStateRegistryController.performRestore(null)
    }
}
