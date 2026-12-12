# Keepsake on-device database

Room over SQLite, file `keepsake.db`, owned by `:core:database`. Domain code never
sees SQLite types: repositories in this module map entities to `:core:model` types
and the `:domain` interfaces expose flows and suspend functions.

## Schema version
