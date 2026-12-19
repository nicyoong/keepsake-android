# Rule Engine

Rules are validated data. The engine evaluates them without network access and without
document text.

## Rule parts

- Trigger: document import, confirmed field, timeline event, scheduled date, document
  update, or confirmed relationship.
- Conditions: category, field type, date window, entity match, document status, property
  equality, all, any, or not.
- Actions: create reminder, schedule notification, create inbox item, create follow up
  task, mark for review, send in app notification, or update workflow state.
- Execution settings: timezone, maximum attempts, reminder limit, and uncertain fact
  allowance.

## Validation

The validator caps condition depth, list sizes, lead days, retry attempts, and text
length. A rule with no trigger action pair or with an invalid schedule is rejected before
storage.

## Matching

The matcher checks ownership, enabled state, trigger, and conditions against an immutable
`DocumentFacts` snapshot. Facts hold small codes, dates, and record ids. Results are
deterministic for the same event, facts, rule set, and day.

Templates build common rules for insurance, warranty, contract renewal, contract
cancellation, invoice due dates, and missing expiration fields. The rule builder edits a
draft locally and saves only after validation passes.
