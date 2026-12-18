package dev.marcellogalhardo.retained.fragment

import androidx.fragment.app.Fragment
import androidx.fragment.app.testing.launchFragmentInContainer
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import dev.marcellogalhardo.retained.core.Retained
import dev.marcellogalhardo.retained.core.RetainedEntry
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
internal class FragmentRetainedObjectTest {
    @Test
    fun `should retain object when owner is recreated`() {
        launchFragmentInContainer { CounterFragment() }.run {
            onFragment { sut ->
                val vm by sut.retain { entry -> CounterViewModel(entry) }
                val vmInActivity by sut.retainInActivity { entry -> CounterViewModel(entry) }

                vm.count += 1
                vmInActivity.count += 3
            }
            recreate()
            onFragment { sut ->
                val vm by sut.retain { entry -> CounterViewModel(entry) }
                val vmInActivity by sut.retainInActivity { entry -> CounterViewModel(entry) }

                assertThat(vm.count).isEqualTo(1)
                assertThat(vmInActivity.count).isEqualTo(3)
            }
        }
    }

    @Test
    fun `should request correct 'key' when creating a retained object`() {
        launchFragmentInContainer { CounterFragment() }.run {
            onFragment { sut ->
                val vm by sut.retain { entry -> CounterViewModel(entry) }

                assertThat(vm.entry.key).isEqualTo(CounterViewModel::class.java.name)
            }
        }
    }

    @Test
    fun `should request correct 'classRef' when creating a retained object`() {
        launchFragmentInContainer { CounterFragment() }.run {
            onFragment { sut ->
                val vm by sut.retain { entry -> CounterViewModel(entry) }

                assertThat(vm.entry.retainedClass).isEqualTo(CounterViewModel::class)
            }
        }
    }

    @Test
    fun `should call 'close' once when scope is destroyed`() {
        launchFragmentInContainer { CounterFragment() }.run {
            var vm: Retained<CounterViewModel>? = null
            onFragment { sut ->
                vm = sut.retain { entry -> CounterViewModel(entry) }
            }
            assertThat(vm?.value?.closeCount).isEqualTo(0)
            moveToState(Lifecycle.State.DESTROYED)
            assertThat(vm?.value?.closeCount).isEqualTo(1)
        }
    }

    @Test
    fun `should support distinct custom keys for same type`() {
        launchFragmentInContainer { CounterFragment() }.run {
            onFragment { sut ->
                val first by sut.retain(key = "first") { entry -> CounterViewModel(entry) }
                val second by sut.retain(key = "second") { entry -> CounterViewModel(entry) }

                first.count = 5
                second.count = 9

                assertThat(first).isNotSameInstanceAs(second)
                assertThat(first.count).isEqualTo(5)
                assertThat(second.count).isEqualTo(9)
            }
        }
    }

    @Test
    fun `should retain object via retainInFragment`() {
        launchFragmentInContainer { CounterFragment() }.run {
            onFragment { sut ->
                val vm by retainInFragment(findFragment = { sut }) { entry -> CounterViewModel(entry) }
                vm.count = 7
            }
            recreate()
            onFragment { sut ->
                val vm by retainInFragment(findFragment = { sut }) { entry -> CounterViewModel(entry) }
                assertThat(vm.count).isEqualTo(7)
            }
        }
    }
}

internal class CounterViewModel(
    val entry: RetainedEntry,
) : AutoCloseable {
    var closeCount: Int = 0

    var count: Int
        get() = entry.savedStateHandle.get("count") ?: 0
        set(value) {
            entry.savedStateHandle.set("count", value)
        }

    override fun close() {
        closeCount++
    }
}

internal class CounterFragment : Fragment()
