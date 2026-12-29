# Numou Opportunity

Numou Opportunity is a neutral business-opportunity lifecycle capability for sourcing, publishing, discovering, qualifying, evaluating and progressing opportunities that may result in a deal, partnership, venture, project or another business outcome.

It is designed for Syirkah Preneur, but is not Syirkah-specific. It must support Sharia and non-Sharia business contexts through configurable policy references and integrations, without embedding a single commercial or jurisprudential model in its core.

## Ownership

Opportunity owns:
- Opportunity identity, purpose, scope, classification and lifecycle.
- Opportunity briefs, requirements, eligibility criteria and participation conditions.
- Opportunity publication and visibility state.
- Expressions of interest, applications, invitations and responses.
- Qualification, evaluation, screening and selection records.
- Opportunity-specific participant pipeline and decision history.
- Structured opportunity data such as funding need, requested capabilities, location, stage, timeline and expected outcomes, with provenance and visibility controls.
- Conversion/handoff requests to Deal, Partnership, Venture, Project or another owning capability.

Opportunity does not own:
- Canonical people, organization or identity records (Identity).
- Professional/investor/advisor profiles and evidence-backed career claims (Preneur).
- Generic social graph, feed, posts, comments or communities (Social).
- Product/service catalogs, seller storefronts, buyer carts, checkout or commercial orders (Commerce/Marketplace).
- Deal negotiation, due diligence workspace, deal terms or deal execution (Deal).
- Partnership relationships, participation rights or partnership lifecycle (Partnership).
- Venture identity and lifecycle (Venture).
- Contract legal obligations and execution (Contract).
- Accounting, investment custody, payment execution, escrow, wallet, capital ledger or settlement (Finance).
- Project execution, tasks or milestones (Project).
- Authorization policy, credentials or tenant lifecycle (Security/Core).

## Lifecycle

Typical progression:

Draft → Review → Published → Receiving Interest → Screening → Shortlisted → In Discussion / Referred to Deal → Converted / Fulfilled / Withdrawn / Rejected / Expired / Closed.

The lifecycle must be configurable by opportunity type and policy profile. Not every opportunity follows every state, and conversion is an explicit handoff—not an implicit creation of a deal or venture.

## Start here

- [Contributor guidance](AGENTS.md)
- [Domain boundaries](docs/architecture/DOMAIN-BOUNDARIES.md)
- [Domain model and lifecycle](docs/architecture/DOMAIN-MODEL-AND-LIFECYCLE.md)
- [Integration contracts](docs/architecture/INTEGRATION-CONTRACTS.md)
- [Roadmap](docs/roadmap/ROADMAP.md)

## Status

Documentation-only architecture baseline. No production implementation, persistence adapter, API, event publisher, Maven build or CI verification is claimed yet.
