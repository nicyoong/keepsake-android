package com.keepsake.domain.search

/**
 * The state of the derived index. [missingDocuments] are active documents with no
 * index row and [orphanRecords] are index rows whose document is gone or soft
 * deleted, the two inconsistencies a repair fixes.
 */
data class IndexReport(
    val indexedRecords: Int,
    val indexedDocuments: Int,
    val missingDocuments: Int,
    val orphanRecords: Int,
) {
    val isConsistent: Boolean
        get() = missingDocuments == 0 && orphanRecords == 0
}
