# Timeline and event intelligence

This document describes the timeline subsystem added by Prompt 11: what an event is,
how events from several documents become one timeline row, how dates and times are
kept honest, how reminders are planned and delivered, and what the app does when the
platform or the user changes its mind.

## Scope

The subsystem is local only. It reads the events the document intelligence pipeline
already extracts, lets the user add, edit, complete and dismiss events, and schedules a
local notification for the deadlines that warrant one. It does not sync with an
external calendar, does not read the device calendar, and does not create recurring
events. A recurring event is stored as the single occurrence the document states.

## Modules

- `:domain` owns the timeline model and the rules: `EventCategory`, `EventTiming`,
  `TimelineEvent`, `TimelineWindow`, `EventAggregator`, `DeadlineEvaluator`,
  `Reminder`, `ReminderPolicy`, `ReminderPlanner`, `SyncEventReminders` and
  `ReconcileReminders`. It has no Android dependency and takes a `TimelineClock` so
  every date decision is testable.
- `:core:database` owns persistence: the extended `events` table, `event_documents`,
  `reminders`, `reminder_policies`, their DAOs, Room repositories and migration 9 to 10.
- `:core:reminders` owns Android delivery: notification channels, visibility,
  immutable `PendingIntent`s, the WorkManager scheduler, the worker and the boot and
  time change receiver.
- `:features:timeline` owns the screen and its state: `TimelineViewModel`,
  `TimelineUiState`, the month calendar, the event list, the detail, editor, filter and
  settings sheets, and `TimelineEntry` which wires the ViewModel into navigation.
- `:app` adds the two modules, routes reminder intents, and runs reminder
  reconciliation once on startup next to processing recovery.

## Event model

`EventCategory` gives the product meaning: payment due, invoice issued, contract
effective, contract expiration, policy renewal, warranty expiration, appointment,
subscription renewal, tax deadline, travel date, purchase date, document issued and
custom. A category marked `deadline` may receive reminders by default.

`EventTiming` has four shapes, and they never collapse into one another:

- `DateOnly` is a local civil date with no time of day. It is stored in `event_date`
  and is never converted to a UTC instant.
- `Timed` is a local date and time in a named zone, stored as `event_date` plus
  `start_at` plus `event_timezone`.
- `Duration` adds `ends_on` for a multi day span and `end_at` for an end time.
- `Uncertain` keeps a resolved date but records that the document was imprecise, and it
  is shown with a qualifier rather than a precise day.

`TimelineEvent` is the read model: id, title, category, timing, location, confidence,
verification state, completion and dismissal timestamps, whether the user created it,
per-event reminder lead days, and the sources that support it. A source carries the
document id, its title, its type and the evidence span.

## Aggregation

Aggregation happens at query time, not at write time. `TimelineEventDao` returns the
rows for a bounded window, and `EventAggregator` merges rows whose category, local day,
local time and normalized title agree. The merge keeps the widest date span, the
highest confidence, the earliest reminder lead the user set, and every source.

This choice keeps the canonical rows honest: re-running document intelligence cannot
duplicate an event, an edit to one document does not rewrite another, and a conflict
where two documents disagree about the date stays visible as two rows instead of being
silently resolved. The trade-off is that an aggregate id is derived and is not stable,
so reminders are attached to the canonical event row that produced them, never to an
aggregate.

## Temporal queries

`TimelineWindow` describes the visible range: a month, a rolling window or a search.
The repository applies the range in SQL on `event_date`, orders by date and then by
time with date-only events first, and returns a bounded list. The ViewModel requests a
window around the selected month and the calendar asks a grouped query for the event
counts of the visible days. The clock is injected, so tests control today and the zone.

Date-only events sort by their civil date and are labelled as an all day item. Timed
events sort by their local time. A date in a different zone is displayed in the device
zone and the original zone stays available in the detail sheet.

## Screen

The timeline screen has a month header with previous and next actions, a compact month
calendar whose days carry an event count, window chips for the next 30 days, the
current month and all events, a filter action and an add action. The list groups events
by date and each card shows the category, title, time or all day label, source count and
a deadline or completed state. Tapping a card opens the detail sheet.

The detail sheet shows the timing, category, confidence, verification state, the
documents that support the event and the reminder state. It offers edit, complete,
reopen, dismiss and open document. The editor sheet creates or edits an event with a
title, category, date, optional time, optional end date, location, notes and reminder
leads. The filter sheet filters by category, completeness and reminders. The settings
sheet toggles notification details and shows the reminder defaults per category.

The screen state is immutable `TimelineUiState` produced by the ViewModel. Composables
render it and send actions back; no date arithmetic, filtering or sorting lives in a
composable.

