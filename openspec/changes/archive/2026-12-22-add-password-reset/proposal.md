# Proposal

## Why

A user who forgets their password has no way back into their account: sign-in only accepts the current password, and the "Forgot password?" link on the sign-in screen is a placeholder. Email ownership is already proven by the verification-code flow, so it can be reused to let users recover access themselves.

## What Changes

- Add a public endpoint that takes an email and, for a verified user, sends a 6-digit reset code to that address. It always answers 204, so it does not reveal which emails are registered.
- Add a public endpoint that takes an email and a code and answers 204 when the code is the current one, without using it up, so the web app can refuse a wrong code before asking for a password.
- Add a public endpoint that takes the email, the code and a new password, and replaces the password when the code is right.
- Apply the same code lifetime, attempt limit and sending limits as email verification.
- Apply the sign-up password rules to the new password. No check against previous passwords (out of scope by request).
- After a reset, end every existing session of the user by deleting their refresh tokens. The user then signs in with the new password; the reset does not sign them in.
- Add a reset email with its own subject and wording, sent through the existing email provider.
- Web app, following the prototype in `ProExpense login - Sign in and access.html`: the "Forgot password?" link opens a flow of four screens: email, 6-digit code, new password with confirmation, and a "Password changed" screen that leads to sign-in.
- Web app: the sign-up form gets a "Confirm password" field, checked in the browser, so a mistyped password is caught before the account is created. The sign-up API does not change.

## Capabilities

### New Capabilities
- `password-reset`: requesting a reset code by email, checking the code, choosing a new password with it, code validity and sending limits, and the effect on existing sessions, including the web screens.

### Modified Capabilities
- `user-auth`: adds a requirement for the web sign-up form to ask for the password twice. Existing requirements do not change. `email-verification` and `transactional-email` are reused, not changed, and the endpoints sit under /api/v1/auth, already public in `api-security`.

## Impact

- Backend: three endpoints in `AuthController` (and its docs interface), new service, entity, repository and Flyway migration `V5` for the pending reset code, new email template, new tests.
- Frontend: new forgot-password screens (email, code, new password, done), new API calls, the existing "Forgot password?" button wired to it, and a confirm field on the sign-up form.
- No new dependency and no new configuration.
