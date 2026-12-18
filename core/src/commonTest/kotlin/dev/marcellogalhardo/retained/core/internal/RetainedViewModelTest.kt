package dev.marcellogalhardo.retained.core.internal

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewmodel.testing.viewModelScenario
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.isActive
import kotlin.test.Test

internal class RetainedViewModelTest {
    @Test
    fun retainedViewModel_shouldExposeCorrectEntryProperties() {
        val handle = SavedStateHandle(mapOf("key" to "value"))
        val scenario =
            viewModelScenario {
                RetainedViewModel(
                    key = "test_key",
                    retainedClass = String::class,
                    savedStateHandle = handle,
                    createRetainedObject = { "retained_object" },
                )
            }

        val vm = scenario.viewModel
        assertThat(vm.key).isEqualTo("test_key")
        assertThat(vm.retainedClass).isEqualTo(String::class)
        assertThat(vm.savedStateHandle).isEqualTo(handle)
        assertThat(vm.retainedInstance).isEqualTo("retained_object")
        assertThat(vm.coroutineScope.isActive).isTrue()

        scenario.close()

        assertThat(vm.coroutineScope.isActive).isFalse()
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

        assertThat(scenario.viewModel.retainedInstance).isSameInstanceAs(closeable)
        assertThat(closeCount).isEqualTo(0)

        scenario.close()

        assertThat(closeCount).isEqualTo(1)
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

        assertThat(vm.retainedInstance).isEqualTo("plain_value")
    }
}
