package dev.marcellogalhardo.retained.navigation

import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import dev.marcellogalhardo.retained.core.InternalRetainedApi
import dev.marcellogalhardo.retained.core.Retained
import dev.marcellogalhardo.retained.core.RetainedEntry
import dev.marcellogalhardo.retained.core.retain

/**
 * Returns a [Retained] delegate scoped to the [NavBackStackEntry] supplied by [findNavGraph].
 *
 * Access this property only after the navigation graph is on the [NavController] back stack.
 * Earlier access throws [IllegalStateException].
 *
 * @param findNavGraph Supplies the [NavBackStackEntry] that scopes the retained instance.
 * @param key Unique key identifying the retained instance within the navigation graph scope.
 * @param instantiate Factory that creates the retained instance on first access.
 * @see retain
 */
@OptIn(InternalRetainedApi::class)
public inline fun <reified T : Any> retainInNavGraph(
    noinline findNavGraph: () -> NavBackStackEntry,
    key: String = T::class.qualifiedName ?: T::class.simpleName ?: "RetainedInstance",
    noinline instantiate: (RetainedEntry) -> T,
): Retained<T> =
    retain(
        findOwner = findNavGraph,
        key = key,
        instantiate = instantiate,
    )

/**
 * Returns a [Retained] delegate scoped to this [NavBackStackEntry].
 *
 * Access this property only while this entry is on the [NavController] back stack.
 * Earlier access throws [IllegalStateException].
 *
 * @param key Unique key identifying the retained instance within this entry scope.
 * @param instantiate Factory that creates the retained instance on first access.
 * @see retainInNavGraph
 */
@OptIn(InternalRetainedApi::class)
public inline fun <reified T : Any> NavBackStackEntry.retain(
    key: String = T::class.qualifiedName ?: T::class.simpleName ?: "RetainedInstance",
    noinline instantiate: (RetainedEntry) -> T,
): Retained<T> =
    retain(
        findOwner = { this },
        key = key,
        instantiate = instantiate,
    )
