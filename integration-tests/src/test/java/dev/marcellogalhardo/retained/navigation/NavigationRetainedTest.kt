package dev.marcellogalhardo.retained.navigation

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.testing.launchFragmentInContainer
import androidx.lifecycle.Lifecycle
import androidx.navigation.createGraph
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.fragment.fragment
import androidx.navigation.navigation
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import dev.marcellogalhardo.retained.core.RetainedEntry
import dev.marcellogalhardo.retained.navigation.fragment.retainInNavGraph
import dev.marcellogalhardo.retained.navigation.view.retainInNavGraph
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
internal class NavigationRetainedTest {
    @Test
    fun `should retain object scoped to NavBackStackEntry and close when destroyed`() {
        launchFragmentInContainer { NavHostFragment() }.run {
            var retainedCounter: NavCounter? = null
            onFragment { navHost ->
                setupGraph(navHost)
                val navController = navHost.navController
                val entry = navController.getBackStackEntry(GRAPH_ID)

                val first by entry.retain { retainedEntry -> NavCounter(retainedEntry) }
                val second by retainInNavGraph(findNavGraph = { entry }) { retainedEntry ->
                    NavCounter(retainedEntry)
                }

                first.count = 7
                assertThat(first).isSameInstanceAs(second)
                assertThat(first.entry.key).isEqualTo(NavCounter::class.java.name)
                assertThat(first.entry.retainedClass).isEqualTo(NavCounter::class)
                assertThat(first.closeCount).isEqualTo(0)
                retainedCounter = first
            }
            moveToState(Lifecycle.State.DESTROYED)
            assertThat(retainedCounter?.closeCount).isEqualTo(1)
        }
    }

    @Test
    fun `should retain object via Fragment retainInNavGraph and View retainInNavGraph`() {
        launchFragmentInContainer { NavHostFragment() }.run {
            onFragment { navHost ->
                setupGraph(navHost)
                val fragment = navHost.childFragmentManager.primaryNavigationFragment!!

                val fragmentVm by fragment.retainInNavGraph(GRAPH_ID) { entry -> NavCounter(entry) }
                fragmentVm.count = 15

                val view = fragment.requireView()
                val viewVm by view.retainInNavGraph(
                    navGraphId = GRAPH_ID,
                    key = NavCounter::class.java.name,
                ) { entry -> NavCounter(entry) }

                assertThat(viewVm).isSameInstanceAs(fragmentVm)
                assertThat(viewVm.count).isEqualTo(15)
            }
        }
    }

    @Test
    fun `should close retained object when nested nav graph is popped`() {
        launchFragmentInContainer { NavHostFragment() }.run {
            onFragment { navHost ->
                setupGraph(navHost)
                val navController = navHost.navController
                navController.navigate(SUB_GRAPH_ID)
                navHost.childFragmentManager.executePendingTransactions()

                val subEntry = navController.getBackStackEntry(SUB_GRAPH_ID)
                val vm by subEntry.retain { entry -> NavCounter(entry) }
                assertThat(vm.closeCount).isEqualTo(0)

                navController.popBackStack(SUB_GRAPH_ID, inclusive = true)
                navHost.childFragmentManager.executePendingTransactions()
                assertThat(vm.closeCount).isEqualTo(1)
            }
        }
    }

    @Test
    fun `should isolate View retainInNavGraph instances by view id and type`() {
        launchFragmentInContainer { NavHostFragment() }.run {
            onFragment { navHost ->
                setupGraph(navHost)
                val fragment = navHost.childFragmentManager.primaryNavigationFragment as NavTestFragment
                val firstView = fragment.firstChild
                val secondView = fragment.secondChild

                val firstCounter by firstView.retainInNavGraph(GRAPH_ID) { entry -> NavCounter(entry) }
                val secondCounter by secondView.retainInNavGraph(GRAPH_ID) { entry -> NavCounter(entry) }
                val otherType by firstView.retainInNavGraph(GRAPH_ID) { entry -> SecondaryNavState(entry) }

                assertThat(firstCounter).isNotSameInstanceAs(secondCounter)
                assertThat(firstCounter.entry.key).isEqualTo("${NavCounter::class.qualifiedName}:3001")
                assertThat(secondCounter.entry.key).isEqualTo("${NavCounter::class.qualifiedName}:3002")
                assertThat(otherType.entry.key).isEqualTo("${SecondaryNavState::class.qualifiedName}:3001")
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun setupGraph(navHost: NavHostFragment) {
        navHost.navController.graph =
            navHost.navController.createGraph(id = GRAPH_ID, startDestination = DEST_ID) {
                fragment<NavTestFragment>(DEST_ID)
                navigation(id = SUB_GRAPH_ID, startDestination = SUB_DEST_ID) {
                    fragment<NavTestFragment>(SUB_DEST_ID)
                }
            }
        navHost.childFragmentManager.executePendingTransactions()
    }

    private companion object {
        const val GRAPH_ID = 2001
        const val DEST_ID = 2002
        const val SUB_GRAPH_ID = 2003
        const val SUB_DEST_ID = 2004
    }
}

internal class NavTestFragment : Fragment() {
    lateinit var firstChild: View
        private set

    lateinit var secondChild: View
        private set

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val context = requireContext()
        firstChild = View(context).apply { id = 3001 }
        secondChild = View(context).apply { id = 3002 }
        return LinearLayout(context).apply {
            addView(firstChild)
            addView(secondChild)
        }
    }
}

private class SecondaryNavState(
    val entry: RetainedEntry,
)

private class NavCounter(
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
