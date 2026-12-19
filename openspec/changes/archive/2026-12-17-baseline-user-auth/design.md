# Design

## Context

This change documents existing behavior and implements nothing. The `user-auth` spec describes what the code does today. It is not a statement of what it should do. See proposal.md for why.

Current shape of the system:
- Sign-up and sign-in are public. Sign-in returns a stateless HS256 JWT (subject = email) plus a refresh token that is a random UUID persisted in the `refresh_token` table (`token` unique, `expiry_date`, `user_id` with `ON DELETE CASCADE`).
- Every request passes through a filter that validates the bearer JWT and loads the user by email. A request with an invalid token continues down the filter chain unauthenticated.
- Passwords are stored as BCrypt hashes.

## Goals / Non-Goals

**Goals:**
- Give later changes a baseline to write deltas against.
- Keep every known deviation visible, in one place, with an identifier that later changes can cite.

**Non-Goals:**
- Fixing any known issue below. Each fix is its own change with a delta spec.
- Specifying what the other endpoints do with the authenticated user. That belongs to the `api-security`, `accounts` and `expenses` baselines.

## Decisions

- **Spec as-is, issues recorded here.** The spec describes the code's actual behavior. Known deviations are not written as requirements, so spec and code agree. They are listed below and not in the spec because the spec-driven schema has no known-issues section and unknown sections might not survive validation or archive.
- **No status code for unauthenticated requests.** The spec says an invalid token is "treated as unauthenticated". It does not say 403, because that status comes from the framework default and looks accidental (see KI-8). A later change can decide whether it should be 401.
- **Spec avoids implementation names.** Class names, libraries and table layout live in this document, not in the spec.

## Known Issues

Observed in the code on 2026-12-17. Each one is current behavior that a future change may want to alter.

| ID | Issue | Where it comes from |
|----|-------|---------------------|
| KI-1 | A refresh token is never rotated or invalidated when used. Expired tokens stay in the table and nothing cleans them up. | `AuthService.refresh` |
| KI-2 | Every sign-in adds another refresh token and old ones stay valid. Logout revokes only the token sent. There is no "sign out everywhere". | `AuthService.signIn`, `signOut` |
| KI-3 | Sign-in doesn't apply the password policy, which only applies at sign-up. Probably intended, but implicit. | `SignInRequest` vs `SignUpRequest` |
| KI-4 | Users created by migration V2 have a placeholder email (`legacy-<id>@proexpense.invalid`) and an unusable password (`!`), so they can't sign in. | migration V2 |
| KI-5 | An access token stays valid after logout until it expires. There is no denylist. | stateless JWT |
| KI-6 | `@Email` validation runs on the raw input, before the email is trimmed. **Verified 2026-12-17:** a padded email like `" a@b.com "` is rejected with 400 "Email is invalid" on sign-up and sign-in. The trimming in the service never takes effect, only lowercasing does. | `SignUpRequest`, `SignInRequest`, `AuthService` |
| KI-7 | There are no automated tests beyond `contextLoads`. Every scenario in the spec comes from reading the code. | `src/test` |
| KI-8 | **Verified 2026-12-17:** an unauthenticated request, or one with a tampered token, to a protected endpoint returns 403 and not 401. No custom `AuthenticationEntryPoint` is configured. | `WebSecurityConfig` |
| KI-9 | Refresh tokens are stored in plaintext. Anyone who can read the table can use them. Row-level security is enabled on the table, but the migration defines no policies. | migration V3 |

Other facts a later change may want to know:
- Deleting a user cascades to their refresh tokens in the database. No endpoint deletes users, so the application can't trigger it.
- The `jwt.secret` and `jwt.expiration` keys in `application.yaml` are not what `JwtUtil` reads. It reads `JWT_SECRET` and `JWT_EXPIRATION_MS` from the environment directly. The values are the same, but the config keys are unused. The refresh token duration does use `jwt.refresh-token-duration-ms`.

## Risks / Trade-offs

- [Spec drifts from code over time] → Archive this change, then use delta specs for every behavior change so the spec stays the source of truth.
- [Scenarios untested (KI-7)] → The scenarios come from reading the code. On 2026-12-17 the sign-up, sign-in, refresh and logout scenarios were also run by hand against a local app and matched. The concurrent duplicate sign-up scenario was not run. A later change can add automated tests per scenario.
- [A reader mistakes the spec for approval of the issues] → The known issues live in this document and are cited by id. The archived spec has no mention of them, so keep this change in the archive.
