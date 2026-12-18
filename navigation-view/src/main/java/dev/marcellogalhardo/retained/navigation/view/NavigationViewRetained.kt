package dev.marcellogalhardo.retained.navigation.view

import android.view.View
import androidx.annotation.IdRes
import androidx.navigation.findNavController
import dev.marcellogalhardo.retained.core.Retained
import dev.marcellogalhardo.retained.core.RetainedEntry
import dev.marcellogalhardo.retained.navigation.retainInNavGraph

/**
 * Returns a [Retained] delegate scoped to the navigation graph identified by [navGraphId].
 *
 * ```
 * class MyView(context: Context) : View(context) {
 *     val presenter by retainInNavGraph(R.navigation.main) { Presenter() }
 * }
 * ```
 *
 * Access this property only after the navigation graph is on the back stack.
 * Earlier access throws [IllegalStateException].
 *
 * @param navGraphId ID of a navigation graph on the back stack.
 * @param key Unique key identifying the retained instance within the navigation graph scope.
 *   Defaults to `<qualifiedName>:<viewId>`.
 * @param instantiate Factory that creates the retained instance on first access.
 * @see retainInNavGraph
 */
public inline fun <reified T : Any> View.retainInNavGraph(
    @IdRes navGraphId: Int,
    key: String = "${T::class.qualifiedName ?: T::class.simpleName ?: "RetainedInstance"}:$id",
    noinline instantiate: (RetainedEntry) -> T,
): Retained<T> =
    retainInNavGraph(
        findNavGraph = { findNavController().getBackStackEntry(navGraphId) },
        key = key,
        instantiate = instantiate,
    )
