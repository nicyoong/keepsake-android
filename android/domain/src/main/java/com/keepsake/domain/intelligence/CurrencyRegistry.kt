package com.keepsake.domain.intelligence

/**
 * Supported currency representations. A currency is only reported when a code or symbol
 * is written in the document. Nothing is inferred from the user's country.
 */
object CurrencyRegistry {
    private val symbols = listOf(
        "HK$" to "HKD", "NZ$" to "NZD", "S$" to "SGD", "A$" to "AUD", "C$" to "CAD",
        "NT$" to "TWD", "RM" to "MYR", "Rp" to "IDR", "Rs" to "INR", "US$" to "USD",
        "\$" to "USD", "€" to "EUR", "£" to "GBP", "¥" to "JPY", "₹" to "INR",
        "฿" to "THB", "₱" to "PHP", "₩" to "KRW", "₫" to "VND",
    )
    private val aliases = mapOf("RMB" to "CNY", "CN¥" to "CNY", "US$" to "USD", "RM" to "MYR")

    /** Finds a currency code or symbol in [text], preferring the longest match. */
    fun detect(text: String): String? {
        val upper = text.uppercase()
        CurrencyCodes.all.firstOrNull { code ->
            Regex("(?<![A-Z])" + Regex.escape(code) + "(?![A-Z])").containsMatchIn(upper)
        }?.let { return it }
        aliases.entries.filter { (alias, _) -> upper.contains(alias) }
            .maxByOrNull { it.key.length }
            ?.let { return it.value }
        return symbols.firstOrNull { (symbol, _) -> upper.contains(symbol.uppercase()) }?.second
    }

    /**
     * Picks the most frequently written currency, or null when two different currencies
     * are equally frequent. A tie is not a safe default for financial values.
     */
    fun dominant(texts: List<String>): String? {
        val counts = texts.mapNotNull(::detect).groupingBy { it }.eachCount()
        val top = counts.maxByOrNull { it.value } ?: return null
        return if (counts.values.count { it == top.value } > 1) null else top.key
    }
}
