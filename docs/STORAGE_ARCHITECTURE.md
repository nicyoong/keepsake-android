# Document storage architecture

Prompt 15 adds binary document storage next to the existing metadata. Metadata stays in
PostgreSQL. Bytes stay in an object store. A document row can therefore exist with no
binary, and a device learns that a binary is available before it downloads it. The
Android app stays offline first: a failed upload never removes the local file.

## 1. Separation of concerns

| Concern | Owner |
|---|---|
| identity, title, tags, versions | `documents` and `document_version` |
| bytes | `StorageProvider` |
| upload progress | `upload_session` and `upload_part` |
| account space | `storage_quota` and `storage_reservation` |
| temporary read access | `download_session` |
| change notification | `change_log` through the sync engine |
