# The local knowledge graph

Keepsake stores what it extracted from a document as nodes and directed relationships
on the device, inside the existing Room database. There is no graph database, no
server call and no generated explanation. Every edge points at a source, and every
node id is an id the app already used.

## Principles

- Reuse first. Entities are the `entities` rows, documents are the `documents` rows
  and events are the `events` rows. The graph is a view over them, not a second
  registry.
- Evidence is a column, not a convention. A machine edge carries its document id and a
  confidence, and a user edge is explicit.
- Direction is required. An edge has a source and a target and the type names the
  direction, so `document issued by organization` is not the reverse.
- Absence of evidence means absence of an edge. Two names in one document do not make
  an edge unless a rule reads them from one span.
- Everything is bounded. A screen asks for a slice with a depth, node cap and edge cap,
  and a traversal keeps a visited set so a cycle cannot loop.
- A user decision wins. A confirmed, rejected, edited or manual edge has provenance
  `USER` and is never deleted by a reprocessing run.

## Node model

`GraphNode` is the common shape: an id, a type, a label, creation and update times, a
source and an optional subtitle.

| Type | Id | Source |
|---|---|---|
| `DOCUMENT` | `document:<documentId>` | `documents` |
| `EVENT` | `event:<eventId>` | `events` |
| `ORGANIZATION`, `PERSON`, `LOCATION`, `PRODUCT`, `DATE`, `AMOUNT`, `ASSET`, `FINANCIAL_ACCOUNT`, `CUSTOM` | the entity id, unchanged | `entities` |

`GraphNodeIds` owns the prefixes, so a document id and an entity id can never collide.
Node ids are already the storage ids, which is why a selection can load a profile, a
document detail or a timeline event without a lookup table. A soft deleted entity is
not resolved, so a tombstone never becomes a node. Document and event nodes keep their
own ids, so deleting a document removes its edges and its node together.

## Relationship model

`GraphRelationship` holds the two endpoints, both endpoint types, the relationship
type, an optional document id, a confidence between 0 and 1, provenance
(`MACHINE` or `USER`), a verification status, timestamps and an optional note.

Direction is part of the type. `ISSUED_BY` reads from a document to an organization;
`EMPLOYED_BY` reads from a person to an organization; `PART_OF` reads from a document,
event or asset to its container. `RELATED_TO` is the only symmetric type, and it stores
an ordered pair like every other edge rather than inventing a second row.

The type list is a closed enum: `ISSUED_BY`, `ISSUED_TO`, `MENTIONS`, `EMPLOYED_BY`,
`LOCATED_AT`, `PART_OF`, `REFERENCES`, `DATED`, `AMOUNT_IS`, `ATTENDED_BY`,
`ORGANIZED_BY`, `RELATED_TO`, `OWNS`, `PAID_TO`, `PAID_BY`, `SUPERSEDES`. A new rule
adds a type in the same commit as the rule and its test.

Evidence is the document id plus the confidence. The exact source spans already live on
`extracted_fields` and `events`; the edge stores the document and the rule, and the
profile links back to the document, where the span is shown. An edge without a document
is a user edge or an entity to entity relation the user created.

No duplicate edges: a unique index on `(source_node_id, target_node_id, relation_type)`
makes a repeated publication an update of the same row instead of a second edge.

## Extraction

`RelationshipExtraction` is a pure function over the published field occurrences and
events of one document. It emits:

- `document issued by organization` from the issuer field with the issuer's entity,
- `document issued to person or organization` from the recipient,
- `document references organization, person or asset` for each entity mention that is
  not already the issuer or recipient,
- `document dated date` from the document date,
- `document amount is amount` from the total or amount field,
- `document part of event` and `event attended by person`, `event organized by
  organization`, `event located at location` from the event and its participants,
- `person employed by organization` only when the document names both and the rule
  reads them from one issuer or recipient relation, never from co-occurrence alone.

A field with no resolved entity yields no edge. A date or amount without an entity is
kept as a node only when the field itself is the subject, so the graph is not padded.

## Entity resolution

`EntityResolution` normalizes a name by trimming, collapsing whitespace, case folding
and stripping surrounding punctuation, then compares names with a conservative budget:

