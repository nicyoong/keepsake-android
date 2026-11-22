package com.keepsake.domain.intelligence

/** Adds an explicit review issue when the classifier is not confident enough. */
internal fun classificationIssues(classification: ClassificationResult): List<ExtractionIssue> =
    listOfNotNull(
        ExtractionIssue(
            "classification_needs_review",
            IssueSeverity.REVIEW,
            null,
            "Document type is ambiguous, confirm it",
        ).takeIf { classification.reviewRequired },
    )
