# Opportunity Integration Contracts

## 1. Dependency direction

Opportunity depends on public contracts, not private persistence or internal classes.

- Numou Core: trusted tenant context, shared identifiers and foundational primitives.
- Identity: canonical person/organization references.
- Preneur: authorized professional/investor/advisor profile projections and evidence references.
- Security: authorization decisions and policy enforcement.
- Document: evidence and document references.
- Social: optional publication/share references; no social graph ownership.
- Customer/CRM: optional explicit referral from a CRM sales opportunity; no shared aggregate or mandatory runtime dependency.
- Commerce/Marketplace: optional references to commercial offerings/listings; no shared discovery aggregate, cart or checkout dependency.
- Deal: explicit conversion/handoff target.
- Partnership, Venture, Project: optional downstream references/handoffs according to approved workflows.
- Sharia/Governance: policy profile and review references where configured.

Do not add dependencies merely because a product screen displays data from another capability. Prefer host composition and application ports.

## 2. Application use cases

Initial application contract candidates:
- CreateOpportunity
- UpdateOpportunityDraft
- SubmitOpportunityForReview
- ApproveOpportunityPublication
- PublishOpportunity
- PauseOpportunity
- ResumeOpportunity
- SearchOpportunities
- GetOpportunityDetail
- ExpressInterest
- WithdrawInterest
- SubmitApplication
- UpdateApplicationBeforeSubmission
- WithdrawApplication
- InviteParticipant
- RespondToInvitation
- RecordEvaluation
- ShortlistApplication
- RejectApplication
- CloseOpportunity
- RequestOpportunityConversion
- ReconcileOpportunityConversion

All commands derive tenant and actor from trusted context. Commands require authorization, expected aggregate version where mutation is conditional, and idempotency keys for retriable external effects.

## 3. Event candidates

Use versioned, tenant-scoped events with stable event IDs and correlation/causation metadata. Event names are proposals, not finalized public schema until contract tests and compatibility policy are established.

- opportunity.created.v1
- opportunity.submitted_for_review.v1
- opportunity.publication_approved.v1
- opportunity.published.v1
- opportunity.updated.v1
- opportunity.paused.v1
- opportunity.resumed.v1
- opportunity.interest_expressed.v1
- opportunity.application_submitted.v1
- opportunity.application_withdrawn.v1
- opportunity.application_shortlisted.v1
- opportunity.application_rejected.v1
- opportunity.invitation_responded.v1
- opportunity.closed.v1
- opportunity.conversion_requested.v1
- opportunity.converted.v1
- opportunity.conversion_failed.v1

Events should carry references and minimal facts, not full sensitive applications, investor data, identity evidence or confidential documents.

## 4. Conversion contract

Conversion to Deal is the primary Syirkah Preneur path:
1. Opportunity selects the approved opportunity version and eligible participants.
2. Authorized actor requests conversion with a stable idempotency key.
3. Opportunity persists a conversion record before dispatch.
4. Deal accepts or rejects the request through its public application contract.
5. Opportunity records the target Deal ID and conversion outcome.
6. Retries use the same conversion ID/key; uncertain outcomes are reconciled by querying Deal with that stable reference.
7. Opportunity history remains intact.

Deal owns negotiation, due diligence, proposed terms and deal status. After Deal reaches its approved outcome, it may request Contract, Partnership and Venture creation through their own contracts. Opportunity does not orchestrate the entire downstream lifecycle.

## 5. Discovery contract

Opportunity discovery is a domain query over business-formation opportunities, not a shared universal marketplace search engine. It must:
- Apply trusted tenant and publication scope.
- Respect visibility and confidentiality rules.
- Exclude expired, withdrawn, paused and unpublished opportunities as policy requires.
- Avoid returning sensitive funding or identity data.
- Return stable opportunity IDs and projection version/timestamp.
- Re-check authoritative state and authorization before detail access or application/invitation.

Search/index adapters are replaceable infrastructure. Do not depend on Marketplace's commercial listing aggregate or make Marketplace a runtime dependency solely to reuse its search technology.

## 6. Reliability and security

- Use tenant-scoped unique idempotency keys for application submission, invitation responses and conversion.
- Use optimistic concurrency for aggregate mutations.
- Persist conversion intent and outbox event atomically.
- Consumers use inbox/deduplication and idempotent handlers.
- Treat event delivery as at-least-once.
- Bound retries and provide reconciliation for uncertain downstream outcomes.
- Enforce tenant isolation in persistence and cross-tenant sharing only through explicit, audited visibility policy.
- Prevent IDOR by authorizing every resource/action; unguessable IDs are not authorization.
- Audit sensitive reads and disclosure changes where required.
