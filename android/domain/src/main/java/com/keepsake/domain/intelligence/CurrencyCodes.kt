package com.keepsake.domain.intelligence

/** Currency codes this build can represent on a financial value. */
object CurrencyCodes {
    val all: Set<String> = setOf(
        "MYR", "USD", "EUR", "GBP", "SGD", "JPY", "CNY", "AUD", "CAD", "INR",
        "IDR", "THB", "PHP", "HKD", "NZD", "CHF", "SAR", "AED", "KRW", "TWD", "VND",
    )

    fun isSupported(code: String): Boolean = code in all
}
