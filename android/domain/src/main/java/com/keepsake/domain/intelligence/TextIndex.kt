package com.keepsake.domain.intelligence

import com.keepsake.core.model.Chunk

/**
 * Indexes chunk text by line so a label, date or amount resolves to a page, a chunk id
 * and exact offsets. Chunk offsets stay page-local because a chunk is a substring of
 * its page.
 */
class TextIndex private constructor(val lines: List<LocatedLine>) {

    fun labeled(vararg labels: String): LabeledText? {
        if (labels.isEmpty()) return null
        val alternatives = labels.sortedByDescending { it.length }
            .joinToString("|") { Regex.escape(it) }
        val pattern = Regex("(?i)^\\s*(?:$alternatives)\\b\\s*[:#-]?\\s*(.+?)\\s*$")
        return lines.firstNotNullOfOrNull { line ->
            val match = pattern.find(line.text) ?: return@firstNotNullOfOrNull null
            val group = match.groups[1] ?: return@firstNotNullOfOrNull null
            val raw = group.value.trim()
            if (raw.isEmpty()) return@firstNotNullOfOrNull null
            val leading = group.value.indexOf(raw)
            LabeledText(
                label = labels.firstOrNull { line.text.trimStart().startsWith(it, ignoreCase = true) }
                    ?: labels.first(),
                line = line,
                value = raw,
                valueStart = line.start + group.range.first + leading,
                valueEnd = line.start + group.range.first + leading + raw.length,
            )
        }
    }

    /** First non blank line, used as a title fallback. */
    fun firstMeaningfulLine(): LocatedLine? = lines.firstOrNull { it.text.isNotBlank() }

    companion object {
        fun of(chunks: List<Chunk>): TextIndex {
            val lines = mutableListOf<LocatedLine>()
            chunks.sortedBy { it.seq }.forEach { chunk ->
                var offset = 0
                chunk.text.split('\n').forEach { line ->
                    lines += LocatedLine(chunk.page, chunk.id, line, offset)
                    offset += line.length + 1
                }
            }
            return TextIndex(lines)
        }
    }
}
