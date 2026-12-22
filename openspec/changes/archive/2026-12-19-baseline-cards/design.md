# Design

## Context

This change documents existing behavior and implements nothing. The `cards` spec describes what the code does today. It is not a statement of what it should do. See proposal.md for why.

Current shape of the system:
- A card belongs to an account and has an owner user, a payment method (CREDIT, DEBIT or BOTH), an optional limit and an active flag.
- Every expense references a card. The rules on using a card in an expense live in the `expenses` baseline.

## Goals / Non-Goals

**Goals:**
- Give later changes a baseline to write deltas against.
- Keep every known deviation visible, in one place, with an identifier that later changes can cite.


**Non-Goals:**
- Fixing any known issue below. Each fix is its own change with a delta spec.

## Decisions

- **Spec as-is, issues recorded here.** The spec describes the code's actual behavior. Known deviations are not written as requirements, so spec and code agree. They are listed below and not in the spec because the spec-driven schema has no known-issues section.
- **Spec avoids implementation names.** Class names, libraries and table layout live in this document, not in the spec.


## Verification

On 2026-12-17 the scenarios were run by hand against a local copy of the app on a throwaway database. Scenarios that were not run, because they were derived from reading the code only:

- Card list by account for an unknown account was not run.
- Registration by a user who is a deactivated member was not run, only a non-member.

## Known Issues

Observed on 2026-12-17. Each one is current behavior that a future change may want to alter.

| ID | Issue | Evidence |
|----|-------|----------|
| KI-1 | The owner of a new card comes from the request body and must only be an active member, not the caller. A user can register a card owned by another member. | Verified |
| KI-2 | Updating and reading cards check no membership. A user who is not a member deactivated a card. | Verified |
| KI-3 | The limit is stored and returned but never compared with the expenses on the card. | From code, not run |
| KI-4 | An account id that does not exist gives 403 on registration, not 404. | Verified |
| KI-5 | The card's owner does not restrict who can use it. An expense was moved to a card owned by another user. | Verified |
| KI-6 | Deactivating a card keeps its expenses. New expenses on it are rejected with "Card is inactive". | Verified |
| KI-7 | Card names are not unique, even in the same account. | Verified |
| KI-8 | There is no delete, and a card cannot be moved to another account or owner. | From code, not run |

## Risks / Trade-offs

- [Spec drifts from code over time] → Archive this change, then use delta specs for every behavior change so the spec stays the source of truth.
- [Scenarios untested by automation] → There are no automated tests beyond `contextLoads`. A later change can add tests per scenario.
- [A reader mistakes the spec for approval of the issues] → The known issues live in this document and are cited by id. Keep this change in the archive.