## Reminders

`ReminderPolicy` holds the defaults: appointments lead by one day and on the day, other
deadlines lead by 30, 14, 7 and 1 days, and the notification hour is 09:00 local. A
machine extracted event with low confidence gets no reminder unless the user sets a lead
explicitly. Completed, dismissed and non-deadline categories are excluded.

`ReminderPlanner` turns an event and its policy into triggers. A date-only event fires at
09:00 local on each lead day; a timed event fires at its own time of day. A trigger in
the past is never planned, so opening the app after a date passed does not produce a
late notification. Lead days are de-duplicated and sorted.

`SyncEventReminders` is the write path after any change to an event, a policy or the
notification permission. It cancels all work for the event, replaces the rows in one
transaction and enqueues the future triggers as unique work named
`keepsake.reminder.<reminderId>` with the tag `keepsake.reminder.event.<eventId>`. A
row becomes `SCHEDULED` only after the enqueue is accepted. If notifications are
disabled the rows stay `SCHEDULED` because the reminder is wanted, not accepted, and a
later permission grant reconciles them.

## Delivery

`ReminderWorker` loads the reminder, marks it delivered only when the notification was
posted, and records a failure otherwise. Delivery uses a dedicated channel, a silent
default importance, and an immutable `PendingIntent` that opens the app with the event
id or the document id. Notification details are off by default: the collapsed text says
that a reminder is due, and the event title appears only if the user turned details on.

`ReconcileReminders` is the repair path. It compares the database with the work the
scheduler knows about, reschedules missing work, fails a trigger that is more than six
hours late, and records an enqueue that the platform rejected. The app runs it on
startup, and `ReminderMaintenanceReceiver` runs it after boot, after a time or time zone
change and after a package replacement. Reconciliation is idempotent, so running it
twice schedules nothing twice.

Time zone and daylight saving changes are handled by recomputing the trigger from the
stored local date and the current zone on every reconciliation rather than by trusting
the instant that was enqueued earlier.

## Failure and recovery

- The app works without notification permission. The screen still shows and edits
  events, and reminders stay wanted but unscheduled until permission is granted.
- A rejected enqueue is recorded on the row and surfaced in the detail sheet; the app
  never claims a reminder was scheduled when the OS refused it.
- A reminder delivered while the app was not running is marked delivered when the
  worker runs; the notification is not duplicated because the work name is unique.
- A dismissed event cancels its pending work; a completed event does the same and keeps
  the completion timestamp.
- A deleted document cascades to its event links, so the timeline loses a source and
  keeps the event if another document supports it.

## Graph links (Prompt 12)

Events are graph nodes with the id `event:<eventId>` and edges to their documents and
participants. The graph screen opens an event with `TimelineRoute(openEventId)`, which
lands on the same event detail the timeline uses, so there is no second event view.
The graph event profile reads the event and its document links directly; it does not
re-aggregate the timeline, and an aggregated event still belongs to its canonical row.
A deleted document removes its graph edges in the same transaction as its event links,
so the event survives with its remaining sources in both views.

## Privacy

Events, reminders and notification preferences are stored locally. Logs record ids and
counts, never document contents or event titles. Notifications hide details by default.
The `PendingIntent` is immutable and explicit, so no other app can redirect it.

## Tests

- `:domain:testDebugUnitTest` covers categories, timing, aggregation, windows, deadline
  evaluation, reminder planning, synchronization and reconciliation with a fixed clock.
- `:core:database:testDebugUnitTest` covers the DAOs, the Room repositories, event link
  publication and the 9 to 10 migration including its indexes and cascade behaviour.
- `:core:reminders:testDebugUnitTest` covers delivery, visibility, the scheduler against
  the WorkManager test harness, the worker and the maintenance receiver.
- `:features:timeline:testDebugUnitTest` covers formatting, the ViewModel and the Compose
  screen on Robolectric.
- `:app:testDebugUnitTest` covers the navigation changes and the reminder intent extras.

No emulator or device was available. Real notification delivery, reboot, time zone
change and permission revocation are covered by unit tests over the WorkManager test
harness and by the receiver and worker logic, not by an on-device run.

## Limitations

1. An aggregate event has no stable id. Reminders always belong to a canonical row.
2. There is no recurrence rule, so a monthly reminder needs a new event each month.
3. There is no external calendar integration in either direction.
4. Notification actions are limited to opening the event; there is no inline complete.
5. Reminder timing is local and hourly precision is not offered: leads are whole days.
6. Reconciliation runs at startup and on the platform broadcasts, not continuously.
