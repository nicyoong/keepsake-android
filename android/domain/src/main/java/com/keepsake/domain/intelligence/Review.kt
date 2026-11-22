package com.keepsake.domain.intelligence

/** How a value was produced. */
enum class ExtractionMethod { RULE, PATTERN, PROVIDER, USER }

/** Review state of a classification, field or event. */
enum class ReviewStatus {
    MACHINE,
    CONFIRMED,
    EDITED,
    REJECTED,
    UNCERTAIN,
    ;

    val isUserSet: Boolean
        get() = this != MACHINE
}

/** Severity of a validation issue found during extraction. */
enum class IssueSeverity { INFO, WARNING, REVIEW }
