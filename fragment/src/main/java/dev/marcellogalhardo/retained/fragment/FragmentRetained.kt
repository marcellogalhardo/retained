package dev.marcellogalhardo.retained.fragment

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import dev.marcellogalhardo.retained.activity.retainInActivity
import dev.marcellogalhardo.retained.core.InternalRetainedApi
import dev.marcellogalhardo.retained.core.Retained
import dev.marcellogalhardo.retained.core.RetainedEntry
import dev.marcellogalhardo.retained.core.retain

/**
 * Returns a [Retained] delegate scoped to the [Fragment] supplied by [findFragment].
 *
 * ```
 * class MyFragment : Fragment() {
 *     val presenter by retainInFragment(findFragment = { requireParentFragment() }) { Presenter() }
 * }
 * class Presenter(val name: String = "")
 * ```
 *
 * Access this property only after the [Fragment] is attached (after [Fragment.onAttach]).
 * Earlier access throws [IllegalStateException].
 *
 * @param findFragment Supplies the [Fragment] that scopes the retained instance.
 * @param key Unique key identifying the retained instance within the fragment scope.
 * @param instantiate Factory that creates the retained instance on first access.
 * @see retain
 */
@OptIn(InternalRetainedApi::class)
public inline fun <reified T : Any> retainInFragment(
    noinline findFragment: () -> Fragment,
    key: String = T::class.qualifiedName ?: T::class.simpleName ?: "RetainedInstance",
    noinline instantiate: (RetainedEntry) -> T,
): Retained<T> =
    retain(
        findOwner = findFragment,
        key = key,
        instantiate = instantiate,
    )

/**
 * Returns a [Retained] delegate scoped to this [Fragment].
 *
 * ```
 * class MyFragment : Fragment() {
 *     val presenter by retain { Presenter() }
 * }
 * class Presenter(val name: String = "")
 * ```
 *
 * Access this property only after this [Fragment] is attached (after [Fragment.onAttach]).
 * Earlier access throws [IllegalStateException].
 *
 * @param key Unique key identifying the retained instance within the fragment scope.
 * @param instantiate Factory that creates the retained instance on first access.
 * @see retainInFragment
 */
public inline fun <reified T : Any> Fragment.retain(
    key: String = T::class.qualifiedName ?: T::class.simpleName ?: "RetainedInstance",
    noinline instantiate: (RetainedEntry) -> T,
): Retained<T> =
    retainInFragment(
        findFragment = { this },
        key = key,
        instantiate = instantiate,
    )

/**
 * Returns a [Retained] delegate scoped to the host [FragmentActivity].
 *
 * ```
 * class MyFragment : Fragment() {
 *     val presenter by retainInActivity { Presenter() }
 * }
 * class Presenter(val name: String = "")
 * ```
 *
 * Access this property only after this [Fragment] is attached (after [Fragment.onAttach]).
 * Earlier access throws [IllegalStateException].
 *
 * @param key Unique key identifying the retained instance within the activity scope.
 * @param instantiate Factory that creates the retained instance on first access.
 * @see retain
 */
public inline fun <reified T : Any> Fragment.retainInActivity(
    key: String = T::class.qualifiedName ?: T::class.simpleName ?: "RetainedInstance",
    noinline instantiate: (RetainedEntry) -> T,
): Retained<T> =
    retainInActivity(
        findActivity = ::requireActivity,
        key = key,
        instantiate = instantiate,
    )
