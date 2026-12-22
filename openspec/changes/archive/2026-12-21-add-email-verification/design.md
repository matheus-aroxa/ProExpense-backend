# Design

## Context

`AuthService.signUp` saves a user and the frontend (`pages/auth/auth.ts`) signs in right after. There is no mail code, no HTTP client, and `AuthService` is not transactional. The pool has 5 connections. The only backend test is `contextLoads`, which needs a running PostgreSQL. See proposal.md for motivation.

## Goals / Non-Goals

**Goals:**
- Changing email provider touches one new adapter class and configuration, nothing in the auth code.
- No plaintext codes at rest.

**Non-Goals:**
- A general notification system, queues, retries or an outbox.
- Automatic failover between providers.

## Decisions

### Provider-neutral port
An `EmailSender` interface takes an `EmailMessage` (recipient, subject, text body, HTML body). `BrevoEmailSender` and `LogEmailSender` implement it, selected by `app.mail.provider` with `@ConditionalOnProperty`. Subject and bodies are built in our code, not in Brevo templates, because template ids would tie us to Brevo. The HTML is `resources/email/verification-code.html`, supplied by the project owner; its logo is a fixed public URL in the template (the PNG in the public repo's `frontend/public`), since mail clients need a public image address.

### Brevo over REST, not SMTP
Chosen by the project owner. The adapter calls `POST https://api.brevo.com/v3/smtp/email` with the `api-key` header, using Spring's `RestClient` (static builder, no new dependency) with 5 s connect and 10 s read timeouts. No Brevo SDK. SMTP with `spring-boot-starter-mail` would make a provider change configuration-only, but depends on the host allowing outbound SMTP ports. An SMTP adapter can be added later behind the same interface.

### Data model
`V4` adds `users.email_verified BOOLEAN NOT NULL DEFAULT FALSE`, sets it to `TRUE` for existing rows, and creates `email_verification` (`user_id` PK and FK with cascade, `code_hash`, `expires_at`, `attempts`, `last_sent_at`, `window_started_at`, `sends_in_window`), with row level security like the other tables. One row per pending user, deleted on success. A separate table keeps short-lived state off `users`.

### Codes
6 digits from `SecureRandom`, stored with the existing `PasswordEncoder` (BCrypt). A plain fast hash of 6 digits is trivially reversible.

### Verify takes email and code
Chosen by the project owner over also requiring the password. Accepted risk: if someone signs up again with an email while its owner is verifying, the owner may enter the newer code and activate the other person's password. It is improbable and relies on the owner ignoring codes they did not ask for. Unknown and verified emails get the same error as a wrong code.

### Check verification after the password
Marking the Spring `UserDetails` as disabled would reject before the password check and reveal pending accounts to anyone. `AuthService.signIn` checks the flag after `authenticate` succeeds. Refresh needs no check: tokens are only issued to verified users.

### Transactions
Attempts are counted with a single conditional `UPDATE` committed on its own, so the error thrown for a wrong code does not roll the count back. The code is committed before the email is sent, and no database transaction stays open during the Brevo call. If sending fails, the send is un-counted.

### Frontend state
Only the email is held in memory (a signal in a service) between sign-up or sign-in and verification, never in the URL or `localStorage`.

## Risks / Trade-offs

- [Someone guesses a code and is signed in to a pending account] → The account is still empty; the attempt and sending limits allow 25 guesses a day.
- [Mass sign-ups with many addresses exhaust the Brevo quota] → Per-user limits don't stop this; IP rate limiting or a CAPTCHA is a follow-up.
- [Sending is synchronous, so a slow Brevo slows sign-up] → Short timeouts, no transaction held.
- [A silent send failure leaves the user waiting] → Logged, and the screen offers resend.
- [Running `log` in production delivers nothing and writes codes to logs] → Startup warning; the deploy step sets `brevo`.
- [Brevo rejects requests from an unrecognized IP or unverified sender] → Check both in the Brevo dashboard before release.
- [Abandoned unverified users accumulate] → Harmless: hidden and replaceable. Cleanup is out of scope.

## Migration Plan

1. In Brevo, verify the sender and create an API key.
2. Set `EMAIL_PROVIDER=brevo`, `BREVO_API_KEY`, `MAIL_FROM_ADDRESS`, `MAIL_FROM_NAME` on the backend host.
3. Deploy backend and frontend together. The old frontend would show "Email not verified" after sign-up with no way to enter the code.

Rollback: redeploy the previous version. It ignores the new column and table, and Flyway tolerates the newer applied `V4` by default. Users who sign up while rolled back get `email_verified = false`, so mark them verified before deploying again.
