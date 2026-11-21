package com.keepsake.domain.processing

/**
 * Conservative normalization of extracted text. It only repairs artifacts that are
 * certain, such as CRLF line endings, tabs, unicode spaces and control characters.
 * Paragraph breaks survive, so tables and identifiers are not rewritten.
 */
object TextNormalizer {

    fun normalize(raw: String): String {
        if (raw.isEmpty()) return ""
        val lines = ArrayList<String>()
        var pendingBlank = false
        for (line in raw.replace("\r\n", "\n").replace('\r', '\n').split('\n')) {
            val text = normalizeLine(line)
            if (text.isEmpty()) {
                pendingBlank = lines.isNotEmpty()
            } else {
                if (pendingBlank) lines.add("")
                pendingBlank = false
                lines.add(text)
            }
        }
        while (lines.lastOrNull() == "") lines.removeAt(lines.lastIndex)
        return lines.joinToString("\n")
    }

    /** Collapses whitespace runs inside one line and drops invisible characters. */
    private fun normalizeLine(line: String): String {
        val out = StringBuilder(line.length)
        var pendingSpace = false
        for (character in line) {
            when {
                character == '\u00AD' || character == '\u200B' || character == '\uFEFF' -> Unit
                character.isWhitespace() -> pendingSpace = out.isNotEmpty()
                character.isISOControl() -> Unit
                else -> {
                    if (pendingSpace) out.append(' ')
                    pendingSpace = false
                    out.append(character)
                }
            }
        }
        return out.toString()
    }
}
