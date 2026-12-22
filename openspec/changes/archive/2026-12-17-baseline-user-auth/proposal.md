# Proposal

## Why

The project has no specs. The authentication behavior (sign-up, sign-in, JWT access tokens, refresh tokens, logout) is already implemented and in use, but it is documented only in code. This change records that behavior as-is, as the first baseline spec, so later changes can be written as deltas against it.

## What Changes

- Add a baseline spec for `user-auth` that describes the behavior of the code today, not intended behavior.
- Record known deviations from good practice as known issues in `design.md`. They are not written as requirements.
- No application code, API contract, or database change. Nothing is implemented by this change.

## Capabilities

### New Capabilities
- `user-auth`: Sign-up, sign-in, access token (JWT) issuing and validation, refresh token lifecycle, and logout.

### Modified Capabilities
<!-- None: there are no existing specs. -->

## Impact

- Documentation only: adds `openspec/specs/user-auth/spec.md` once archived.
- Code the spec describes, unchanged: `AuthController`, `AuthService`, `JwtUtil`, `AuthTokenFilter`, `CustomUserDetailsService`, `GlobalExceptionHandler`, `SignUpRequest`/`SignInRequest`/`RefreshTokenRequest`, migrations V2 and V3.
- Follow-up baselines are planned for `accounts`, `categories`, `cards`, `expenses`, `expense-installments` and `api-security`, each as a separate change.
