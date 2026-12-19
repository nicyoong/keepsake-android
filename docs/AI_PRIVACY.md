# AI privacy and external provider policy

This document describes how assistant requests are bounded and what leaves the device.
It makes no claim about a provider's internal retention or training policy.

## 1. Default behavior

- The assistant runs locally by default. The local provider builds answers from local
  retrieval rows and does not send data over the network.
- Remote processing is off until the user enables `allowRemoteProcessing` and selects a
  provider id in `AiProcessingPolicy`.
- The policy disclosure shown to the user says which provider receives selected snippets
  and warns that remote requests are not end to end encrypted.

## 2. Provider policy

`ProviderGateway` and `PolicyGuard` enforce these controls:

- Remote use requires both the remote toggle and a matching provider id.
- A provider allowlist selects approved provider implementations. An unapproved provider
  gets `PROVIDER_NOT_ALLOWED`.
- Request size is checked against a token budget before sending. An oversized request is
  rejected with `REQUEST_TOO_LARGE`.
- Each request has a timeout, currently 15 seconds, and at most two attempts with a short
  delay between them.
- Calls are rate limited per time window.
- A provider failure returns a generic failure. Raw provider error text is not shown.
- Sensitive category filtering and excluded document ids remove matching evidence before
  the request is built.
- Default excluded categories: identity, medical and financial statement documents.

## 3. What leaves the device

When remote processing is enabled, only selected and minimized document snippets, the
user question and the required instructions are sent to the chosen provider. Passwords,
tokens, keys, session data and unrelated documents are not sent. No automatic background
upload exists.

## 4. Prompt and log handling

- System, developer and untrusted document blocks are kept separate. Document text is
  marked as untrusted data.
- Prompts and provider responses are not written to logs. Error paths log no snippet text.
- The assistant has no tools, no SQL execution and no write actions. It cannot approve a
  consequential action. A future tool interface must use typed tools, an allowlist and
  explicit user approval for actions.
- Output is typed and citations are validated against retrieved evidence, so a remote
  answer cannot cite or reveal documents outside the account's retrieval result.

## 5. Prompt injection limits

Instruction injection defenses are layered text boundaries and typed output checks. They
reduce risk but cannot guarantee that a model ignores hostile text inside a document. The
design limits impact because the model has no tools and no data access beyond the
authorized retrieval result. Tests use synthetic injection fixtures only.

## 6. Not implemented or not claimed

- No provider data processing agreement, zero retention setting or training opt out is
  verified or claimed.
- No on device model sandboxing beyond the app sandbox.
- No per document approval prompt before each remote request.
- No remote provider is configured by default and none was contacted in tests.
