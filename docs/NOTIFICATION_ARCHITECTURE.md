# Notification Architecture

Automation notifications are durable records with a delivery state. A notification is
planned with a dedupe key, created in scheduled state, dispatched when due, and marked
delivered after the platform accepts it.

## States

Scheduled, dispatched, delivered, failed, suppressed, read, and dismissed. Only scheduled
notifications can be dispatched. Only dispatched notifications can be delivered. Read
requires delivered, and dismiss requires delivered or read. Suppress applies to scheduled
notifications that a newer date made obsolete.

## Privacy

Notification preview text hides title and details unless the user enables details in
reminder preferences. Notification bodies never include document text. Deep links carry
only record ids.

## Delivery

Android posts on the `keepsake.automation` channel and checks notification permission
before posting. The worker leaves unposted notifications scheduled. The backend scheduler
dispatches due records and does not claim delivery without a delivery receipt.

## Dedupe

The backend enforces a unique account and dedupe key constraint. Android Room enforces a
unique account, kind, and dedupe key index. A repeated save never creates a duplicate.
