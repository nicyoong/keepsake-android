# Keepsake search

On-device full text search over stored documents, built on SQLite FTS5. Queries
never leave the device: there is no semantic model, no embedding, no network call
and no ranking service. The index is derived data, so it can be deleted and
rebuilt from `text_chunks` and `documents` at any time.

## Why bundled SQLite

Android platform SQLite is compiled with FTS5 disabled on the API levels this app
supports. A `CREATE VIRTUAL TABLE ... USING fts5` statement fails with "no such
module" on the platform provider, which was confirmed by probing the provider
directly. Room 2.7 can use a different SQLite build through
`androidx.sqlite.SQLiteDriver`, so the app opens its database with
`BundledSQLiteDriver` from `androidx.sqlite:sqlite-bundled:2.5.1`. That build is
SQLite 3.46.0 with FTS5, `bm25`, `snippet` and prefix indexes compiled in.

Consequences that shaped the implementation:

- The database is opened from a driver, so `RoomDatabase.withTransaction` cannot be
  used (it needs a `SupportSQLiteOpenHelper`). `AppDatabase.writeTransaction` calls a
  `TransactionDao` whose `@Transaction` methods run a non-generic block in the
  driver's transaction.
- Room cannot describe a virtual table, so the FTS tables are plain DDL in
  `SearchIndexSchema`. The same idempotent statements run from migration 7 to 8,
  from the creation callback and from the open callback, and the callback overrides
  both the `SupportSQLiteDatabase` and the `SQLiteConnection` overloads.
- Host tests use `androidx.sqlite:sqlite-bundled-jvm` so the same 3.46.0 build runs
  in JVM unit tests without an emulator.
- Room stays at 2.7.1. Room 2.8.5 crashes its KSP processor under Kotlin 2.0.20 and
  KSP 1.0.25, so the newer version is not usable in this project yet.

## Index shape

`search_index` is an FTS5 table with four indexed columns, `body`, `title`,
`filename` and `metadata`, and unindexed payload columns `record_id`,
`document_id`, `chunk_id`, `page`, `category` and `created_at`.

- One `TEXT` row per `text_chunks` row holds the chunk text in `body`.
- One `TITLE`, one `FILENAME` and one `METADATA` row per document hold the title,
  the original file name and the searchable metadata line in the column that
  matches the record category. Metadata text is built by `MetadataText` from the
  title, file name, type, dates, tags, recognized entities and reviewed fields.
  The line is searchable text, and a hit on it is reported as a metadata match.
- `search_index_keys` maps a stable string record id (`documentId:text:chunkId`,
  `documentId:title`, `documentId:filename`, `documentId:meta`) to the integer
  FTS rowid. Deleting or reindexing one document is a lookup plus a range delete,
  not a scan of the index.
- The table is a regular, not external content, FTS5 table: it stores its own text
  because `snippet` needs the column values. The canonical copy stays in
  `text_chunks`.

## Tokenizer

`tokenize = 'unicode61 remove_diacritics 2'` with `prefix = '2 3'`.

- `unicode61` splits on Unicode categories, so accented letters, apostrophes and
  scripts other than Latin are handled without a custom tokenizer.
- `remove_diacritics 2` folds `café`, `cafe` and `CAFÉ` to the same token, which
  matters for imported receipts and contracts.
- Prefix indexes for two and three characters make a trailing `*` cheap. Stores
  shorter prefixes because two characters is the shortest useful prefix.

## Query parsing

`SearchQueryParser` in `:domain` turns raw text into a `ParsedSearchQuery` of
`SearchToken`s, and `SearchQueryBuilder` in `:core:database` compiles that into
FTS5 syntax. The user's text is never concatenated into SQL: every term is quoted
and every value is a bound parameter.

Supported syntax:

| Input | Meaning |
|---|---|
| `acme lease` | both terms must match (implicit AND) |
| `"acme lease"` | the exact phrase |
| `acme*` | prefix match on the last term |
| `-draft` | exclude a term, `NOT draft` |
| `acme -draft` | a positive term plus an exclusion |

Rejections are explicit and never reach the database:

