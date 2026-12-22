# Tasks

## 1. Backend: storage and email

- [x] 1.1 Add Flyway `V5__add_password_reset.sql` creating `password_reset` like `email_verification` (RLS enabled), plus the `PasswordReset` entity and repository (`findForUpdate`, `claimAttempt`, `consume`); verify the app starts with `ddl-auto: validate` against the migrated schema.
- [x] 1.2 Add `PasswordResetEmail` and a reset wording for the HTML/text template (subject "Your ProExpense password reset code", no user name, no code in logs); verify with a unit test like `VerificationEmailTests`.

## 2. Backend: service and endpoints

- [x] 2.1 Add `PasswordResetService.sendCode` with the 60-second and 5-per-24-hours limits and undo on provider failure; verify with tests for the limits and for a failed send.
- [x] 2.2 Add `PasswordResetService.check` (claims an attempt, validates code and expiry, leaves the code in place) and `PasswordResetService.reset` validating code, expiry and attempts, then consuming the code, updating the password hash and deleting the user's refresh tokens in one transaction; verify with tests for a correct code, a wrong, replaced and expired code, exhausted attempts, a reused password succeeding, and `check` leaving the code usable while counting toward the 5 attempts.
- [x] 2.3 Add `ForgotPasswordRequest`, `VerifyResetCodeRequest` and `ResetPasswordRequest` (new password under the sign-up rules, shared with `SignUpRequest`), the `AuthService` methods, the `/forgot-password`, `/verify-reset-code` and `/reset-password` endpoints and their OpenAPI docs; verify with `PasswordResetFlowTests` (modeled on `EmailVerificationFlowTests`) covering every scenario of `specs/password-reset/spec.md`, including unknown and unverified emails and old refresh tokens answering 401.
- [x] 2.4 Run the full backend test suite and confirm the existing verification and sign-up tests still pass.

## 3. Frontend

- [x] 3.1 Add `forgotPassword`, `verifyResetCode` and `resetPassword` calls to `api.service.ts` and their types; verify with the service's spec.
- [x] 3.2 Add the `forgot-password` page following the prototype (email, six-box code, new password with confirmation, "Password changed"), with the resend cooldown, the prototype's error and status messages, and a route guarded to signed-out users; verify with a component spec for each scenario under "Forgot password screens" in `specs/password-reset/spec.md`.
- [x] 3.3 Replace the not-ready handler on the "Forgot password?" button in the auth page with navigation to the new page; verify with the updated `auth.spec.ts`.
- [x] 3.4 Add the "Confirm password" field to the sign-up mode of the auth page (match check and empty check before any request, hidden on sign-in, same message as the reset); verify with `auth.spec.ts` covering each scenario of `specs/user-auth/spec.md`.

## 4. Integration

- [ ] 4.1 Run the app end to end (request code from the log, reset, old refresh token rejected, sign in with the new password) and run `openspec validate add-password-reset --strict`, then compare the built screens with the prototype on desktop and phone widths.

## Workflow follow-up

- Archive the change after review so `password-reset` joins the main specs.
