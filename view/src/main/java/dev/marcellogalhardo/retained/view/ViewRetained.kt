package dev.marcellogalhardo.retained.view

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.findViewTreeViewModelStoreOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.navigation.NavBackStackEntry
import dev.marcellogalhardo.retained.core.ExperimentalRetainedApi
import dev.marcellogalhardo.retained.core.InternalRetainedApi
import dev.marcellogalhardo.retained.core.Retained
import dev.marcellogalhardo.retained.core.RetainedEntry
import dev.marcellogalhardo.retained.core.retain

/**
 * Returns a [Retained] delegate scoped to the [ViewModelStoreOwner] of the [View] supplied by
 * [findView].
 *
 * ```
 * class MyView(context: Context) : View(context) {
 *     val presenter by retainInView(findView = { this }) { Presenter() }
 * }
 * class Presenter(val name: String = "")
 * ```
 *
 * Access this property only after the [View] is attached ([View.isAttachedToWindow]).
 * Earlier access throws [IllegalStateException].
 *
 * @param findView Supplies the [View] used to look up the [ViewModelStoreOwner].
 * @param key Unique key identifying the retained instance within the owner scope.
 * @param instantiate Factory that creates the retained instance on first access.
 * @see retain
 */
@OptIn(InternalRetainedApi::class)
public inline fun <reified T : Any> retainInView(
    noinline findView: () -> View,
    key: String = "${findView().id}:${T::class.java.name}",
    noinline instantiate: (RetainedEntry) -> T,
): Retained<T> =
    retain(
        key = key,
        findOwner = { findView().findViewModelStoreOwnerOrThrow() },
        instantiate = instantiate,
    )

/**
 * Returns a [Retained] delegate scoped to the nearest [ViewModelStoreOwner] for this [View]
 * (such as [NavBackStackEntry], [Fragment], or [Activity]).
 *
 * ```
 * class MyView(context: Context) : View(context) {
 *     val presenter by retain { Presenter() }
 * }
 * class Presenter(val name: String = "")
 * ```
 *
 * Access this property only after this [View] is attached ([View.isAttachedToWindow]).
 * Earlier access throws [IllegalStateException].
 *
 * @param key Unique key identifying the retained instance within the owner scope.
 * @param instantiate Factory that creates the retained instance on first access.
 * @see retainInView
 */
@OptIn(InternalRetainedApi::class)
@ExperimentalRetainedApi
public inline fun <reified T : Any> View.retain(
    key: String = T::class.java.name,
    noinline instantiate: (RetainedEntry) -> T,
): Retained<T> =
    retainInView(
        findView = { this },
        key = key,
        instantiate = instantiate,
    )

/**
 * Returns a [Retained] delegate scoped to the host [ComponentActivity] of this [View].
 *
 * ```
 * class MyView(context: Context) : View(context) {
 *     val presenter by retainInActivity { Presenter() }
 * }
 * class Presenter(val name: String = "")
 * ```
 *
 * Accessible as soon as this [View] is instantiated with an [Activity] context.
 * Throws [IllegalStateException] if the [Context] is not backed by a [ComponentActivity].
 *
 * @param key Unique key identifying the retained instance within the activity scope.
 * @param instantiate Factory that creates the retained instance on first access.
 * @see retain
 */
@OptIn(InternalRetainedApi::class)
@ExperimentalRetainedApi
public inline fun <reified T : Any> View.retainInActivity(
    key: String = T::class.java.name,
    noinline instantiate: (RetainedEntry) -> T,
): Retained<T> =
    retain(
        key = key,
        findOwner = { context.findActivity() },
        instantiate = instantiate,
    )

@PublishedApi
internal fun View.findViewModelStoreOwnerOrThrow(): ViewModelStoreOwner {
    val owner =
        checkNotNull(findViewTreeViewModelStoreOwner()) {
            "Your view is not yet attached, and thus its ViewModelStoreOwner is null."
        }
    // Cache resolved owner on this View to avoid walking the view tree again.
    setViewTreeViewModelStoreOwner(owner)
    return owner
}

// Unwrap ContextWrapper layers (such as ContextThemeWrapper) to reach the host Activity.
@PublishedApi
internal tailrec fun Context.findActivity(): ComponentActivity =
    when (this) {
        is ComponentActivity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> error("Your view is not attached to an activity.")
    }