- an unclosed quote returns `Close the quoted phrase`
- more than 16 tokens returns `Use at most 16 words`
- more than 200 characters returns `Search is too long`
- only exclusions returns `Add a word to search for`
- punctuation only parses to `ParsedSearchQuery.Empty`, so the screen shows the
  initial state instead of an error

Searchable content is chosen with `SearchCategory`. A query with no category
filter searches all four columns.

## Ranking

Each row is scored with `bm25(search_index, 1.0, 8.0, 4.0, 3.0)` in the order
`body, title, filename, metadata`. BM25 returns a negative value where lower is
better, so the query orders by score ascending and breaks ties by `rowid`. A title
hit therefore outranks a body hit, which matches how people describe a document.

A document can produce several matching rows. The page query returns one row per
index record, ordered by score, and `RoomSearchRepository` collapses the rows to
one document each while it scans a bounded candidate window
(`PAGING_CANDIDATE_FACTOR` rows per requested result). A collapse never changes
the order of the first occurrence, so the visible ranking is the SQL ranking.

## Snippets

`snippet(search_index, 0, char(1), char(2), '...', 12)` returns a short window
around the match with control characters marking the highlighted span. FTS5 is
asked for at most twelve tokens and the snippet is capped at 240 characters.
`SnippetParser` splits on the two marker characters and produces
`SnippetSegment(text, highlighted)` values. Compose renders those segments with a
span style, so no HTML and no `AnnotatedString` markup is ever parsed from text.
The snippet is taken from the indexed source text, not reconstructed by the UI.

Unicode safety: ranges are computed on the returned Kotlin string, the parser
never slices by byte, and a segment can start or end on a combining sequence only
if SQLite cut it there, which the twelve token window makes unlikely and which
never renders invalid text.

## Filters

`SearchFilter` carries document types, ingest states, categories, a tag id, a
person entity id, an organization entity id and a date window. Every dimension is
compiled into the SQL `WHERE` clause by `SearchQueryBuilder`, joined through
`documents`, `document_tags` and `document_entities` only when that dimension is
set. `dateRange` is a separate `LibraryDateRange` because the library screen
already owns that control.

The FTS5 auxiliary functions cannot run in a query with window functions or
`GROUP BY`: SQLite rejects `bm25` in those contexts with "unable to use function
bm25 in the requested context". The query therefore has no window function and no
grouping; deduplication happens in Kotlin over the ordered candidate rows.

## Graph filters (Prompt 12)

Two filters connect search to the relationship graph and stay in SQL:

- `entityId` keeps documents with a `document_entities` row for that entity or with a
  `graph_relationships` edge whose endpoint is that entity. It compiles to an `EXISTS`
  subquery, so a search never loads a graph.
- `relationshipType` keeps documents with at least one edge of that type. It also uses
  `EXISTS`, and an unknown or empty value is ignored rather than matched literally.

Both compose with the existing type, tag, date and category filters. A document that
matches by graph still returns its own ranked chunk, not a generated explanation. The
filters rank exactly like any other filter: BM25, then the same tie breakers.

## Pagination

Pagination is keyset, not `OFFSET`: the cursor is `(score, rowId)` from the last
returned index row, and the next page asks for rows strictly after it in the same
order. `SearchPage` carries the results, the next `SearchCursor` and `hasMore`.
The ViewModel requests one page at a time and appends, deduplicating by document
id because a document may have appeared on the previous page through another
chunk. All database work runs on the IO dispatcher.

A known limitation: editing or reprocessing documents between two pages can move
an index row to a different score, so a row may be skipped or repeated across a
page boundary. The deduplication removes repeats; a skip is possible and is
documented rather than hidden.

## History

`search_history` stores the query text, a normalized form and the time. The
normalized form is unique, so repeating a query moves the existing row to the
front instead of adding a duplicate. History is recorded only on an explicit
submit or a history tap, under 200 characters and only when the query is valid.
No result, snippet, document id or filter is stored. The history list is not a
log: deleting one entry or clearing all removes the rows.

## Index maintenance

The index is never trusted to update itself through SQL triggers, because a
trigger cannot rebuild metadata text. Every write that changes searchable content
calls `DocumentIndexer`:

- import validation and the processing worker after text extraction
- document rename and soft delete, plus bulk delete
- tag apply and remove
- field review and category correction
- intelligence publication

