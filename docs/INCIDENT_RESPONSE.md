# Incident response

This document gives a practical response plan for a security incident. It is a plan, not
a claim that an incident has occurred. Legal and regulatory notification duties need
review by a qualified adviser.

## 1. Roles

- Incident lead: owns the response and decisions.
- Engineering responder: contains, fixes and verifies technical work.
- Communications owner: handles user and partner notices.
- Privacy or legal adviser: decides notification duties.

Assign named people before production use. No on call rota exists in the repository.

## 2. Detection sources

- Security audit events in `security_audit_events`: failed logins, rejected refresh
  tokens, session lists and revocations, exports, deletions, document reads, uploads and
  downloads. Accounts can export their own events through `GET /api/v1/account/audit`.
- Application logs with correlation ids and no secrets or document content.
- Database audit trigger failures that indicate an attempted update or delete of audit
  rows. The scheduled retention job deletes only rows older than the retention window.
- Monitoring alerts on error rate, login failures, storage errors and disk or database
  capacity. No alert rules are defined in this repository yet.
- User reports of unexpected sessions, documents or unauthorized changes.

## 3. Response steps

1. Triage and classify the incident. Record the start time, reporter and affected
   components.
2. Contain:
   - Revoke all sessions for an affected account or for all accounts through the session
     service or database, and invalidate refresh tokens.
   - Set a new `KEEPSAKE_JWT_KEY_ID` and `KEEPSAKE_JWT_SECRET`. Leave
     `KEEPSAKE_JWT_PREVIOUS_SECRETS` empty to invalidate every access token at once. For
     a planned rotation, move the old `id:secret` pair to the previous list until the
     tokens expire.
   - Rotate the sync cursor secret with a new key id if cursors may be forged. Leave the
     previous cursor list empty to reject old cursors.
   - Rotate the storage key: set a new primary key id and key, keep old keys in the
     previous list until objects are re encrypted, then remove compromised keys if safe.
   - Rotate database credentials and restrict network access.
   - Disable a compromised remote AI provider for users or by configuration.
3. Preserve evidence: keep audit rows, logs and database state. Audit rows are append
   only, so do not disable the trigger. Take a copy before fixes.
4. Eradicate: patch the flaw, add a regression test and deploy the fix.
5. Recover: verify normal operation, sign in, document access, uploaded documents and
   sync. Monitor for recurrence.
6. Assess impact: which accounts, documents, tokens or keys were exposed, for how long.
7. Notify affected users, partners and authorities when required by law or contract.
8. Review after the incident: timeline, root cause, gaps and follow up actions.

## 4. Specific playbooks

### Leaked refresh token or stolen device

- Revoke the affected session or all sessions of the account.
- The session guard makes the access token stop working on the next request.
- Advise a password change. A lost device may still hold local data; no remote wipe
  exists.

### Leaked JWT secret

- Set a new key id and JWT secret, leave the previous secret list empty, and restart.
  Every access token becomes invalid. Do not keep the leaked secret in the previous list.
- Sessions and refresh tokens are still in the database; inspect sessions and revoke
  suspicious ones.

### Leaked storage key

- Treat affected documents as disclosed. Rotate the key ring primary key and plan a re
  encryption job, which is not automated yet.
- Old encrypted copies and backups remain decryptable with the leaked key.

### Compromised AI provider

- Disable remote processing by policy.
- Identify which users enabled that provider from configuration and policy records, and
  notify them.

## 5. Contact and reporting

No security contact address is committed in the repository. Add a monitored security
mailbox and a vulnerability disclosure policy before public release.
