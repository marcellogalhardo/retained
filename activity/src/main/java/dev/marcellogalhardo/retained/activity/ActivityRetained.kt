package dev.marcellogalhardo.retained.activity

import android.app.Application
import androidx.activity.ComponentActivity
import dev.marcellogalhardo.retained.core.InternalRetainedApi
import dev.marcellogalhardo.retained.core.Retained
import dev.marcellogalhardo.retained.core.RetainedEntry
import dev.marcellogalhardo.retained.core.retain

/**
 * Returns a [Retained] delegate scoped to the [ComponentActivity] supplied by [findActivity].
 *
 * ```
 * class MyActivity : ComponentActivity() {
 *     val presenter by retainInActivity(findActivity = { this }) { Presenter() }
 * }
 * class Presenter(val name: String = "")
 * ```
 *
 * Access this property only after the [ComponentActivity] is attached to the [Application].
 * Earlier access throws [IllegalStateException].
 *
 * @param findActivity Supplies the [ComponentActivity] that scopes the retained instance.
 * @param key Unique key identifying the retained instance within the activity scope.
 * @param instantiate Factory that creates the retained instance on first access.
 * @see retain
 */
@OptIn(InternalRetainedApi::class)
public inline fun <reified T : Any> retainInActivity(
    noinline findActivity: () -> ComponentActivity,
    key: String = T::class.qualifiedName ?: T::class.simpleName ?: "RetainedInstance",
    noinline instantiate: (RetainedEntry) -> T,
): Retained<T> =
    retain(
        findOwner = findActivity,
        key = key,
        instantiate = instantiate,
    )

/**
 * Returns a [Retained] delegate scoped to this [ComponentActivity].
 *
 * ```
 * class MyActivity : ComponentActivity() {
 *     val presenter by retain { Presenter() }
 * }
 * class Presenter(val name: String = "")
 * ```
 *
 * Access this property only after this [ComponentActivity] is attached to the [Application].
 * Earlier access throws [IllegalStateException].
 *
 * @param key Unique key identifying the retained instance within the activity scope.
 * @param instantiate Factory that creates the retained instance on first access.
 * @see retainInActivity
 */
public inline fun <reified T : Any> ComponentActivity.retain(
    key: String = T::class.qualifiedName ?: T::class.simpleName ?: "RetainedInstance",
    noinline instantiate: (RetainedEntry) -> T,
): Retained<T> =
    retainInActivity(
        findActivity = { this },
        key = key,
        instantiate = instantiate,
    )
