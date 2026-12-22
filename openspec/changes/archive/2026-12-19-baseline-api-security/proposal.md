# Proposal

## Why

The project has no spec for how the API as a whole is protected and how it reports errors. These behaviors cut across every feature, so they sit in their own spec and not in each baseline.

## What Changes

- Add a baseline spec for `api-security`: the default of requiring authentication, the public endpoints, session, CSRF and CORS behavior, the access model and the format of error responses.
- Record known deviations from good practice as known issues in `design.md`. They are not written as requirements.
- No application code, API contract, or database change. Nothing is implemented by this change.

## Capabilities

### New Capabilities
- `api-security`: Describes which endpoints need authentication, how the API treats cross-origin and session concerns, what authenticated users may do and how errors are reported, as implemented today.

### Modified Capabilities
<!-- None: this is a baseline. -->

## Impact

- Documentation only: adds `openspec/specs/api-security/spec.md` once archived.
- Code the spec describes, unchanged: `WebSecurityConfig`, `AuthTokenFilter`, `OpenApiConfig`, `GlobalExceptionHandler`, `PingController`.
