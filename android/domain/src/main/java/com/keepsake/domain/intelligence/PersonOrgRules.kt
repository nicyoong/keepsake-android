package com.keepsake.domain.intelligence

/** Labels and legal suffixes used by the deterministic person and organization pass. */
internal object PersonOrgRules {
    val personLabels = listOf(
        "contact person", "account holder", "policy holder", "policyholder", "insured",
        "patient", "employee", "tenant", "landlord", "attention", "attn",
    )
    val orgLabels = listOf(
        "issuer", "issued by", "merchant", "provider", "insurer", "financial institution",
        "bank name", "institution", "seller", "vendor", "company", "prepared by",
    )
    val orgSuffix = Regex(
        "(?i)\\b[A-Z][\\w&.,' -]{1,70}" +
            "(?:Sdn\\.? Bhd\\.?|Bhd\\.?|Berhad|Ltd\\.?|Limited|Inc\\.?|LLC|LLP|" +
            "Corp\\.?|Corporation|GmbH|PLC|Pte\\.? Ltd\\.?|Bank|Insurance)\\b",
    )
}
