package com.keepsake.domain.intelligence

/** Finds amount tokens and attaches a written currency code or symbol when present. */
object AmountParser {
    private val CURRENCY = "MYR|USD|EUR|GBP|SGD|JPY|CNY|AUD|CAD|INR|IDR|THB|PHP|" +
        "HKD|NZD|CHF|SAR|AED|KRW|TWD|VND|RM|HK\\$|NZ\\$|S\\$|A\\$|C\\$|NT\\$|US\\$|Rs|Rp"
    private val TOKEN = Regex(
        "(?<![\\p{L}\\d.,])" +
            "($CURRENCY)?\\s*" +
            "([-+]?(?:\\d{1,3}(?:[ ,.]\\d{3})+|\\d+)(?:[.,]\\d{1,2})?)" +
            "\\s*($CURRENCY)?",
        RegexOption.IGNORE_CASE,
    )

    fun findAll(text: String): List<ParsedAmount> = TOKEN.findAll(text).mapNotNull { match ->
        val number = DecimalParser.parse(match.groupValues[2]) ?: return@mapNotNull null
        val currency = listOf(match.groupValues[1], match.groupValues[3])
            .firstOrNull { it.isNotBlank() }
            ?.let(::normalizeCurrency)
        ParsedAmount(
            raw = match.value.trim(),
            value = number,
            currency = currency,
            ambiguous = DecimalParser.isAmbiguous(match.groupValues[2]),
            start = match.range.first,
            end = match.range.last + 1,
        )
    }.toList()

    private fun normalizeCurrency(raw: String): String? = when (val upper = raw.uppercase()) {
        "RM" -> "MYR"
        "US\$" -> "USD"
        "S\$" -> "SGD"
        "A\$" -> "AUD"
        "C\$" -> "CAD"
        "HK\$" -> "HKD"
        "NZ\$" -> "NZD"
        "NT\$" -> "TWD"
        "RS" -> "INR"
        "RP" -> "IDR"
        else -> upper.takeIf(CurrencyCodes::isSupported)
    }
}
