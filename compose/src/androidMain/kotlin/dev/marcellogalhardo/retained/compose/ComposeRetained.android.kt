package dev.marcellogalhardo.retained.compose

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisallowComposableCalls
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import dev.marcellogalhardo.retained.core.ExperimentalRetainedApi
import dev.marcellogalhardo.retained.core.RetainedEntry

/**
 * Returns an existing retained instance of [T] or creates one scoped to the host
 * [ComponentActivity].
 *
 * ```
 * @Composable
 * fun MyComposable() {
 *     val presenter = retainInActivity { Presenter() }
 * }
 * class Presenter(val name: String = "")
 * ```
 *
 * @param key Unique key identifying the retained instance within the activity scope.
 * @param instantiate Factory that creates the retained instance on first access.
 * @see retain
 */
@ExperimentalRetainedApi
@Composable
public inline fun <reified T : Any> retainInActivity(
    key: String = T::class.qualifiedName ?: T::class.simpleName ?: "RetainedInstance",
    noinline instantiate: @DisallowComposableCalls (RetainedEntry) -> T,
): T {
    val context = LocalContext.current
    return retain(
        key = key,
        owner = remember(context) { context.findActivity() },
        instantiate = instantiate,
    )
}

// Unwrap ContextWrapper layers (such as ContextThemeWrapper) to reach the host Activity.
@PublishedApi
internal tailrec fun Context.findActivity(): ComponentActivity =
    when (this) {
        is ComponentActivity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> error("Your view is not attached to an activity.")
    }
