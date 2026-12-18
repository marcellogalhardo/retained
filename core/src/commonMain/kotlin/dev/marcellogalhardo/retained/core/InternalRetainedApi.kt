package dev.marcellogalhardo.retained.core

/**
 * Marks internal Retained APIs.
 * Do not use outside `dev.marcellogalhardo.retained`; signatures and behavior may change without notice.
 */
@Retention(value = AnnotationRetention.BINARY)
@Target(
    AnnotationTarget.CLASS,
    AnnotationTarget.FUNCTION,
    AnnotationTarget.TYPEALIAS,
    AnnotationTarget.PROPERTY,
)
@RequiresOptIn(level = RequiresOptIn.Level.ERROR)
public annotation class InternalRetainedApi