`SearchIndexWriter` reads the document, its chunks, tags, entities and reviewed
fields, builds `MetadataText` and replaces the document's rows in one
transaction: delete by `search_index_keys`, insert the new records, insert the key
rows. A soft deleted document is removed from the index. `search_index` is
rebuildable from `rebuild()`, which truncates and repopulates from stored text.

The processing worker depends on the `DocumentIndexer` interface in `:domain`,
whose default is `NoDocumentIndexer`, so a JVM test never needs a database.

## User interface

`SearchScreen` is stateless and renders one immutable `SearchUiState`. `SearchEntry`
collects the ViewModel with `collectAsStateWithLifecycle` and forwards a
`SearchUiEvent.OpenDocument` to navigation.

- Typing is debounced by 250 ms. A newer query cancels the older one with
  `collectLatest`, so a slow query cannot overwrite a newer result.
- The screen has explicit initial, history, invalid, error, loading, no result and
  result states. An empty archive explains that documents become searchable after
  extraction instead of pretending the archive has no matches.
- Filters live in a dialog and are shown as a chip with an active count. Clearing
  filters is one action and also available from the no result state.
- A result card shows the title, type, processing state, date, page and the
  highlighted snippet. Tapping it navigates to the document detail at the matching
  page with the first term or phrase as the highlight.
- `DocumentDetailScreen` marks every occurrence of that phrase in the extracted
  text of that page with a background span, and shows a "From search" banner with
  the phrase and page. It highlights the extracted text only; there is no PDF
  viewer and no invented position.
- History entries are removable one by one and all at once.
- Compose text annotations are used for highlights. No HTML string is built or
  parsed.

## Performance

`SearchBenchmarkTest` builds a synthetic corpus, indexes it, runs 20 queries of
different shapes, pages through the results and rebuilds the index. It is a JVM
test on the bundled SQLite build, so the numbers measure the engine and the
schema, not a phone's flash storage. Reported run on the development host:

```
SEARCH BENCHMARK documents=1000 chunks=3000 indexMs=1349 averageQueryMs=6 pages=20 pageMs=77 rebuildMs=1308 records=6000
```

- 1,000 documents and 3,000 chunks produced 6,000 index records in about 1.35 s,
  including metadata text construction.
- Twenty mixed queries averaged about 6 ms each.
- Twenty keyset pages took about 77 ms total, under 4 ms per page.
- A full rebuild of the same corpus took about 1.31 s.

These are host numbers. A mid range phone is expected to be several times slower
and no device measurement exists yet, so the honest claim is that a thousand
document corpus is small for this engine, not that a particular phone latency is
guaranteed.

## Testing

- `:domain` covers parsing, snippet parsing, filters, requests, the search use
  case and the empty query path without any Android dependency.
- `:core:database` covers the FTS table creation, index writing, ranking order,
  filters, keyset pagination, history, maintenance through document and tag
  changes, migrations 7 to 8 and 8 to 9, and the benchmark.
- `:features:search` covers the ViewModel debounce, cancellation, invalid input,
  filter and paging behaviour, and Robolectric Compose tests for the field,
  result card, states, history and filter dialog.
- `:features:library` covers match ranges, including Unicode and repeated terms,
  and the detail screen tests.

## Limitations

1. Ranking is BM25 only. There is no recency boost, no personalization and no
   semantic similarity.
2. Keyset pagination can skip a row if the index changes between pages.
3. The candidate window for collapsing duplicate documents is bounded. A document
   with many matching chunks can fill a page with one result, which the factor
   makes unlikely but does not make impossible.
4. Metadata is a single generated line. A tag or entity name is searchable, but the
   index does not store a structured field per tag, person or date.
5. Prefix matching is indexed for two and three characters only. A longer typed
   prefix still works, but it is answered by the term index rather than a prefix
   index.
6. History is local and private with no sync and no analytics. It is capped by the
   repository and can be cleared entirely.
7. The index is updated on the calling coroutine. Indexing a large document adds
   work to that import or edit, and there is no separate index queue.
8. No emulator or device run exists for this milestone, so the UI was verified by
   Robolectric Compose tests and a debug build, not by tapping through the app.
9. The bundled SQLite build adds several megabytes to the APK. That is the cost of
   FTS5 on a platform where the system provider does not compile it.
