# Design

## Context

This change documents existing behavior and implements nothing. The `accounts` spec describes what the code does today. It is not a statement of what it should do. See proposal.md for why.

Current shape of the system:
- An account has a name and an owner. Its members are rows linking a user to the account, each with an active flag. The pair (account, user) is unique.
- "Access" to an account means an active membership. The card and expense features call the access check before registering anything.
- All endpoints are under `/api/v1/accounts` and need an authenticated caller (see the `api-security` baseline).

## Goals / Non-Goals

**Goals:**
- Give later changes a baseline to write deltas against.
- Keep every known deviation visible, in one place, with an identifier that later changes can cite.


**Non-Goals:**
- Fixing any known issue below. Each fix is its own change with a delta spec.

## Decisions

- **Spec as-is, issues recorded here.** The spec describes the code's actual behavior. Known deviations are not written as requirements, so spec and code agree. They are listed below and not in the spec because the spec-driven schema has no known-issues section.
- **Spec avoids implementation names.** Class names, libraries and table layout live in this document, not in the spec.
- **Access means active membership.** The spec calls a deactivated member "deactivated" and keeps access (active) distinct from membership (any).

## Verification

On 2026-12-17 the scenarios were run by hand against a local copy of the app on a throwaway database. Scenarios that were not run, because they were derived from reading the code only:

- Listing active members of an unknown account returns 404 (the other not-found cases were run).
- Activating a member of an unknown account was not run.

## Known Issues

Observed on 2026-12-17. Each one is current behavior that a future change may want to alter.

| ID | Issue | Evidence |
|----|-------|----------|
| KI-1 | The caller's identity is never used. The owner of a new account comes from the request body, so any authenticated user can create an account owned by another user. | Verified |
| KI-2 | The membership endpoints have no authorization. A user who is not a member of an account added another user to it and deactivated that user. | Verified |
| KI-3 | The read endpoints (active members, access check, accounts of a user) answer for any account or user id, whoever asks. | Verified |
| KI-4 | Account creation returns 200 and no Location header. Other create endpoints return 201. | Verified |
| KI-5 | A deactivated member cannot be added again (409) and can only be activated. They still see the account in their account list. | Verified |
| KI-6 | There is no way to remove a member, rename or delete an account, or transfer ownership. | From code, not run |
| KI-7 | Account names are not unique, even for the same owner. | Verified |
| KI-8 | An access-check for ids that do not exist answers hasAccess false and not 404, so callers cannot tell a missing account from a denied one. | From code, not run |

## Risks / Trade-offs

- [Spec drifts from code over time] → Archive this change, then use delta specs for every behavior change so the spec stays the source of truth.
- [Scenarios untested by automation] → There are no automated tests beyond `contextLoads`. A later change can add tests per scenario.
- [A reader mistakes the spec for approval of the issues] → The known issues live in this document and are cited by id. Keep this change in the archive.

