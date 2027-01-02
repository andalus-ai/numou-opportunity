# Numou Opportunity

Numou Opportunity is a neutral business-formation opportunity lifecycle capability for sourcing, publishing, discovering, qualifying, evaluating and progressing opportunities that may result in a deal, partnership, venture, project or another business outcome.

It is designed for Syirkah Preneur, but is not Syirkah-specific. It supports Sharia and non-Sharia business contexts through configurable policy references and integrations, without embedding a single commercial or jurisprudential model in its core.

## Canonical distinction

Opportunity owns business-formation opportunities: openings to find investors, co-founders, operating partners, specialist contributors, suppliers, customers, advisors, asset contributors or collaborators for a defined undertaking.

It is not:
- A CRM sales opportunity or customer lead (Customer/CRM).
- A product/service listing, storefront, cart or checkout flow (Marketplace/Commerce).
- A deal room or negotiation record (Deal).
- A durable partnership or venture record (Partnership/Venture).

## Ownership

Opportunity owns opportunity identity, purpose, scope, classification, lifecycle, briefs, requirements, eligibility, publication, expressions of interest, applications, invitations, evaluation, selection, participant pipeline and conversion/handoff requests.

Opportunity does not own canonical identity (Identity); professional profiles (Preneur); social graph (Social); customer leads and sales pipeline (Customer/CRM); commercial offerings, storefronts, carts or orders (Commerce/Marketplace); deal negotiation (Deal); partnership lifecycle (Partnership); venture lifecycle (Venture); legal obligations (Contract); accounting, custody, payment or settlement (Finance); project execution (Project); or authorization and tenant lifecycle (Security/Core).

## Lifecycle

Draft → Review → Published → Receiving Interest → Screening → Shortlisted → Referred to Deal / Converted / Fulfilled / Withdrawn / Rejected / Expired / Closed.

The lifecycle is configurable by opportunity type and policy profile. Conversion is an explicit handoff—not an implicit creation of a deal or venture.

## Start here

- Contributor guidance: AGENTS.md
- Domain boundaries: docs/architecture/DOMAIN-BOUNDARIES.md
- Domain model and lifecycle: docs/architecture/DOMAIN-MODEL-AND-LIFECYCLE.md
- Integration contracts: docs/architecture/INTEGRATION-CONTRACTS.md
- ADR-001: docs/architecture/ADR-001-OPPORTUNITY-OWNERSHIP.md
- Roadmap: docs/roadmap/ROADMAP.md

## Implementation status

M1 domain foundation is underway. The repository now contains a Java 21 Maven reactor and a framework-free `numou-opportunity-domain` module with typed identity, extensible opportunity type keys, visibility, versioned requirements, lifecycle transitions and immutable history views.

The domain now has separate expression-of-interest, formal application and invitation records with contextual participant capacity, independent lifecycle decisions and history. Application submissions pin the current requirements version. Eligibility evaluation is pinned to that immutable requirement snapshot and records criterion-level outcomes, external evidence references, reviewer conflict declarations, recusal, reviewer votes and configurable quorum/approval thresholds. A qualified result is not application acceptance. The application module now exposes evaluation orchestration through tenant-scoped application/opportunity lookup, evaluation persistence and reviewer authorization ports. Application-level tests cover requirement-version pinning. The evaluation command boundary now defines trusted command envelopes, tenant-scoped idempotency receipts, replay results, audit records and versioned outbox messages. Its executor contract requires aggregate writes, command receipt, audit and outbox to commit atomically; persistence adapters must enlist in that transaction. An optional `numou-opportunity-postgres-adapter` module now provides a tenant-scoped JDBC transaction runner, a PostgreSQL idempotent command executor, durable command receipts, audit writes, an outbox table and a versioned result-codec SPI. Nested synchronous JDBC repository calls join the executor transaction when they use the same runner and tenant. The adapter includes forced row-level tenant policies and a migration baseline. Aggregate-specific JDBC repository adapters now cover Opportunity, expressions of interest, applications, invitations and eligibility evaluations. They use tenant-scoped JSONB storage, explicit schema-versioned codec interfaces and optimistic revision checks, and join the shared transaction when composed with the same runner. The V002 migration creates tenant-isolated aggregate tables. All five persisted aggregates now have explicit domain-owned persistence states and schema-versioned Jackson codecs. Opportunity, expression-of-interest, application and invitation reconstitution replays validated domain decisions; eligibility evaluation reconstitution validates pinned criteria, reviewer references, conflicts, votes and result state. JDBC repository constructors provide these codecs by default. Round-trip and malformed/inconsistent-state tests cover the codec boundary. Outbox relay and broker integration remain open. PostgreSQL integration tests now execute both migrations against PostgreSQL 16 and verify runtime-role tenant isolation and optimistic revision rejection. Participation creation has idempotent command facades for expressions of interest, applications and invitations; end-to-end atomicity still depends on composition wiring these repositories to the same transaction runner and executor. Evidence authorization, participation transition idempotency, APIs and downstream Deal handoff remain open.