- exact normalized name and kind is the same entity,
- a known alias is the same entity,
- a token subset or a one token difference is a suggestion, shown to the user, never
  applied automatically,
- a different kind is never the same entity.

The publisher reuses an entity row when a match exists and creates one when it does not.
Suggestions are ordered by score then by id, so the list is deterministic. There is no
automatic merge in the pipeline.

A merge is a user action. `GraphEditor.merge` writes one `entity_merges` row with a
plan: the source id, the target id, and every affected relationship and document link
with its previous endpoints. It rewrites the relationships and links to the target,
records an `entity_aliases` row for the source name and soft deletes the source entity.
`undoMerge` reads the plan and restores the previous endpoints and the source entity.
Every step appends a `graph_audit` row (`MERGE`, `UNMERGE`, `CREATE`, `UPDATE`,
`VERIFY`, `DELETE`) with the actor and time. A merge never deletes a user edge; it
rewrites the endpoint and keeps the provenance.

## Reading the graph

`GraphRepository` exposes four reads:

- `node(id)` for one node, filtered by type prefix and tombstones,
- `relationships(nodeId, type, direction, limit, offset)` for one node's edges,
  ordered by update time and id,
- `slice(rootId, limits, filter)` for the screen: a breadth first traversal from one
  root, cycle safe, with a node and edge cap and a truncation flag,
- `profile(nodeId)` and `relatedDocuments(nodeId)` for one node, assembled from
  direct queries, never by loading the whole graph.

A slice step carries the node and its distance from the root. Ordering is by distance,
then type, then label, then id, so the same database produces the same picture. Depth
is capped by `GraphLimits` (default 2, maximum 4), nodes by 120 and edges by 300. A
reachable node beyond a cap is reported as truncated rather than silently dropped.

`relatedDocuments` follows only edges that carry evidence (or that the user created),
then explains each document with the ordered relationship types on the shortest path,
for example `ISSUED_BY > REFERENCES`. It searches within `RelatedDocumentLimits`
(depth 3, 200 nodes) and returns nothing rather than a guess when no path exists.
Zero length paths and the root document are excluded.

Filters narrow the slice by node type and relationship type. The filter is applied in
SQL for endpoints and while walking, so a filtered traversal does not fetch nodes the
screen will not draw.

## Editor and audit

`GraphEditor` is the write side: `createRelationship`, `confirmRelationship`,
`rejectRelationship`, `deleteRelationship`, `merge`, `undoMerge` and alias maintenance.
Reads and writes are separate interfaces, so a screen cannot write by accident and a
test can substitute `NoGraphEditor` for a read only surface.

`GraphRelationshipPublisher` runs inside the existing intelligence publication
transaction. It deletes the document's machine edges, inserts the newly extracted ones
and keeps every `USER` row. `setVerification` flips a machine edge to `USER` when the
user confirms or rejects it, which is what makes the decision survive a reprocess.

Deleting a document calls `GraphIntegrityRepository` to delete its edges and links
inside the same transaction. `GraphIntegrityRepository.report` counts edges whose
endpoint is missing, so a bad migration or a manual database edit is detectable. The
check is a test and a diagnostic, not a startup scan.

## Schema version 11

- `graph_relationships` replaces the old `relationships` table. It keeps the same
  entity class name for the mapping, adds endpoint types, provenance, verification,
  note and the unique triple index. Migration 10 to 11 copies every old row, maps its
  entity ids to entity endpoint types and drops the old table.
- `entity_aliases` stores one alias per entity with a unique normalized alias, so an
  alias resolves to exactly one entity.
- `entity_merges` stores the source, target, plan JSON, actor and time, with an undone
  timestamp so undo is a new state rather than a row rewrite.
- `graph_audit` is append only: id, action, relationship id, endpoint ids, actor,
  detail and time.
- Migration 10 to 11 runs in one transaction and creates the indexes after the copy.

## Visualization

The screen has two synchronized views. The canvas is a deterministic radial layout from
`GraphLayoutEngine`: the root sits in the centre, each distance is a ring, and nodes on
a ring are spread by angle and sorted, so no physics loop, random seed or animation
keeps the main thread busy. The canvas draws lines with arrow heads, nodes as circles,
labels for the root and its neighbours, and a legend. It is one `Canvas` with a fixed
size inside a horizontal scroll, so a slice is laid out once per state change.

