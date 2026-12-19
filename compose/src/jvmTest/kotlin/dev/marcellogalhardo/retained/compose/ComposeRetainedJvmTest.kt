package dev.marcellogalhardo.retained.compose

import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composition
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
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
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import dev.marcellogalhardo.retained.core.RetainedEntry
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame

internal class ComposeRetainedJvmTest {
    @Test
    fun retain_reusesInstanceAcrossCompositionsAndClosesOnceOnClear() =
        runCompositionTest {
            val owner = TestJvmOwner()
            var first: JvmRetainedState? = null
            var second: JvmRetainedState? = null

            setContent {
                CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                    first = retain { entry -> JvmRetainedState(entry) }
                }
            }
            // Dispose and recompose under the same owner (simulates config change / re-entry).
            dispose()

            runCompositionTest {
                setContent {
                    CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                        second = retain { entry -> JvmRetainedState(entry) }
                    }
                }
            }

            assertSame(first, second)
            assertEquals(JvmRetainedState::class.qualifiedName, first!!.entry.key)
            assertEquals(0, first.closeCount)

            owner.viewModelStore.clear()

            assertEquals(1, first.closeCount)
        }

    @Test
    fun retain_switchesInstanceWhenOwnerChangesAndIsolatesKeys() =
        runCompositionTest {
            val firstOwner = TestJvmOwner()
            val secondOwner = TestJvmOwner()
            val activeOwner = mutableStateOf<ViewModelStoreOwner>(firstOwner)
            var current: JvmRetainedState? = null
            var otherKey: JvmRetainedState? = null

            setContent {
                current = retain(owner = activeOwner.value, key = "primary") { entry -> JvmRetainedState(entry) }
                otherKey = retain(owner = activeOwner.value, key = "secondary") { entry -> JvmRetainedState(entry) }
            }

            val fromFirstOwner = current
            assertNotSame(fromFirstOwner, otherKey)

            activeOwner.value = secondOwner
            advanceFrame()

            assertNotSame(fromFirstOwner, current)
            assertEquals("primary", current!!.entry.key)
        }
}

private class JvmRetainedState(
    val entry: RetainedEntry,
) : AutoCloseable {
    var closeCount: Int = 0

    override fun close() {
        closeCount++
    }
}

private class TestJvmOwner :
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
                set(SAVED_STATE_REGISTRY_OWNER_KEY, this@TestJvmOwner)
                set(VIEW_MODEL_STORE_OWNER_KEY, this@TestJvmOwner)
            }

    init {
        savedStateRegistryController.performAttach()
        enableSavedStateHandles()
        savedStateRegistryController.performRestore(null)
    }
}

private class CompositionHarness(
    private val composition: Composition,
    private val clock: BroadcastFrameClock,
    private var frameTimeNanos: Long = 0L,
) {
    suspend fun setContent(content: @Composable () -> Unit) {
        composition.setContent(content)
        advanceFrame()
    }

    suspend fun advanceFrame() {
        Snapshot.sendApplyNotifications()
        yield()
        frameTimeNanos += 16_000_000L
        clock.sendFrame(frameTimeNanos)
        yield()
    }

    fun dispose() {
        composition.dispose()
    }
}

private class EmptyApplier : AbstractApplier<Unit>(Unit) {
    override fun insertBottomUp(
        index: Int,
        instance: Unit,
    ) = Unit

    override fun insertTopDown(
        index: Int,
        instance: Unit,
    ) = Unit

    override fun move(
        from: Int,
        to: Int,
        count: Int,
    ) = Unit

    override fun remove(
        index: Int,
        count: Int,
    ) = Unit

    override fun onClear() = Unit
}

private fun runCompositionTest(block: suspend CompositionHarness.() -> Unit) =
    runBlocking {
        val clock = BroadcastFrameClock()
        val recomposer = Recomposer(coroutineContext + clock)
        val recomposerJob =
            launch(clock, start = CoroutineStart.UNDISPATCHED) {
                recomposer.runRecomposeAndApplyChanges()
            }
        val composition = Composition(EmptyApplier(), recomposer)
        val harness = CompositionHarness(composition, clock)
        try {
            harness.block()
        } finally {
            composition.dispose()
            recomposer.close()
            recomposerJob.cancel()
        }
    }
