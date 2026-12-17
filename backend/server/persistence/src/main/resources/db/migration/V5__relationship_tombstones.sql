-- Relationship tombstones: a relationship delete is a tombstone, not a hard delete.

ALTER TABLE relationships ADD COLUMN deleted_at TIMESTAMPTZ;

DROP INDEX uq_relationships_edge;
CREATE UNIQUE INDEX uq_relationships_edge
    ON relationships (owner_id, source_type, source_id, target_type, target_id, relationship_type)
    WHERE deleted_at IS NULL;

CREATE INDEX idx_relationships_owner_deleted ON relationships (owner_id, deleted_at);
