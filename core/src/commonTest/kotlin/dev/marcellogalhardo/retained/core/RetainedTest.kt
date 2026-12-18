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
import com.google.common.truth.Truth.assertThat
import dev.marcellogalhardo.retained.core.internal.EagerRetained
import kotlin.test.Test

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

        assertThat(findOwnerCount).isEqualTo(0)
        assertThat(instantiateCount).isEqualTo(0)

        val first = retained.value
        val second = retained.value

        assertThat(findOwnerCount).isEqualTo(1)
        assertThat(instantiateCount).isEqualTo(1)
        assertThat(first).isSameInstanceAs(second)
        assertThat(first.entry.key).isEqualTo(TestPayload::class.qualifiedName)
        assertThat(first.entry.retainedClass).isEqualTo(TestPayload::class)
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

        assertThat(first).isSameInstanceAs(second)
        assertThat(instantiateCount).isEqualTo(1)
    }

    @Test
    fun retain_separatesInstancesByKey() {
        val owner = TestRetainedOwner()

        val first by retain(key = "a", findOwner = { owner }) { entry -> TestPayload(entry) }
        val second by retain(key = "b", findOwner = { owner }) { entry -> TestPayload(entry) }

        assertThat(first).isNotSameInstanceAs(second)
        assertThat(first.entry.key).isEqualTo("a")
        assertThat(second.entry.key).isEqualTo("b")
    }

    @Test
    fun eagerRetained_instantiatesImmediatelyAndMemoizes() {
        val owner = TestRetainedOwner()
        var instantiateCount = 0

        val retained =
            EagerRetained(
                key = "eager",
                retainedClass = TestPayload::class,
                owner = owner,
                instantiate = { entry ->
                    instantiateCount++
                    TestPayload(entry)
                },
            )

        assertThat(instantiateCount).isEqualTo(1)

        val delegated by retained
        assertThat(delegated).isSameInstanceAs(retained.value)
        assertThat(instantiateCount).isEqualTo(1)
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
