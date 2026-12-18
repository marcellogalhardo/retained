@file:OptIn(ExperimentalRetainedApi::class)

package dev.marcellogalhardo.retained.compose

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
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
import androidx.test.core.app.launchActivity
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import dev.marcellogalhardo.retained.activity.EmptyActivity
import dev.marcellogalhardo.retained.core.ExperimentalRetainedApi
import dev.marcellogalhardo.retained.core.RetainedEntry
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.shadows.ShadowLooper

@RunWith(AndroidJUnit4::class)
internal class ComposeRetainedTest {
    @Test
    fun `should retain object in Compose across Activity recreation and close once on destroy`() {
        launchActivity<EmptyActivity>().run {
            var captured: ComposeCounter? = null
            onActivity { activity ->
                val composeView =
                    ComposeView(activity).apply {
                        setContent {
                            val counter = retain { entry -> ComposeCounter(entry) }
                            counter.count = 5
                            captured = counter
                        }
                    }
                activity.setContentView(composeView)
            }
            assertThat(captured?.count).isEqualTo(5)
            assertThat(captured?.closeCount).isEqualTo(0)

            recreate()

            var afterRecreate: ComposeCounter? = null
            onActivity { activity ->
                val composeView =
                    ComposeView(activity).apply {
                        setContent {
                            afterRecreate = retain { entry -> ComposeCounter(entry) }
                        }
                    }
                activity.setContentView(composeView)
            }
            assertThat(afterRecreate).isSameInstanceAs(captured)
            assertThat(afterRecreate?.count).isEqualTo(5)

            moveToState(Lifecycle.State.DESTROYED)
            assertThat(afterRecreate?.closeCount).isEqualTo(1)
        }
    }

    @Test
    fun `should retain distinct instances by key and via retainInActivity in Compose`() {
        launchActivity<EmptyActivity>().run {
            var first: ComposeCounter? = null
            var second: ComposeCounter? = null
            var inActivity: ComposeCounter? = null

            onActivity { activity ->
                val composeView =
                    ComposeView(activity).apply {
                        setContent {
                            first = retain(key = "a") { entry -> ComposeCounter(entry) }
                            second = retain(key = "b") { entry -> ComposeCounter(entry) }
                            inActivity = retainInActivity(key = "act") { entry -> ComposeCounter(entry) }
                        }
                    }
                activity.setContentView(composeView)
            }

            assertThat(first).isNotNull()
            assertThat(second).isNotNull()
            assertThat(inActivity).isNotNull()
            assertThat(first).isNotSameInstanceAs(second)
            assertThat(first?.entry?.key).isEqualTo("a")
            assertThat(second?.entry?.key).isEqualTo("b")
            assertThat(inActivity?.entry?.key).isEqualTo("act")
        }
    }

    @Test
    fun `should switch retained instance when owner changes in Compose`() {
        launchActivity<EmptyActivity>().run {
            val secondOwner = TestComposeOwner()
            var current: ComposeCounter? = null

            onActivity { activity ->
                val ownerState = mutableStateOf<ViewModelStoreOwner>(activity)
                val composeView =
                    ComposeView(activity).apply {
                        setContent {
                            current = retain(owner = ownerState.value, key = "same") { entry -> ComposeCounter(entry) }
                        }
                    }
                activity.setContentView(composeView)
                val firstInstance = current
                assertThat(firstInstance).isNotNull()

                ownerState.value = secondOwner
                ShadowLooper.idleMainLooper()

                assertThat(current).isNotNull()
                assertThat(current).isNotSameInstanceAs(firstInstance)
            }
        }
    }
}

private class TestComposeOwner :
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
                set(SAVED_STATE_REGISTRY_OWNER_KEY, this@TestComposeOwner)
                set(VIEW_MODEL_STORE_OWNER_KEY, this@TestComposeOwner)
            }

    init {
        savedStateRegistryController.performAttach()
        enableSavedStateHandles()
        savedStateRegistryController.performRestore(null)
    }
}

private class ComposeCounter(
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
