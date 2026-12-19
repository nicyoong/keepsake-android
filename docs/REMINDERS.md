# Reminders

A reminder is a first class record linked to a document, entity, timeline event, or automation
rule. It has a title, optional description, due time, civil due date, schedule key,
priority, status, origin rule, and origin execution.

## Lifecycle

Active states are upcoming, due, and overdue. Terminal states are completed, dismissed,
and cancelled. A completed reminder stores a completion time. Every state change adds a
history entry with the action, time, and optional detail.

Users can complete, dismiss, snooze, or reopen a reminder. Snooze moves the due time
forward and returns the reminder to upcoming. Cancellation is reserved for schedules that
were replaced by a new date.

## Ownership

Every reminder belongs to one account. Queries filter by account id. Android persists
reminders in Room and exposes a flow per account. The backend persists reminders in
`automation_reminders` and exposes account scoped endpoints.

## Display

Reminder notifications hide event and document details by default. Reminder records keep
only references to source records, so deleting a document does not duplicate its content
in automation storage.
