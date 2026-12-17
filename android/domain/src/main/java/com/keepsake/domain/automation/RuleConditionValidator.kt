package com.keepsake.domain.automation

/** Bounded validation for typed condition trees. */
object RuleConditionValidator {
    const val MAX_DEPTH = 5
    const val MAX_NODES = 20

    fun validate(condition: RuleCondition, depth: Int, errors: MutableList<String>) {
        if (depth > MAX_DEPTH) {
            errors.add("Rule condition nesting is too deep")
            return
        }
        when (condition) {
            is RuleCondition.CategoryIs -> if (condition.category.isBlank()) errors.add("Category is required")
            is RuleCondition.FieldTypeIs -> if (condition.fieldName.isBlank()) errors.add("Field name is required")
            is RuleCondition.DateWithinDays -> {
                if (condition.fieldName.isBlank()) errors.add("Date field name is required")
                if (condition.minDays < 0 || condition.maxDays < condition.minDays || condition.maxDays > 3650) {
                    errors.add("Date window is invalid")
                }
            }
            is RuleCondition.EntityMatches -> if (condition.entityId.isBlank()) errors.add("Entity id is required")
            is RuleCondition.DocumentStatusIs -> if (condition.status.isBlank()) errors.add("Document status is required")
            is RuleCondition.PropertyEquals -> if (condition.key.isBlank() || condition.value.isBlank()) {
                errors.add("Property condition needs a key and value")
            }
            is RuleCondition.AllOf -> group(condition.conditions, depth, errors, "All")
            is RuleCondition.AnyOf -> group(condition.conditions, depth, errors, "Any")
            is RuleCondition.Not -> validate(condition.condition, depth + 1, errors)
        }
    }

    private fun group(conditions: List<RuleCondition>, depth: Int, errors: MutableList<String>, label: String) {
        if (conditions.isEmpty() || conditions.size > MAX_NODES) errors.add("$label conditions must be bounded")
        conditions.forEach { validate(it, depth + 1, errors) }
    }
}
