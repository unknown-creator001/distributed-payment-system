# Project 9 — Distributed payment simulation

## Architecture

    Client -> payment-api -> payments DB (PENDING)
                    |
                    | HTTP with stable payment UUID
                    v
              mock-provider -> provider DB (terminal)
                    |
                    v
             payment-api -> guarded finalization

A network error does not prove the provider failed. A provider may commit and then lose its response. Two independent databases cannot be atomically committed with a local Spring transaction. The design uses durable state and reconciliation instead of trusting distributed timeouts.

## Milestone 1 — Durable local claim

Implement PaymentStore.claim and finish. Unique key serializes concurrent attempts, same payload replays; different payload conflicts. Terminal state never changes. Use integer minor units. Run PaymentStoreTest.

## Milestone 2 — Provider idempotency

Implement ChargeService.charge. Provider stores one charge per payment UUID; verify payload matches when replaying. AMBIGUOUS_ONCE commits first, then controller returns 503. DECLINE is a known terminal business outcome, not a transient failure. Run ProviderTest.

## Milestone 3 — Orchestrate and reconcile

Implement PaymentService.attempt. Do not hold a DB transaction across network I/O. On response verification, finish guarded; on timeout/5xx/unrecognized reply keep pending. Reconciliation sends the SAME provider UUID and original amount. Never replace uncertain charge with a new ID. Run both apps and scripts/smoke.sh.

## Milestone 4 — Failure drills

Stop provider, send payment, observe pending; restart provider and reconcile. Test same-key concurrent requests and mismatched payload. Explain why pending rows need a monitored age, bounded backoff, reconciliation queue and a manual review state if results remain ambiguous. Compare idempotency, retry and state transitions.

## Extensions

- Add a bounded background reconciliation worker with lease, next_attempt_at, attempts and operator review.
- Add expiry/retention of idempotency keys without losing reconciliation safety.
- Design separate charge/refund operations and a double-entry ledger for fictional tokens only.
- Add request authentication, audit trail, metrics, and contract tests for versioned provider API.

## Completion gate

- [ ] Explain why 503/timeouts are unknown, not declined.
- [ ] Verify both DB rows and same UUID after retry.
- [ ] Explain short transactions and terminal-state compare-and-set.
- [ ] All tests and real cross-service smoke script pass; implement one extension.

Never connect this teaching simulator to a real gateway or payment network.
