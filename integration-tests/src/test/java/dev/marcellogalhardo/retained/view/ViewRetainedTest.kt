package dev.marcellogalhardo.retained.view

import android.content.ContextWrapper
import android.view.View
import android.widget.LinearLayout
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ApplicationProvider
import androidx.test.core.app.launchActivity
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import dev.marcellogalhardo.retained.activity.EmptyActivity
import dev.marcellogalhardo.retained.core.Retained
import dev.marcellogalhardo.retained.core.RetainedEntry
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
internal class ViewRetainedTest {
    @Test
    fun `should retain object when View host Activity is recreated`() {
        launchActivity<EmptyActivity>().run {
            onActivity { activity ->
                val view = View(activity)
                activity.setContentView(view)

                val vm by view.retain { entry -> ViewCounter(entry) }
                vm.count = 3
            }
            recreate()
            onActivity { activity ->
                val view = View(activity)
                activity.setContentView(view)

                val vm by view.retain { entry -> ViewCounter(entry) }
                assertThat(vm.count).isEqualTo(3)
            }
        }
    }

    @Test
    fun `should throw when accessing View retain before attached`() {
        launchActivity<EmptyActivity>().run {
            onActivity { activity ->
                val detachedView = View(activity)
                val retained = detachedView.retain { entry -> ViewCounter(entry) }

                assertThrows(IllegalStateException::class.java) {
                    val _ = retained.value
                }
            }
        }
    }

    @Test
    fun `should retain object via retainInView with name and view id key`() {
        launchActivity<EmptyActivity>().run {
            onActivity { activity ->
                val view = View(activity).apply { id = 99 }
                activity.setContentView(view)

                val vm by retainInView(findView = { view }) { entry -> ViewCounter(entry) }
                assertThat(vm.entry.key).isEqualTo("${ViewCounter::class.qualifiedName}:99")
            }
        }
    }

    @Test
    fun `should isolate retained instances by view id and type`() {
        launchActivity<EmptyActivity>().run {
            onActivity { activity ->
                val firstView = View(activity).apply { id = 101 }
                val secondView = View(activity).apply { id = 102 }
                val container =
                    LinearLayout(activity).apply {
                        addView(firstView)
                        addView(secondView)
                    }
                activity.setContentView(container)

                val firstCounter by firstView.retain { entry -> ViewCounter(entry) }
                val secondCounter by secondView.retain { entry -> ViewCounter(entry) }
                val otherType by firstView.retain { entry -> SecondaryViewState(entry) }
                val activityFirst by firstView.retainInActivity { entry -> ViewCounter(entry) }
                val activitySecond by secondView.retainInActivity { entry -> ViewCounter(entry) }

                assertThat(firstCounter).isNotSameInstanceAs(secondCounter)
                assertThat(firstCounter.entry.key).isEqualTo("${ViewCounter::class.qualifiedName}:101")
                assertThat(secondCounter.entry.key).isEqualTo("${ViewCounter::class.qualifiedName}:102")
                assertThat(otherType.entry.key).isEqualTo("${SecondaryViewState::class.qualifiedName}:101")
                assertThat(activityFirst).isSameInstanceAs(firstCounter)
                assertThat(activitySecond).isSameInstanceAs(secondCounter)
            }
        }
    }

    @Test
    fun `should retain object via View retainInActivity including wrapped Context`() {
        launchActivity<EmptyActivity>().run {
            var retained: Retained<ViewCounter>? = null
            onActivity { activity ->
                val wrapped = ContextWrapper(activity)
                val view = View(wrapped)

                val instance = view.retainInActivity { entry -> ViewCounter(entry) }
                instance.value.count = 11
                retained = instance
            }
            recreate()
            onActivity { activity ->
                val view = View(activity)
                val vm by view.retainInActivity { entry -> ViewCounter(entry) }
                assertThat(vm.count).isEqualTo(11)
            }
            moveToState(Lifecycle.State.DESTROYED)
            assertThat(retained?.value?.closeCount).isEqualTo(1)
        }
    }

    @Test
    fun `should throw when View retainInActivity has non-Activity Context`() {
        val view = View(ApplicationProvider.getApplicationContext())
        val retained = view.retainInActivity { entry -> ViewCounter(entry) }

        assertThrows(IllegalStateException::class.java) {
            val _ = retained.value
        }
    }
}

private class ViewCounter(
    val entry: RetainedEntry,
) : AutoCloseable {
    var closeCount: Int = 0

    var count: Int
        get() = entry.savedStateHandle["count"] ?: 0
        set(value) {
            entry.savedStateHandle["count"] = value
        }

    override fun close() {
        closeCount++
    }
}

private class SecondaryViewState(
    val entry: RetainedEntry,
)
