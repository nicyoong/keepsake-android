# Scheduling

Scheduling turns a confirmed date into concrete reminder and notification times. All
calculations use the account timezone and never depend on the device default when a rule
sets a zone.

## Schedule types

- One time at an exact epoch instant.
- Relative to a due date with a day offset and local hour.
- Calendar date at a local hour.
- Monthly day at a local hour.

## Rules

- Dates are civil dates. A reminder at 09:00 in the account zone is converted to an
  epoch instant once.
- Past times are skipped by default. A rule with no future occurrences produces no
  schedules.
- Daylight saving changes use the zone rules for that date.
- A date change cancels old active reminders for the same rule and document, then creates
  the new schedule.
- Operations are idempotent: an existing active reminder with the same schedule key is not
  created again.

Timezone validation rejects unknown zone ids when a rule is saved.
