# ADR-001: Business-Formation Opportunity Ownership

- Status: Accepted as the initial repository boundary
- Date: 2026-12-29
- Decision owners: Numou ecosystem architecture

## Context

The Numou ecosystem already has adjacent capabilities:
- Customer/CRM owns customer lifecycle, CRM, leads and sales opportunities.
- Commerce/Marketplace owns commercial offerings integration, seller storefronts/listings, discovery projections, carts and checkout coordination.
- Preneur owns professional and entrepreneurial profiles and evidence-backed assertions.
- Deal owns negotiation, due diligence, proposals and formation handoffs.

Syirkah Preneur needs a capability to connect people and organizations around the formation of a business undertaking. Reusing the word "opportunity" without a precise boundary risks duplicating CRM pipelines or commercial marketplace listings.

## Decision

numou-opportunity owns business-formation opportunities: structured openings to attract and qualify investors, founders, operating partners, advisors, specialists, suppliers, customers, asset contributors or other participants for a defined business undertaking.

It owns opportunity publication, requirements, eligibility, expressions of interest, applications, invitations, evaluation, selection and explicit downstream handoff.

It does not own:
- CRM customer leads or sales opportunities (Customer/CRM).
- Commercial products/services, storefronts, carts or checkout (Commerce/Marketplace).
- Professional profiles (Preneur).
- Negotiation, due diligence or deal formation (Deal).
- Durable partnership relationship (Partnership).
- Venture identity/lifecycle (Venture).
- Contract execution or financial commitments (Contract/Finance).

## Consequences

1. Opportunity search and discovery are domain-specific query capabilities. Marketplace's commercial listing aggregate and discovery query are not reused as Opportunity's aggregate or runtime dependency.
2. Shared search/index technology may be reused only through a neutral, replaceable infrastructure port or separately owned platform capability.
3. A CRM sales opportunity may be referred into Opportunity only by an explicit provenance-preserving handoff when the subject changes into a business-formation opportunity.
4. Marketplace listings may be referenced by an Opportunity, but applications and expressions of interest never invoke checkout.
5. Opportunity-to-Deal conversion is explicit, idempotent and revision-pinned.
6. The boundary is neutral by default. Sharia arrangement labels and policy references are metadata/integration inputs, not rulings or hard-coded lifecycle rules.

## Evidence reviewed

- numou-marketplace README, AGENTS, MarketplaceDiscoveryApplicationService and MarketplaceListing.
- numou-commerce README.
- numou-preneur README.
- numou-deal ownership and lifecycle documents.
- numu domain capability matrix and capability catalog.

## Revisit when

- A full Marketplace legacy migration-parity audit reveals a conflicting active contract.
- Customer/CRM publishes a cross-domain referral contract that requires a revised integration.
- A shared search infrastructure capability is formally approved.
