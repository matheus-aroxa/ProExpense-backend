# Design

## Context

This change documents existing behavior and implements nothing. The `categories` spec describes what the code does today. It is not a statement of what it should do. See proposal.md for why.

Current shape of the system:
- A category belongs to one account and has a name and an active flag. The database also has a unique constraint on (account, name).
- Expenses may reference a category. The rules for that live in the `expenses` baseline.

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

- Update of an unknown category and rename conflicts were run. The 404 on get-by-id of an unknown category was not run.
- Name uniqueness across different accounts was not run.

## Known Issues

Observed on 2026-12-17. Each one is current behavior that a future change may want to alter.

| ID | Issue | Evidence |
|----|-------|----------|
| KI-1 | Registering a category does not check that the caller belongs to the account. A user who is not a member created a category in an account. | Verified |
| KI-2 | Reading and updating categories also check no membership. | From code, not run |
| KI-3 | The name rule is applied in the application by comparing ignoring case, while the database constraint is case-sensitive. Two concurrent registrations of the same name can reach the constraint, which has no error handler and would probably produce a 500. | From code, not run |
| KI-4 | Names are not trimmed, so " Food" and "Food" are different categories. | From code, not run |
| KI-5 | Deactivating a category leaves existing expenses attached to it. | From code, not run |
| KI-6 | Listing categories for an account id that does not exist returns an empty list and not 404. | Verified |
| KI-7 | There is no delete, and a category cannot be moved to another account. | From code, not run |

## Risks / Trade-offs

- [Spec drifts from code over time] → Archive this change, then use delta specs for every behavior change so the spec stays the source of truth.
- [Scenarios untested by automation] → There are no automated tests beyond `contextLoads`. A later change can add tests per scenario.
- [A reader mistakes the spec for approval of the issues] → The known issues live in this document and are cited by id. Keep this change in the archive.

