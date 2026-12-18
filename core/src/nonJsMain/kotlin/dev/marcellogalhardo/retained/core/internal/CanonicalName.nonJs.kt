package dev.marcellogalhardo.retained.core.internal

import dev.marcellogalhardo.retained.core.InternalRetainedApi
import kotlin.reflect.KClass

@InternalRetainedApi
public actual val KClass<*>.canonicalName: String?
    get() = qualifiedName ?: simpleName
