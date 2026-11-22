package com.keepsake.domain.intelligence

/**
 * Confidence category, not a calibrated probability. HIGH requires a strict pattern,
 * exact evidence and no validation conflict. MEDIUM allows one weakening factor. LOW
 * covers heuristic or ambiguous values. UNVERIFIED means no evidence could be mapped.
 */
enum class Confidence {
    HIGH,
    MEDIUM,
    LOW,
    UNVERIFIED,
    ;

    /** Lowers confidence by one defensible step, never below [LOW]. */
    fun degraded(): Confidence = when (this) {
        HIGH -> MEDIUM
        MEDIUM, LOW -> LOW
        UNVERIFIED -> UNVERIFIED
    }
}
