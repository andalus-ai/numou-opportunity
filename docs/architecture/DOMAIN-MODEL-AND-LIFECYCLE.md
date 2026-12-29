# Opportunity Domain Model and Lifecycle

## 1. Aggregate candidates

Start with a small set of aggregates. Split only when independent lifecycle, consistency or scaling requirements justify it.

### Opportunity

Owns:
- Stable opportunity ID and tenant ID.
- Owner subject reference and owning organization reference where applicable.
- Title, summary, detailed brief and opportunity type.
- Intended outcome and target participant/contribution categories.
- Industry/topic classifications and geographic scope.
- Requirements, eligibility criteria and desired capabilities.
- Funding requirement descriptors where relevant (amount/currency references, purpose, timing and evidence); these are requests, not offers or commitments.
- Expected timeline, milestones as descriptive expectations, and expiry/review dates.
- Visibility, confidentiality and publication policy references.
- Lifecycle status, version and audit metadata.
- Source/provenance references and linked external domain IDs.

### OpportunityApplication

Represents a subject's formal response to an opportunity. It records applicant subject, contextual capacity/role, submitted answers, evidence references, requirement-version snapshot, status, withdrawal and decision history. It is not a contract, partner admission or investment commitment.

### ExpressionOfInterest

A lighter-weight signal of interest before a formal application. It must support withdrawal, privacy controls, source attribution and conversion to an application without duplicating or losing history.

### OpportunityInvitation

A targeted invitation to a subject or organization. It records inviter authority, recipient, invitation scope, expiry, response and revocation. It does not grant access beyond the invitation's explicit scope.

### EvaluationRecord

A versioned evaluation of an application or opportunity against declared criteria. It records criterion versions, evaluator, evidence references, scores/qualitative findings, conflicts of interest, rationale and decision recommendation. Avoid opaque scores as the sole decision basis.

### OpportunityConversion

A durable handoff record from Opportunity to an owning downstream capability (initially Deal, potentially Venture, Partnership, Project or Marketplace reference). It records source opportunity/version, selected participants, target type, idempotency key, request/response references, status and reconciliation data. It does not own the target aggregate.

## 2. Opportunity types

Do not hardcode every industry or akad into one enum. Use a stable extensible type registry and structured requirement schemas.

Initial type families:
- Capital seeking / investment interest.
- Co-founder or operating partner search.
- Business collaboration / joint venture.
- Expertise, advisor or specialist contribution.
- Asset, equipment or premises contribution.
- Supplier, buyer, distributor or channel partnership.
- Business acquisition, succession or spin-out.
- Community and social-impact undertaking.
- Project sponsorship or delivery partnership.

Types may define additional fields and workflows. They must not redefine ownership of Deal, Partnership, Contract, Venture, Finance, Project or Marketplace.

## 3. Lifecycle

Suggested configurable lifecycle:

Draft → SubmittedForReview → ApprovedForPublication → Published → ReceivingInterest → Screening → Shortlisted → ReferredToDeal / Converted / Fulfilled / Withdrawn / Rejected / Expired / Closed.

Lifecycle rules:
- Publication approval is separate from creation.
- Pausing publication does not delete the opportunity or applications.
- Requirements changes create a new version and effective date.
- Existing applications retain the criteria snapshot against which they were submitted; material changes require explicit re-consent or re-evaluation.
- Rejection and withdrawal are terminal for that application instance but do not prevent a new application if policy permits.
- Opportunity closure requires a reason and disposition of active applications.
- Conversion may happen for only selected participants; remaining applications receive explicit outcomes.
- A conversion failure remains recoverable and must not create duplicate downstream records.

## 4. Participation and role semantics

Support contextual capacities such as:
- Capital provider / prospective investor.
- Founder / co-founder.
- Business operator.
- Managing or specialist partner.
- Advisor / mentor.
- Supplier / buyer / distributor.
- Asset or expertise contributor.
- Sponsor / community participant.

These are declared opportunity participation capacities, not global identity roles or proof of funds, qualifications, authority or legal status. Verify claims through Preneur/Identity evidence and appropriate workflows.

A person may apply to one opportunity as an investor and another as an operator. Authorization is evaluated for the specific tenant, opportunity, action and context.

## 5. Privacy and publication

Support visibility modes such as public, network, invite-only, tenant/private, confidential and unlisted, subject to security policy. Sensitive fields must have field-level disclosure rules; do not expose exact capital capacity, personal contact details, identity documents or confidential business plans in public discovery projections.

Discovery projections are non-authoritative and must be rechecked against source state and authorization before detail access or action.

## 6. Sharia-aware but neutral

Opportunity may describe a desired arrangement or policy profile (for example, seeking a Mudharabah or Musyarakah discussion), but it must not decide validity, calculate profit shares, guarantee compliance or encode a fixed school-specific interpretation.

Store:
- Requested arrangement descriptors.
- Applicable Sharia policy-profile reference and version, if supplied.
- Review status and evidence references from the authorized Sharia/Governance capability.
- Clear disclaimers and disclosure approvals where required.

Do not treat "interest-free", "profit-sharing", or an akad label as proof that an opportunity is compliant. Final contractual terms belong to Deal/Contract/Syirkah and qualified review.

## 7. Retention and history

Opportunity, applications, decisions, evaluations and conversion records have separate retention and visibility policies. Archive and anonymize only where lawful and where shared contractual, dispute, audit or regulatory evidence is not required. Preserve event and decision provenance.
