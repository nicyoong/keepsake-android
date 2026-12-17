# Instruction injection security

Document content is untrusted. `EvidenceBoundary` sanitizes blocks and marks them untrusted. The assistant has no tools and cannot run SQL or modify data. Typed query models, account scoped retrieval and output validation prevent injection from changing permissions. Tests cover injection text, fabricated citations, account isolation and provider policy.
