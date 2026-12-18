package dev.marcellogalhardo.retained.navigation.fragment

import androidx.annotation.IdRes
import androidx.fragment.app.Fragment
import androidx.navigation.NavController
import androidx.navigation.fragment.findNavController
import dev.marcellogalhardo.retained.core.Retained
import dev.marcellogalhardo.retained.core.RetainedEntry
import dev.marcellogalhardo.retained.core.retain
import dev.marcellogalhardo.retained.navigation.retainInNavGraph

/**
 * Returns a [Retained] delegate scoped to the navigation graph identified by [navGraphId].
 *
 * ```
 * class MyFragment : Fragment() {
 *     val presenter by retainInNavGraph(R.navigation.main) { Presenter() }
 * }
 * ```
 *
 * Access this property only after the navigation graph is on the [NavController] back stack.
 * Earlier access throws [IllegalStateException].
 *
 * @param navGraphId ID of a navigation graph on the [NavController] back stack.
 * @param key Unique key identifying the retained instance within the navigation graph scope.
 * @param instantiate Factory that creates the retained instance on first access.
 * @see retain
 */
public inline fun <reified T : Any> Fragment.retainInNavGraph(
    @IdRes navGraphId: Int,
    key: String = T::class.qualifiedName ?: T::class.simpleName ?: "RetainedInstance",
    noinline instantiate: (RetainedEntry) -> T,
): Retained<T> =
    retainInNavGraph(
        findNavGraph = { findNavController().getBackStackEntry(navGraphId) },
        key = key,
        instantiate = instantiate,
    )
