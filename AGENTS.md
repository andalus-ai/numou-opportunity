# Numou Opportunity — Contributor Guidance

This file is the concise entry point. Read the capability catalog and the documents linked below before changing ownership, contracts or implementation.

## Before changing code

1. Read [Domain Boundaries](docs/architecture/DOMAIN-BOUNDARIES.md), [Domain Model and Lifecycle](docs/architecture/DOMAIN-MODEL-AND-LIFECYCLE.md), [Integration Contracts](docs/architecture/INTEGRATION-CONTRACTS.md), and the [Roadmap](docs/roadmap/ROADMAP.md).
2. Inspect actual source, Maven reactors, public contracts, tests and consumers. Do not infer implementation from repository existence or documentation.
3. Check the Numou capability catalog and domain capability matrix in `andalus-ai/numu` before adding a capability or dependency.

## Non-negotiable rules

- Keep the domain framework-, transport-, persistence- and vendor-neutral.
- Derive tenant and actor from trusted execution context; never trust caller-supplied tenant or actor identifiers.
- Enforce tenant isolation and resource-level authorization at every application boundary.
- Use stable identifiers, explicit lifecycle transitions, optimistic concurrency and idempotency for retried commands.
- Preserve provenance, evidence references, visibility decisions and decision history.
- Publish versioned contracts/events; use transactional outbox/inbox where durable cross-capability delivery is required.
- Do not store canonical identity, professional profile, social graph, commercial order, deal, partnership, venture, contract, financial ledger or project state owned elsewhere.
- Do not make an expression of interest an investment commitment, an application an accepted partner, or an opportunity conversion an automatic deal/venture creation.
- Keep Sharia rules out of the neutral core. Store policy references and evaluation outcomes from approved policy owners where applicable.
- Prefer a small coherent implementation over speculative modules and generic universal abstractions.

## Quality gates

Test lifecycle invariants, tenant isolation, authorization, visibility, idempotency, optimistic concurrency, evidence provenance, conversion idempotency and event compatibility. Do not claim builds, tests, migrations or production readiness unless verified.
