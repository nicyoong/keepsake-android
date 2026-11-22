package com.keepsake.domain.intelligence

import java.math.BigDecimal

/**
 * Exact decimal parsing for financial values. Supported forms are 1250.00, 1,250.00,
 * 1.250,00 and 1250,00. More than two decimal digits is rejected instead of rounded,
 * because rounding money silently changes the value.
 */
object DecimalParser {
    private val INTEGER_LIMIT = BigDecimal("1000000000000")

    fun parse(raw: String): BigDecimal? {
        val text = raw.trim().replace(" ", "")
        val sign = if (text.startsWith("-")) -1 else 1
        val digits = text.removePrefix("-").removePrefix("+")
        val european = Regex("""\d{1,3}(\.\d{3})+,\d{1,2}""").matches(digits)
        val decimalComma = Regex("""\d+,\d{1,2}""").matches(digits)
        val grouped = Regex("""\d{1,3}(,\d{3})+(\.\d{1,2})?""").matches(digits)
        val plain = Regex("""\d+(\.\d{1,2})?""").matches(digits)
        val parsed = when {
            european -> BigDecimal(digits.replace(".", "").replace(",", "."))
            decimalComma -> BigDecimal(digits.replace(",", "."))
            grouped || plain -> BigDecimal(digits.replace(",", ""))
            else -> return null
        }
        return parsed.multiply(BigDecimal(sign)).takeIf { it.abs() < INTEGER_LIMIT }
    }

    /** True for a decimal comma with no thousands mark, which two locales read differently. */
    fun isAmbiguous(raw: String): Boolean {
        val text = raw.trim().replace(" ", "")
        return text.contains(",") && !text.contains(".") &&
            Regex("""\d+,\d{1,2}""").matches(text)
    }
}
