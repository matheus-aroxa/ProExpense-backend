# Tasks

## 1. Validate the baseline

- [x] 1.1 Run `openspec validate baseline-user-auth --strict` and verify it reports no errors or warnings

## 2. Check unverified claims

- [x] 2.1 Start the app, call a protected endpoint with no token, and record the status code (KI-8). Verify design.md KI-8 states the observed code and no longer says "unverified"
- [x] 2.2 Sign up with the padded email `" a@b.com "` and record whether it is accepted (KI-6). Verify design.md KI-6 states the observed result

## Workflow follow-up

- Archive the change once 1.1 to 2.2 are done, so `openspec/specs/user-auth/spec.md` is created.
- Next baseline: `accounts`, then `categories`, `cards`, `expenses`, `expense-installments`, `api-security`.
