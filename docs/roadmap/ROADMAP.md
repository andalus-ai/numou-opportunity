# Numou Opportunity Roadmap

## M0 — Architecture baseline

- [x] Establish repository purpose and provisional domain boundaries.
- [x] Identify Marketplace, Customer/CRM, Preneur, Deal, Partnership and Venture ownership.
- [x] Define business-formation opportunity versus CRM sales opportunity versus commercial marketplace listing.
- [x] Record domain model, lifecycle and integration candidates.

## M0.1 — Existing capability audit (documentation review completed)

- [x] Inspect Marketplace README, contributor guidance, discovery application service and listing aggregate.
- [x] Confirm Marketplace owns commercial seller listings, storefronts, discovery projections, carts and checkout coordination.
- [x] Inspect Commerce ownership; its README directs Marketplace to the dedicated repository and marks the legacy in-tree marketplace directory temporary and excluded from the root reactor.
- [x] Inspect Customer/CRM ownership in the canonical Numou capability matrix; CRM sales opportunities remain Customer-owned.
- [x] Inspect Preneur profile ownership and Deal formation boundaries.
- [x] Record Opportunity's distinct business-formation scope and explicit referral boundaries.
- [ ] Inspect Marketplace legacy migration-parity inventory and all active consumer contracts before any code movement.
- [ ] Inspect Social, Document, Security, Sharia and Governance public contracts before adding runtime dependencies.
- [ ] Update catalog/matrix and obtain architecture approval for implementation scope.

Audit limitation: this is a documentation and public-contract review, not a complete source-to-target migration audit. Repository builds, tests, runtime adapters and all consumer integrations were not executed or verified.

## M1 — Domain foundation

Implementation note: framework-free domain and application modules are committed. CI verification is recorded per workflow run; application contract coverage and persistence remain open.

- [x] Establish an independent Java 21 Maven reactor; shared Numou parent alignment remains pending until its published artifact and conventions are verified.
- [x] Implement framework-free domain module with tenant-scoped Opportunity aggregate and explicit lifecycle.
- [x] Implement application module with tenant-scoped lookup, authorization and persistence ports for participation use cases.
- [ ] Add application/contract tests for lifecycle, versioning, visibility and idempotency (domain-level lifecycle/versioning tests are present; application contracts are not yet implemented).
- [ ] Keep domain free of framework and persistence dependencies.

Exit criteria: pure domain tests and architecture dependency checks pass.

## M2 — Participation and qualification

- [x] Add distinct expressions of interest, formal applications, invitations and response lifecycles.
- [x] Pin application submissions to immutable opportunity requirement versions.
- [x] Implement eligibility evaluation against the application's pinned requirement snapshot; qualification remains separate from application acceptance.
- [x] Version-pinned eligibility evaluation aggregate with criterion-level outcomes and evidence references.
- [x] Reviewer conflict declarations, recusal of conflicted contributions, unique reviewer votes and configurable quorum/approval threshold.
- [ ] Evidence authorization and field-level disclosure policy integration through Document and authorized Preneur projections.
- [ ] Privacy and field-level disclosure policy integration.
- [x] Add application orchestration ports for evaluation creation, assessment, conflict disclosure/clearance, reviewer voting and finalization.
- [x] Add application tests proving evaluation uses the original application requirement version after opportunity requirements change.

Exit criteria: full application workflow is tenant-safe, auditable and reproducible.

## M2.3 — Command reliability foundation

- [x] Define trusted tenant/actor command envelope, stable idempotency key and payload fingerprint.
- [x] Define command receipt/replay result and explicit idempotency conflict behavior.
- [x] Define transaction-scoped audit and versioned outbox contracts.
- [x] Add idempotent command facade for eligibility evaluation mutations.
- [x] Add tests for same-key replay, changed-payload rejection and rollback behavior in the command executor contract.
- [x] Add PostgreSQL adapter module with tenant-scoped JDBC transaction runner, durable command receipt executor, audit writer and outbox writer.
- [x] Add PostgreSQL migration baseline with forced row-level tenant isolation for command receipts, audit and outbox.
- [x] Implement tenant-scoped JDBC aggregate repositories for Opportunity, participation and eligibility evaluation; repositories enlist through the shared transaction runner.
- [x] Add explicit Opportunity persistence state and invariant-checked reconstitution; provide a schema-versioned Jackson JSON codec and round-trip tests.\n- [x] Add invariant-preserving persistence state and schema-versioned production codecs for expressions of interest, applications, invitations and eligibility evaluations.\n- [ ] Verify executor/repository composition and command-level atomicity.
- [x] Add idempotent command facade for expression-of-interest, application and invitation creation, with audit and versioned outbox records.
- [ ] Add participation transition command idempotency and optimistic concurrency persistence constraints.
- [ ] Add outbox relay, retry/backoff, poison-message handling, metrics and reconciliation.
- [ ] Add integration tests against the selected database and broker.

Exit criteria: a committed command has exactly one durable receipt/audit/outbox record set; retries return the original result; failed transactions leave no partial records; delivery is at-least-once and consumers deduplicate by event ID.

## M3 — Discovery and publication

- [ ] Publication review and visibility lifecycle.
- [ ] Search/query application contracts and bounded pagination.
- [ ] Non-authoritative discovery projection and idempotent projection consumer.
- [ ] Search/index adapter selected by composition; no search vendor dependency in domain.
- [ ] Abuse, fraud, moderation and reporting integration.

Exit criteria: discovery respects visibility, expiry, publication and trusted tenant scope.

## M4 — Deal handoff

- [ ] Durable conversion aggregate/record.
- [ ] Versioned Deal handoff contract.
- [ ] Stable idempotency and reconciliation.
- [ ] Contract tests with numou-deal.
- [ ] Participant and evidence references transferred only with explicit authorization.

Exit criteria: retries cannot create duplicate deals and source opportunity history is preserved.

## M5 — Production hardening

- [x] Initial PostgreSQL command-reliability persistence adapter and migration baseline.
- [x] Aggregate-specific JDBC repository adapters and tenant-isolated aggregate migration baseline.
- [x] PostgreSQL 16 PostgreSQL service verification of Flyway migrations, runtime-role RLS isolation and optimistic revision rejection.
- [x] Production Opportunity codec with invariant-preserving rehydration and schema-version validation.\n- [ ] Production codecs for participation and eligibility aggregates; outbox relay and broker integration.
- [ ] Transactional outbox/inbox and operational recovery.
- [ ] Tenant isolation, authorization and privacy tests.
- [ ] Observability, retention, export and deletion/anonymization policies.
- [ ] CI, dependency and security scans; consumer compatibility checks.

Exit criteria: independent build, migrations, contract tests and CI evidence; release readiness assessed separately.
