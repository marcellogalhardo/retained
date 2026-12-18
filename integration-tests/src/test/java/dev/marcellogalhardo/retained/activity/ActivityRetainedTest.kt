package dev.marcellogalhardo.retained.activity

import androidx.lifecycle.Lifecycle
import androidx.test.core.app.launchActivity
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import dev.marcellogalhardo.retained.core.Retained
import dev.marcellogalhardo.retained.core.RetainedEntry
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
internal class ActivityRetainedObjectTest {
    @Test
    fun `should retain object when Activity is recreated`() {
        launchActivity<EmptyActivity>().run {
            onActivity { sut ->
                val vm by sut.retain { entry -> CounterViewModel(entry) }
                vm.count += 1
            }
            recreate()
            onActivity { sut ->
                val vm by sut.retain { entry -> CounterViewModel(entry) }
                assertThat(vm.count).isEqualTo(1)
            }
        }
    }

    @Test
    fun `should request correct 'key' when creating a retained object`() {
        launchActivity<EmptyActivity>().run {
            onActivity { sut ->
                val vm by sut.retain { entry -> CounterViewModel(entry) }

                assertThat(vm.entry.key).isEqualTo(CounterViewModel::class.java.name)
            }
        }
    }

    @Test
    fun `should request correct 'classRef' when creating a retained object`() {
        launchActivity<EmptyActivity>().run {
            onActivity { sut ->
                val vm by sut.retain { entry -> CounterViewModel(entry) }

                assertThat(vm.entry.retainedClass).isEqualTo(CounterViewModel::class)
            }
        }
    }

    @Test
    fun `should call 'close' once when scope is destroyed`() {
        launchActivity<EmptyActivity>().run {
            var vm: Retained<CounterViewModel>? = null
            onActivity { sut ->
                vm = sut.retain { entry -> CounterViewModel(entry) }
            }
            assertThat(vm?.value?.closeCount).isEqualTo(0)
            moveToState(Lifecycle.State.DESTROYED)
            assertThat(vm?.value?.closeCount).isEqualTo(1)
        }
    }

    @Test
    fun `should lazily instantiate retained object on first access`() {
        launchActivity<EmptyActivity>().run {
            onActivity { sut ->
                var instantiateCount = 0
                val retained =
                    sut.retain { entry ->
                        instantiateCount++
                        CounterViewModel(entry)
                    }

                assertThat(instantiateCount).isEqualTo(0)
                val first = retained.value
                val second = retained.value
                assertThat(instantiateCount).isEqualTo(1)
                assertThat(first).isSameInstanceAs(second)
            }
        }
    }

    @Test
    fun `should support distinct custom keys for same type`() {
        launchActivity<EmptyActivity>().run {
            onActivity { sut ->
                val first by sut.retain(key = "first") { entry -> CounterViewModel(entry) }
                val second by sut.retain(key = "second") { entry -> CounterViewModel(entry) }

                first.count = 10
                second.count = 20

                assertThat(first).isNotSameInstanceAs(second)
                assertThat(first.entry.key).isEqualTo("first")
                assertThat(second.entry.key).isEqualTo("second")
                assertThat(first.count).isEqualTo(10)
                assertThat(second.count).isEqualTo(20)
            }
        }
    }

    @Test
    fun `should retain object via retainInActivity`() {
        launchActivity<EmptyActivity>().run {
            onActivity { sut ->
                val vm by retainInActivity(findActivity = { sut }) { entry -> CounterViewModel(entry) }
                vm.count = 42
            }
            recreate()
            onActivity { sut ->
                val vm by retainInActivity(findActivity = { sut }) { entry -> CounterViewModel(entry) }
                assertThat(vm.count).isEqualTo(42)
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
