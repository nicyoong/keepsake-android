# Prompt 16 engineering report

Branch: `feature/document-intelligence`

This report describes cross document reconciliation: what was built, what was verified on
this host, and what was not built. It does not claim behavior that was not observed.

## 1. Summary

- Domain: `ReconcileDocuments` compares two analyzed documents and reports shared
  identifiers, conflicting amounts in the same currency and conflicting dates. Each
  finding keeps both sides with document id, field id, value, currency and evidence.
  Rejected fields are ignored and no field is edited.
- Use cases: `ReconcileDocumentPair` loads both stored analyses and records findings.
  `ReconcileRecentDocuments` compares a newly analyzed document with up to five recent
  documents and skips a failing pair.
- Persistence: Room version 15 adds `reconciliation_findings` through migration 14 to 15.
  `RoomReconciliationRepository` upserts findings and reads those for one document.
- Trigger: `DocumentProcessingWorker` reconciles after a successful analysis.
- UI: the document detail screen shows related findings with both values, the field
  label and the other document title, plus an honest empty state.

## 2. Decisions

- **Findings are observations, not edits.** A finding never replaces a field and never
  marks one side as correct. Both values stay visible.
- **Evidence stays with the field.** A finding stores both field ids, so evidence is read
  from the extracted field row. No evidence is copied into the finding row.
- **Conservative comparison.** Shared identifiers compare without case, spaces or
  punctuation. Amounts compare as decimals only when the currency agrees. Equal values
  produce no finding.
- **Reconciliation never fails processing.** A failing pair is caught in
  `ReconcileRecentDocuments`, and a missing analysis records nothing.
- **Cascade lifecycle.** Both document foreign keys cascade, so removing a document
  removes its findings. Indexes on both document columns serve the per document query.
- **Stable id and order.** A finding id is built from both document ids, field name and
  kind, and recording is an upsert. A pair is ordered by document id, so comparing the
  same pair in either order produces the same finding and id.

## 3. Schema

Room version 15 adds `reconciliation_findings`: id, kind, field name, message, both
document ids, both field ids, both values, optional currencies and createdAt. The table
has indexes on `leftDocumentId` and `rightDocumentId` and foreign keys to `documents`.
`docs/DATABASE.md` records the table. No earlier table is changed.

## 4. Verification results

Observed on this host with JDK 17:

- `:domain:testDebugUnitTest`: PASS, 403 tests, 0 failures.
- `:core:database:testDebugUnitTest`: PASS, 243 tests, 0 failures.
- `:core:processing:testDebugUnitTest`: PASS, 16 tests, 0 failures.
- `:features:library:testDebugUnitTest`: PASS, 51 tests, 0 failures.
- `:app:testDebugUnitTest`: PASS, 32 tests, 0 failures.
- `:app:assembleDebug`: PASS with the AAR metadata task excludes recorded in
  `PROJECT_STATUS.md`.

Not run:

- No emulator or physical device. The related findings section was not viewed on a
  phone, and the worker trigger was not exercised on a device.
- No benchmark. No performance number is claimed.

## 5. Known limitations

1. There is no UI to accept, reject or resolve a finding.
2. A re-analysis does not delete stale findings whose conflict no longer exists.
3. There is no library wide findings list, filter or search.
4. Evidence is read through the field id, not stored on the finding row.
5. Only five recent documents are compared, and only the first matching field per name.
6. Findings are local only and are not synced or exported.
