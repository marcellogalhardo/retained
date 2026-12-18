package dev.marcellogalhardo.retained.core.internal

import dev.marcellogalhardo.retained.core.InternalRetainedApi
import kotlin.reflect.KClass

// Kotlin/JS does not support KClass.qualifiedName, so resolve the best class name per target.
@InternalRetainedApi
public expect val KClass<*>.canonicalName: String?
