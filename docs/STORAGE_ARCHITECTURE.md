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

The domain module `com.keepsake.server.domain.storage` has no vendor types and no Spring
annotations. The provider contract is:

- create an object
- initiate, upload one part of, complete and cancel a multipart upload
- open an object, optionally with an offset and length
- read object metadata
- delete an object
- check whether an object exists

`FileSystemStorageProvider` is the implemented durable provider. It writes objects under
one root, stages multipart parts under `.uploads`, and rejects any key that resolves
outside the root. It is used for local development and the integration tests. The S3
compatible provider described by the milestone is not implemented in this branch; see
the limitations.

## 2. Object keys

`ObjectKeyFactory` builds every key on the server:

    documents/{ownerId}/{documentId}/v{versionNumber}-{random32}

A client cannot send a key, a bucket or a prefix. The owner prefix supports account
scoped lifecycle rules, the document prefix groups versions, and the random suffix makes
a key unguessable. Keys are validated again at the provider boundary. Filenames are
sanitized for display only and never become a path.

## 3. Upload protocol
