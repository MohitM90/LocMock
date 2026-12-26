package de.mohit.locmock.core.common.annotations

/**
 * Excludes the annotated class, function, or file from the JaCoCo coverage report. JaCoCo skips
 * code annotated with a runtime-retained annotation whose name contains "Generated". On a file,
 * it excludes the file facade class, including the lambdas compiled into it.
 */
@Target(
    AnnotationTarget.FILE,
    AnnotationTarget.CLASS,
    AnnotationTarget.FUNCTION,
    AnnotationTarget.CONSTRUCTOR,
    AnnotationTarget.PROPERTY_GETTER,
    AnnotationTarget.PROPERTY_SETTER,
)
@Retention(AnnotationRetention.RUNTIME)
annotation class ExcludeFromJacocoGeneratedReport
