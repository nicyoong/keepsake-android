# Android Background Execution

Android uses WorkManager through a Hilt worker. One unique periodic work item processes
pending automation events and delivers due notifications about every 15 minutes. The
application also requests the scheduler at startup, and the automation screen has a run
now action.

## Work item

`AutomationWorker` calls the domain engine to process a bounded batch of pending events.
It then reads the active account notifications, dispatches scheduled items that are due,
posts them when permission allows, and marks successful posts delivered. A failed run
returns retry so WorkManager applies backoff.

## Reliability

- Event ids, execution ids, reminder schedule keys, and notification dedupe keys make a
  repeated run safe.
- If notifications are disabled, records stay scheduled and nothing is reported as
  delivered.
- WorkManager is not an exact alarm. Delivery can happen later than the scheduled instant.

## Data

The Room database version 18 stores automation records in `automation_records` with
account scoped keys, dedupe unique index, status, due time, retry time, attempts, sort
key, and JSON payload. The migration adds the table and indexes without destructive steps.

The screen lets users add built in rules, pause or delete rules, approve or dismiss
suggestions, finish reminders, and manage delivered notifications. Assistant suggestions
come from verified evidence through the domain bridge and always wait for approval.
