# Numou Opportunity Roadmap

## M0 — Ownership and source audit (current)

- [x] Establish repository purpose and provisional domain boundaries.
- [x] Identify Marketplace, Customer/CRM, Preneur, Deal, Partnership and Venture overlap.
- [ ] Inspect Commerce/Marketplace and Customer/CRM source and public contracts.
- [ ] Decide catalog and matrix ownership wording with evidence.
- [ ] Inspect existing workflow, document, security and social contracts.
- [ ] Record ADRs and source-to-target inventory before implementation.

**Exit criteria:** no unresolved duplicate owner for listing, CRM pipeline, matching, applications, deal formation or venture lifecycle.

## M1 — Domain foundation

- [ ] Java 21 / shared Numou Maven parent alignment and independent reactor.
- [ ] Domain module with tenant-scoped Opportunity aggregate and explicit lifecycle.
- [ ] Application module with ports/use cases and trusted context abstractions.
- [ ] Application/contract tests for lifecycle, versioning, visibility and idempotency.
- [ ] No framework or persistence dependency in domain.

**Exit criteria:** pure domain tests and architecture dependency checks pass.

## M2 — Participation and qualification

- [ ] Expressions of interest, applications, invitations and responses.
- [ ] Versioned requirements and eligibility snapshots.
- [ ] Evaluation records, decision rationale and conflict-of-interest disclosures.
- [ ] Evidence references through Document and authorized Preneur projections.
- [ ] Privacy and field-level disclosure policy integration.

**Exit criteria:** full application workflow is tenant-safe, auditable and reproducible.

## M3 — Discovery and publication

- [ ] Publication review and visibility lifecycle.
- [ ] Search/query application contracts and bounded pagination.
- [ ] Non-authoritative discovery projection and idempotent projection consumer.
- [ ] Indexing adapter selected by composition; no search vendor dependency in domain.
- [ ] Abuse, fraud, moderation and reporting integration.

**Exit criteria:** discovery respects visibility, expiry, publication and trusted tenant scope.

## M4 — Deal handoff

- [ ] Durable conversion aggregate/record.
- [ ] Versioned Deal handoff contract.
- [ ] Stable idempotency and reconciliation.
- [ ] Contract tests with numou-deal.
- [ ] Participant and evidence references transferred only with explicit authorization.

**Exit criteria:** retries cannot create duplicate deals and source opportunity history is preserved.

## M5 — Production hardening

- [ ] Persistence adapter and migrations.
- [ ] Transactional outbox/inbox and operational recovery.
- [ ] Tenant isolation, authorization and privacy tests.
- [ ] Observability, retention, export and deletion/anonymization policies.
- [ ] CI, dependency and security scans; consumer compatibility checks.

**Exit criteria:** independent build, migrations, contract tests and CI evidence; release readiness assessed separately.
