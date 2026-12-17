-- Change feed backfill: existing server rows become the first change feed page.

INSERT INTO change_log (
    owner_id, resource_type, resource_id, resource_version, change_type, changed_at, deleted, payload
)
SELECT owner_id, 'DOCUMENT', id, version, 'CREATED', created_at, deleted_at IS NOT NULL,
    jsonb_build_object(
        'clientId', client_id, 'title', title, 'originalFilename', original_filename,
        'mimeType', mime_type, 'fileSize', file_size, 'documentType', document_type,
        'creationDate', creation_date, 'lastModifiedAt', last_modified_at,
        'processingStatus', processing_status, 'tags', tags
    )::text
FROM documents
ORDER BY created_at, id;

INSERT INTO change_log (
    owner_id, resource_type, resource_id, resource_version, change_type, changed_at, deleted, payload
)
SELECT owner_id, 'ENTITY', id, version, 'CREATED', created_at, deleted_at IS NOT NULL,
    jsonb_build_object(
        'kind', kind, 'canonicalName', canonical_name, 'normalizedName', normalized_name,
        'aliases', aliases, 'confidence', confidence
    )::text
FROM entities
ORDER BY created_at, id;

INSERT INTO change_log (
    owner_id, resource_type, resource_id, resource_version, change_type, changed_at, deleted, payload
)
SELECT owner_id, 'EVENT', id, version, 'CREATED', created_at, deleted_at IS NOT NULL,
    jsonb_build_object(
        'title', title, 'description', description, 'category', category,
        'eventDate', event_date, 'startAt', start_at, 'endAt', end_at,
        'timezone', timezone, 'allDay', all_day, 'documentId', document_id
    )::text
FROM events
ORDER BY created_at, id;

INSERT INTO change_log (
    owner_id, resource_type, resource_id, resource_version, change_type, changed_at, deleted, payload
)
SELECT owner_id, 'RELATIONSHIP', id, version, 'CREATED', created_at, FALSE,
    jsonb_build_object(
        'sourceType', source_type, 'sourceId', source_id,
        'targetType', target_type, 'targetId', target_id,
        'relationshipType', relationship_type, 'confidence', confidence,
        'documentId', document_id
    )::text
FROM relationships
ORDER BY created_at, id;
