package dev.marcellogalhardo.retained.core.internal

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.lifecycle.viewmodel.testing.viewModelScenario
import kotlinx.coroutines.isActive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

internal class RetainedViewModelTest {
    @Test
    fun retainedViewModel_shouldExposeCorrectEntryProperties() {
        val handle = SavedStateHandle(mapOf("key" to "value"))
        val extraKey = object : CreationExtras.Key<String> {}
        val extras = MutableCreationExtras().apply { set(extraKey, "extra_value") }
        val scenario =
            viewModelScenario {
                RetainedViewModel(
                    key = "test_key",
                    retainedClass = String::class,
                    savedStateHandle = handle,
                    creationExtras = extras,
                    createRetainedObject = { "retained_object" },
                )
            }

        val vm = scenario.viewModel
        assertEquals("test_key", vm.key)
        assertEquals(String::class, vm.retainedClass)
        assertEquals(handle, vm.savedStateHandle)
        assertEquals("extra_value", vm.creationExtras[extraKey])
        assertEquals("retained_object", vm.retainedInstance)
        assertTrue(vm.coroutineScope.isActive)

        scenario.close()

        assertFalse(vm.coroutineScope.isActive)
    }

    @Test
    fun retainedViewModel_shouldCloseAutoCloseableOnceWhenCleared() {
        var closeCount = 0
        val closeable = AutoCloseable { closeCount++ }

        val scenario =
            viewModelScenario {
                RetainedViewModel(
                    key = "closeable_key",
                    retainedClass = AutoCloseable::class,
                    savedStateHandle = SavedStateHandle(),
                    createRetainedObject = { closeable },
                )
            }

        assertSame(closeable, scenario.viewModel.retainedInstance)
        assertEquals(0, closeCount)

        scenario.close()

        assertEquals(1, closeCount)
    }

    @Test
    fun retainedViewModel_shouldClearNonCloseableWithoutError() {
        val scenario =
            viewModelScenario {
                RetainedViewModel(
                    key = "plain_key",
                    retainedClass = String::class,
                    savedStateHandle = SavedStateHandle(),
                    createRetainedObject = { "plain_value" },
                )
            }

        val vm = scenario.viewModel
        scenario.close()

        assertEquals("plain_value", vm.retainedInstance)
    }

    @Test
    fun retainedViewModel_shouldCloseRegisteredEntryCloseablesOnceWhenCleared() {
        var firstCloseCount = 0
        var secondCloseCount = 0

        val scenario =
            viewModelScenario {
                RetainedViewModel(
                    key = "entry_closeables_key",
                    retainedClass = String::class,
                    savedStateHandle = SavedStateHandle(),
                    createRetainedObject = { entry ->
                        entry.closeables += AutoCloseable { firstCloseCount++ }
                        entry.closeables += AutoCloseable { secondCloseCount++ }
                        "plain_value"
                    },
                )
            }

        assertEquals("plain_value", scenario.viewModel.retainedInstance)
        assertEquals(0, firstCloseCount)
        assertEquals(0, secondCloseCount)

        scenario.close()

        assertEquals(1, firstCloseCount)
        assertEquals(1, secondCloseCount)
    }
}
