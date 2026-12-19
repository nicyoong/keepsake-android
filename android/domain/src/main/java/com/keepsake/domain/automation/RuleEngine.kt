package com.keepsake.domain.automation

import java.time.LocalDate

data class RuleMatch(
    val rule: AutomationRule,
    val event: DomainEvent,
    val facts: DocumentFacts,
    val passedConditions: List<String>,
)

/** Matches enabled rules for the event owner only. */
class RuleEngine(private val evaluator: RuleEvaluator = RuleEvaluator()) {

    fun matches(event: DomainEvent, facts: DocumentFacts, rules: List<AutomationRule>, today: LocalDate): List<RuleMatch> {
        if (event.accountId != facts.accountId) return emptyList()
        if (event.aggregateType == "document" && event.aggregateId != facts.documentId) return emptyList()
        return rules.asSequence()
            .filter { it.accountId == event.accountId && it.enabled }
            .filter { evaluator.triggerMatches(it.trigger, event.type) }
            .filter { rule -> rule.conditions.all { evaluator.evaluate(it, rule, facts, today) } }
            .map { rule ->
                RuleMatch(rule, event, facts, rule.conditions.map { RuleSummary.conditionText(it) })
            }
            .toList()
    }
}
