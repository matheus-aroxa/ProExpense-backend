# Design

## Context

This change documents existing behavior and implements nothing. The `expenses` spec describes what the code does today. It is not a statement of what it should do. See proposal.md for why.

Current shape of the system:
- An expense belongs to an account, an owner user and a card, and optionally a category. It has an amount with two decimals, a payment method (CREDIT or DEBIT) and a date.
- An installment purchase is stored as several expense rows. That behavior is in the `expense-installments` baseline. The rules here apply to each row.
- The card and category rules refer to the `cards` and `categories` baselines.

## Goals / Non-Goals

**Goals:**
- Give later changes a baseline to write deltas against.
- Keep every known deviation visible, in one place, with an identifier that later changes can cite.


**Non-Goals:**
- Fixing any known issue below. Each fix is its own change with a delta spec.

## Decisions

- **Spec as-is, issues recorded here.** The spec describes the code's actual behavior. Known deviations are not written as requirements, so spec and code agree. They are listed below and not in the spec because the spec-driven schema has no known-issues section.
- **Spec avoids implementation names.** Class names, libraries and table layout live in this document, not in the spec.
- **Installments are a separate spec.** The registration scenarios here cover only expenses that are not in installments. Fields that only matter for installments are described in `expense-installments`.

## Verification

On 2026-12-17 the scenarios were run by hand against a local copy of the app on a throwaway database. Scenarios that were not run, because they were derived from reading the code only:

- A card or category from another account was not run. An unknown id was.
- The 400 before 403 ordering was not run.
- Updating to an inactive card, and updating while the current card is inactive, were not run.
- Registering with an owner who does not exist was not run.

## Known Issues

Observed on 2026-12-17. Each one is current behavior that a future change may want to alter.

| ID | Issue | Evidence |
|----|-------|----------|
| KI-1 | The owner of a new expense comes from the request body and is checked for membership, but it need not be the caller. A user can register expenses for another member. | Verified |
| KI-2 | Reading, updating and deleting an expense check no membership. A user who is not a member read, updated and deleted expenses of an account. | Verified |
| KI-3 | Listing expenses returns every expense of every account to any authenticated user. There is no filter, paging or sort. | Verified |
| KI-4 | Updating an expense without a category id clears its category. | Verified |
| KI-5 | An update keeps the current card and category even if they have since been deactivated. Only a different card or category is checked for being active. | From code, not run |
| KI-6 | When an installment plan and a non-credit payment method are combined, the 400 for it is returned before the membership check, so a non-member sees 400 and not 403. | From code, not run |
| KI-7 | A card or category from another account is reported as 400 "not found in the account", not 403 or 404. | From code, not run |
| KI-8 | An update can move an expense to any active card of the account, including a card owned by someone else. | Verified |

## Risks / Trade-offs

- [Spec drifts from code over time] → Archive this change, then use delta specs for every behavior change so the spec stays the source of truth.
- [Scenarios untested by automation] → There are no automated tests beyond `contextLoads`. A later change can add tests per scenario.
- [A reader mistakes the spec for approval of the issues] → The known issues live in this document and are cited by id. Keep this change in the archive.

