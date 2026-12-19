# Workflow Execution

A workflow execution records one matched rule for one event. Its id is derived from the
event id and rule id, so duplicate processing cannot create a second execution.

## State machine

States are pending, scheduled, running, completed, failed, retrying, cancelled, and
requires review. Allowed transitions are explicit. Terminal states are completed, failed,
and cancelled.

## Retry behavior

A failed action moves the execution to retrying with a capped exponential delay. The
attempt count is persisted before the next run. When the attempt limit is reached, the
execution moves to failed and the event stops retrying. Another pass resumes a retrying
execution.

## Results and audit

The execution stores ids of created reminders and notifications in its result
references. Audit entries record planning messages, completion, cancellation, and
failure. Retries and repeats do not add duplicate output records because reminders use
schedule based ids and notifications use dedupe keys.

The user can cancel a non terminal execution. Cancellation keeps the record and appends
an audit entry.
