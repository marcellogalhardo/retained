package dev.marcellogalhardo.retained.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisallowComposableCalls
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import dev.marcellogalhardo.retained.core.InternalRetainedApi
import dev.marcellogalhardo.retained.core.RetainedEntry
import dev.marcellogalhardo.retained.core.internal.canonicalName
import dev.marcellogalhardo.retained.core.retain

/**
 * Returns an existing retained instance of [T] or creates one scoped to [owner].
 *
 * ```
 * @Composable
 * fun MyComposable() {
 *     val presenter = retain { Presenter() }
 * }
 * class Presenter(val name: String = "")
 * ```
 *
 * @param owner [ViewModelStoreOwner] that scopes the retained instance. Defaults to
 *   [LocalViewModelStoreOwner].
 * @param key Unique key identifying the retained instance within [owner].
 * @param instantiate Factory that creates the retained instance on first access.
 * @see dev.marcellogalhardo.retained.core.retain
 */
@OptIn(InternalRetainedApi::class)
@Composable
public inline fun <reified T : Any> retain(
    owner: ViewModelStoreOwner =
        checkNotNull(LocalViewModelStoreOwner.current) {
            "No ViewModelStoreOwner was provided via LocalViewModelStoreOwner"
        },
    key: String = T::class.canonicalName ?: "RetainedInstance",
    noinline instantiate: @DisallowComposableCalls (RetainedEntry) -> T,
): T =
    // Key on both owner and key so switching owners does not return a stale instance.
    remember(owner, key) {
        retain(
            key = key,
            findOwner = { owner },
            instantiate = instantiate,
        ).value
    }
