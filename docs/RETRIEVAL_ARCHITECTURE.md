# Retrieval architecture

`RetrievalPlanner` maps intents to explicit strategies. `HybridRetriever` runs keyword, semantic, structured field, entity, timeline and reconciliation strategies, records gaps, ranks and limits results. Account scope is enforced by `AccountScopedRetrieval`. `PolicyGuard` removes excluded and sensitive documents. Embeddings use the deterministic `HashingEmbeddingProvider` baseline with model version reindex detection. pgvector was not introduced because the backend has no evidence store.
