# Opportunity Domain Boundaries

## 1. Purpose

Opportunity represents a structured proposal or opening for a future business outcome. It may seek capital, co-founders, operating partners, specialist expertise, suppliers, customers, project participants, advisors, assets, distribution channels or another defined contribution.

An opportunity is not necessarily an investment offer, security, product listing, job vacancy, project or deal. Its type and intended outcome must be explicit.

## 2. Ownership matrix

| Concern | Owner | Opportunity relationship |
|---|---|---|
| Person and organization identity | Identity | References stable subject IDs |
| Professional, investor and advisor profiles | Preneur | Reads authorized profile projections |
| Social graph, posts, feeds, comments and communities | Social | May link to an opportunity; does not own it |
| Business opportunity lifecycle | Opportunity | Canonical owner |
| Commercial product/service listings and storefronts | Commerce / Marketplace | Opportunity may reference a commercial offering |
| Deal room, negotiation, due diligence and deal terms | Deal | Receives an explicit conversion/handoff |
| Multi-party partnership relationship | Partnership | Receives accepted participant/party references when formed |
| Business undertaking lifecycle | Venture | May be created or linked after an approved handoff |
| Legal agreement and obligations | Contract | May be created downstream |
| Money, investment execution, payment, custody and accounting | Finance | Opportunity stores requirements and external references only |
| Project plan, work breakdown and execution | Project | May receive a project handoff |
| Authorization, credentials and access decisions | Security | Enforces access; Opportunity supplies resource context |
| Tenant lifecycle and tenant context | Numou Core | Supplies trusted tenant context |
| Sharia policy and review | Sharia / Governance owner as cataloged | Opportunity can carry policy profile references and review evidence; no embedded rulings |

## 3. Marketplace boundary

Numou Marketplace is a transactional marketplace capability: storefronts, seller listings for canonical offerings, discovery projections, carts, checkout coordination and seller-scoped orders.

Numou Opportunity is a business formation and participation pipeline: opportunity briefs, requirements, eligibility, applications, expressions of interest, screening, evaluation, shortlisting and handoff.

A business opportunity may be discoverable in Preneur without being a sellable product. Marketplace may expose a product/service listing that is relevant to an opportunity, but the two capabilities must not share aggregate ownership or conflate checkout with opportunity application.

If Marketplace currently contains generic "demand, matching, offer orchestration" language or code, audit it before moving or duplicating anything. Retain transactional commerce invariants in Marketplace; assign business-formation opportunity invariants to Opportunity. Record migration decisions in the Numou capability matrix.

## 4. Customer CRM boundary

Customer/CRM may own customer leads, sales pipeline, customer interactions, segmentation and customer 360. Opportunity must not become a duplicate CRM lead/opportunity pipeline.

Use Opportunity when the subject is a multi-party business undertaking or a structured opening to form a business relationship. Use CRM when the subject is acquiring or managing a customer relationship or selling to a customer. If a customer lead becomes a business partnership opportunity, create an explicit handoff with provenance rather than reusing one aggregate across domains.

## 5. Non-ownership and safeguards

- No custody of funds, capital commitments or investment execution.
- No guarantee of returns, valuation or funding availability.
- No legal or Sharia determination; policy references and qualified review remain external.
- No automatic disclosure of sensitive investor capacity, identity evidence, business plans or due-diligence material.
- No authority implied by a profile role, connection, application or shortlist status.
- No duplicate user/organization master, permission engine, social network, deal room or contract engine.

## 6. Core invariants

1. Every opportunity is tenant-scoped and has a stable identity.
2. Every externally visible opportunity has an explicit owner, publication approval, visibility policy and valid lifecycle state.
3. Applications and expressions of interest are separate records with independent identity, status and decision history.
4. One subject may have multiple contextual roles; each application records the capacity in which the subject applies.
5. Requirements and eligibility criteria are versioned; applications are evaluated against the version that applied when submitted, unless an explicit re-evaluation is recorded.
6. Screening and selection decisions carry actor, timestamp, rationale, evidence references and policy version where relevant.
7. Conversion/handoff is explicit, idempotent and traceable; source opportunity history remains preserved.
8. Withdrawal, rejection, expiry, pause and closure do not erase historical records.
