# Design

## Context

This change documents existing behavior and implements nothing. The `api-security` spec describes what the code does today. It is not a statement of what it should do. See proposal.md for why.

Current shape of the system:
- One security filter chain: stateless, no CSRF, no CORS, a bearer-token filter before the standard login filter, and a public list of routes. Everything else requires authentication.
- Errors are produced by the framework's problem-detail support plus a handler for validation, unreadable bodies and authentication failures.
- How tokens are issued and refreshed is in the `user-auth` baseline.

## Goals / Non-Goals

**Goals:**
- Give later changes a baseline to write deltas against.
- Keep every known deviation visible, in one place, with an identifier that later changes can cite.


**Non-Goals:**
- Fixing any known issue below. Each fix is its own change with a delta spec.

## Decisions

- **Spec as-is, issues recorded here.** The spec describes the code's actual behavior. Known deviations are not written as requirements, so spec and code agree. They are listed below and not in the spec because the spec-driven schema has no known-issues section.
- **Spec avoids implementation names.** Class names, libraries and table layout live in this document, not in the spec.
- **Status 403 is written into this spec.** The `user-auth` baseline left the code for unauthenticated requests out. Here it is verified, so it is stated.
- **Overlap with `user-auth` is accepted.** The public-endpoint list appears in both specs. Removing one is left to a later change.

## Verification

On 2026-12-17 the scenarios were run by hand against a local copy of the app on a throwaway database. Scenarios that were not run, because they were derived from reading the code only:

- The sign-in with an invalid token was run. Revoked or deleted users' tokens were not.
- CSRF behavior was not run.

## Known Issues

Observed on 2026-12-17. Each one is current behavior that a future change may want to alter.

| ID | Issue | Evidence |
|----|-------|----------|
| KI-1 | An unauthenticated request gets 403, not 401. No authentication entry point is configured. Clients can't tell "log in" from "not allowed". | Verified |
| KI-2 | The identity in the token is loaded for each request but never used by the controllers. Resource ownership is taken from request bodies. See the known issues of `accounts`, `cards` and `expenses`. | Verified |
| KI-3 | There is no per-resource authorization: any authenticated user can read, update and delete data of any account, and can list all users with their emails. | Verified |
| KI-4 | The API documentation and its UI are public, and the application logs a warning at startup suggesting to disable them in production. | Verified |
| KI-5 | No CORS headers are sent and preflight requests get 403, so a browser app on another origin cannot call the API directly. It must be served from the same origin or through a proxy. | Verified |
| KI-6 | CSRF protection is off. This is usual for a bearer-token API, but it relies on the token never being sent as a cookie. | From code, not run |
| KI-7 | There is no rate limiting or lockout on sign-in. | From code, not run |
| KI-8 | Failures while reading the token are caught and logged, and the request then continues as unauthenticated. A token for a user who no longer exists is treated the same way. | From code, not run |
| KI-9 | The user-auth baseline has a similar requirement about public endpoints. The two overlap, and a later change could keep only one. | n/a |

## Risks / Trade-offs

- [Spec drifts from code over time] → Archive this change, then use delta specs for every behavior change so the spec stays the source of truth.
- [Scenarios untested by automation] → There are no automated tests beyond `contextLoads`. A later change can add tests per scenario.
- [A reader mistakes the spec for approval of the issues] → The known issues live in this document and are cited by id. Keep this change in the archive.

