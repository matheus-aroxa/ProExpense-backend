# Tasks

## 1. Email sending

- [x] 1.1 Add `EmailMessage`, `EmailSender` and `LogEmailSender`, with `app.mail.*` properties and `log` as default; verify a unit test sees the message logged
- [x] 1.2 Add `BrevoEmailSender` using `RestClient` with timeouts and error logging; verify with `MockRestServiceServer` tests for the request URL, header and body, and for an error response that logs no key or code
- [x] 1.3 Validate provider settings at startup; verify tests for unknown provider and for `brevo` without key or sender
- [x] 1.4 Add the mail variables to `.env.example`, `docker-compose.yaml`, `application.yaml` and the README, including how to add a provider; verify `docker compose config` shows them

## 2. Verification backend

- [x] 2.1 Add the `V4` migration, `email_verification` entity and repository; verify the app starts against a copy of the current schema with `ddl-auto: validate` and existing users are verified
- [x] 2.2 Add a verification service (code generation, hashing, expiry, attempts, sending limits, email text) with an injectable `Clock`; verify unit tests cover every scenario of "Code validity" and "Sending limits" and a send failure
- [x] 2.3 Change `signUp` (unverified user, replace pending registration, send code) and `signIn` (403 when unverified); verify tests for the changed `user-auth` scenarios
- [x] 2.4 Add `verify-email` and `resend-verification` endpoints, request DTOs and OpenAPI docs; verify web tests for status codes and bodies in the `email-verification` spec
- [x] 2.5 Hide unverified users in `UserService` and `AccountService`; verify tests for list, fetch, account creation and add member
- [x] 2.6 Update the README's description of sign-up; verify `./mvnw test` passes with the database running

## 3. Frontend

- [x] 3.1 Add `verifyEmail` and `resendVerification` to the API service, an in-memory pending-email service, and a session method that accepts the tokens; verify `npm run build` passes
- [x] 3.2 Add the lazy `/verify-email` route and screen (code field with `autocomplete="one-time-code"`, errors, resend with 60 s countdown, redirect to sign-in without a pending email), following `frontend/.claude/CLAUDE.md`; verify with component tests via `npm test`
- [x] 3.3 Route sign-up and unverified sign-in to the screen, requesting a resend in the sign-in case; verify with component tests

## 4. Integration

- [x] 4.1 With `EMAIL_PROVIDER=log` in Docker Compose, run sign-up, blocked sign-in, resend, verify and dashboard in the browser; verify each step behaves as specified
- [x] 4.2 With a real Brevo key and verified sender, sign up with a mailbox you control; verify the email arrives and the code works

## 5. Review feedback

- [x] 5.1 Match the sign-in, sign-up and code screens to the prototype; verify with screenshots at desktop and phone sizes
- [x] 5.2 Clear the digits after a refused code and correct the resend message; verify with component tests
- [x] 5.3 Send the verification email with the supplied HTML template; verify with unit tests and a rendered screenshot
