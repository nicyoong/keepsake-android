# Automation Architecture

The automation platform turns confirmed document facts into durable reminders,
notifications, and review tasks. It runs the same pure domain logic on Android and on the
backend, behind account scoped storage ports.

## Layers

- Domain layer: typed events, rule models, validators, matcher, planner, workflow runner,
  reminder and notification models, templates, and assistant suggestion bridge.
- Storage ports: `AutomationStore` on Android and `AutomationRepository` on the backend.
  Every read and write carries the account id.
- Storage adapters: Room records on Android, JDBC tables on the backend.
- Delivery: WorkManager on Android and a scheduled Spring job on the backend. HTTP
  endpoints expose rules, suggestions, reminders, notifications, executions, and audit.

## Safety properties

- Rules never run on unconfirmed dates unless the rule explicitly allows uncertain facts.
- Rule actions are a closed set. No action performs network calls or runs arbitrary code.
- Event payloads carry references and small code values only. Document text never enters
  an event payload, audit entry, or notification preview.
- Every write is idempotent by stable keys for events, executions, reminders, and
  notifications.
- The assistant only proposes suggestions. A user must approve a suggestion before a rule
  is created.
