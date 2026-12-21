# Alerting

No alert rules are configured in this repository. This document defines the signals
and response levels to configure in the chosen monitoring system.

## Severity levels

- SEV1: data loss, account data exposure, full outage or corrupted backups. Page the
  incident lead immediately.
- SEV2: core feature failure, readiness failure, auth failure or backup failure.
  Respond within 30 minutes.
- SEV3: degraded feature, high error rate, growing queue or disk above 85 percent.
  Respond during the working day.
- SEV4: capacity trend or single failed non critical job. Handle in normal work.

## Required alerts

| Signal | Condition | Severity | First action |
|---|---|---|---|
| Backend down | Liveness probe fails for 2 minutes | SEV1 | Check host, container and logs |
| Not ready | Readiness returns 503 for 5 minutes | SEV2 | Check database reachability and pool |
| Database down | Readiness fails and database container is unhealthy | SEV1 | Check disk, memory and database logs |
| Database pool | Connection wait timeouts or pool use above 90 percent | SEV2 | Check leaks and slow queries |
| High 5xx rate | More than 2 percent of responses over 5 minutes | SEV2 | Check recent deploy and error logs |
| Auth abuse | Login failure or rate limit spike over 10 times baseline | SEV3 | Inspect source and block if needed |
| Workflow failures | Dead letter count grows in `automation_workflows` | SEV3 | Inspect workflow audit rows |
| Event lag | Unprocessed automation events older than 15 minutes | SEV3 | Check scheduler and database |
| Backup failure | Backup systemd unit exits non zero or no recent dump | SEV2 | Run backup manually and check storage |
| Disk usage | Data volume above 85 percent | SEV3 | Expand volume or prune old backups |
| Object storage failure | Upload or download storage errors exceed baseline | SEV2 | Check volume, permissions and encryption key |
| External provider outage | AI or scanner errors exceed baseline | SEV3 | Disable provider and use local flow |

## Operational notes

- No metrics exporter exists, so most rules need log queries, database checks or new
  meters before they can fire.
- Keep alert thresholds tied to measured baselines. Do not invent numbers for p95
  latency without a load test.
- Group related alerts to avoid alert fatigue. One outage should not page for every
  endpoint separately.
- Record every page and every follow up action in the incident record.

## Escalation

Assign an on call owner, backup owner and escalation contact before production use.
The repository has no rota. Until owners exist, alerts must route to a monitored team
address and a named release manager.
