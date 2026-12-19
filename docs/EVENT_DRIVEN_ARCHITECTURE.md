# Event Driven Architecture

Automation starts from durable domain events. A producer records an event. A worker reads
pending events later, so a closed app or a restart does not lose work.

## Event shape

Each event has an id, account id, event type, aggregate type and id, occurrence time,
schema version, correlation id, and a small payload map. The payload limit is 12 fields
with at most 500 characters per value. Keys that suggest document text are rejected.

## Delivery

1. Producers enqueue an event. Duplicate ids are ignored.
2. Workers load pending events that are due.
3. A rejected event is audited and retried with bounded backoff, then marked dead.
4. A matched rule runs as a workflow execution.
5. The event is marked processed after all matched workflows finish. A workflow retry
   schedules the event retry at the same time.

The backend keeps events in `automation_events`. Android keeps them in Room as event
records with retry and processed timestamps. Retries never create duplicate reminders or
notifications because planning uses stable ids and dedupe keys.