The list is the accessible alternative: every edge is a row naming both ends, the
direction, the confidence, the evidence and the document. It is not a hidden fallback;
it is a toggle in the header, and it is the default reading surface for a screen reader
because a canvas has no per-edge semantics. Every tap on a node is also a selection in
the list.

Selecting a node opens its profile: identity, documents, related entities, related
documents with their explanation, events, merge provenance and the merge suggestions.
Selecting an edge opens its detail with confirm, reject, delete and open document
actions. Creating a relationship is a pinned sheet: choose a target node, a type and an
optional note. The view model reloads the slice and the profile after every write, so
the screen never shows a state the database does not have.

The view model keeps the last root, filter, depth and list mode, exposes one immutable
`GraphUiState`, and turns a missing root into a clear error instead of an empty graph.
A failed read keeps the previous picture if there is one and reports the message.

## Search and timeline integration

`SearchFilter` gained `entityId` and `relationshipType`. The query builder compiles both
to `EXISTS` subqueries against `graph_relationships` and `document_entities`, so a
search can ask for documents connected to one entity or by one relationship type
without loading any graph. The filters compose with every existing filter and stay in
SQL. The graph screen opens a document at its extracted text through the existing
document route.

The timeline shows events that the graph also knows. A graph event node opens the
timeline with `TimelineRoute(openEventId)`, and the event profile lists its documents
and participants from the same event links the timeline uses. No event is duplicated
in the graph.

## Performance

`GraphBenchmarkTest` seeds 500 documents, 300 entities, 1000 mentions, 300 events and
2000 attempted edges; the unique triple index stores 1800 because repeated
person to organization pairs collapse. It runs on the host JVM with the bundled SQLite
build, so the numbers measure the schema and the traversal code, not a phone's flash
storage.

```
GRAPH BENCHMARK documents=500 entities=300 edges=1800 lookupMs=446 directMs=57 traversalMs=257 relatedMs=925 layoutMs=2
```

- 500 node lookups took 446 ms, under 1 ms each.
- 100 direct edge reads took 57 ms, about 0.6 ms each.
- 20 bounded traversals at depth 3 and 120 nodes took 257 ms, about 13 ms each.
- 20 related document reads took 925 ms, about 46 ms each, because each root explores
  its bounded neighbourhood; this is the most expensive read and the first candidate
  for a cache.
- 20 layouts took 2 ms, so drawing cost is dominated by Compose, not by the layout.

These are host numbers and no on-device measurement exists.

## Tests

- `:domain`: model ids and direction, traversal order and cycle safety, caps and
  truncation, resolution and merge plans, extraction rules, profile assembly, related
  document explanations and the layout determinism.
- `:core:database`: DAO behaviour, migration 10 to 11 including the copied rows and the
  dropped table, repository reads, editor writes, merge and undo, publisher
  preservation of user rows, delete cleanup, search filters and the benchmark.
- `:features:graph`: the view model for load, expand, filters, selection, writes, merge,
  undo and errors, and Robolectric Compose tests for the canvas, the list, filters,
  profiles, empty and error states.
- `:app`: navigation to the graph for a document and back.

## Limitations

1. No emulator or device was available. The canvas was exercised in Robolectric only,
   not tapped through on a phone, and touch target size and real frame time are
   unverified.
2. Extraction covers the rules above. There is no general relation extraction, no
   model and no learning, so a relationship the rules do not name is not found.
3. `RELATED_TO` is symmetric in meaning but stored as an ordered pair; both directions
   are read by the traversal, and the list names the stored direction.
4. Related documents are recomputed per request. There is no cache and the bounded
   search is the slowest read in the benchmark.
5. The layout is deterministic and readable for the default caps. A very dense
   neighbourhood still becomes crowded, so the list is the complete view.
6. Merges are reversible through the stored plan, but the plan is JSON in one column;
   a manual edit to the database can invalidate it, which the integrity report detects
   but does not repair.
7. Search filters by entity and relationship type; it does not rank by graph distance.
8. Graph data is local only. Nothing in this milestone syncs relationships, merges or
   audits to the server or shares them between devices.
