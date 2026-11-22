package com.keepsake.domain.search

/**
 * The part of the index that produced a match. [TEXT] is extracted document text,
 * [METADATA] is fields, entities, events and tags, [TITLE] and [FILENAME] are the
 * document identity columns.
 */
enum class SearchCategory { TITLE, FILENAME, TEXT, METADATA }
