package dev.marcellogalhardo.retained.core

/**
 * Marks experimental Retained APIs.
 * Behavior or signatures may change or be removed in future releases without notice.
 */
@Retention(value = AnnotationRetention.BINARY)
@Target(
    AnnotationTarget.CLASS,
    AnnotationTarget.FUNCTION,
    AnnotationTarget.TYPEALIAS,
    AnnotationTarget.PROPERTY,
)
@RequiresOptIn(level = RequiresOptIn.Level.WARNING)
public annotation class ExperimentalRetainedApi
