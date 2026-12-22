# Proposal

## Why

Anyone can sign up with an email address they don't own and use the account immediately. New users need to prove they control the address before they get access.

## What Changes

- Sign-up creates an unverified user and emails a 6-digit code.
- New public endpoints to verify the code and to resend it. A successful verification signs the user in.
- **BREAKING**: sign-in is refused (403) until the email is verified, so clients can no longer sign in right after sign-up.
- Signing up again with a still-unverified email replaces the pending registration instead of answering 409.
- Unverified users are not listed and can't own or join accounts.
- Users that already exist are treated as verified.
- Frontend: a code-entry screen that sign-up and unverified sign-in lead to.
- Email is sent through an internal, provider-neutral interface. The first provider is Brevo, through its REST API. A "log" provider covers local development.

Out of scope: password reset, changing a user's email, IP-based rate limiting, bounce or delivery webhooks, cleanup of abandoned unverified users.

## Capabilities

### New Capabilities
- `email-verification`: proving ownership of an email address with a one-time code, and what unverified users can't do.
- `transactional-email`: how the system sends email, and how the provider is chosen and configured.

### Modified Capabilities
- `user-auth`: sign-up, unique email, sign-in and refresh token issuing change to account for verification.

## Impact

- API: `POST /api/v1/auth/verify-email`, `POST /api/v1/auth/resend-verification`; changed behavior of `signup` and `signin`; `GET /api/v1/users` omits unverified users.
- Database: Flyway `V4` adds a verified flag to `users` and a table for pending codes.
- Backend: `AuthService`, `UserService`, `AccountService`, new email package.
- Frontend: auth page, new verify page, session and API services, routes.
- Configuration: `.env.example`, `docker-compose.yaml`, `README.md`, and the deployed environment (provider, API key, sender).
- External: a Brevo account with a verified sender.
