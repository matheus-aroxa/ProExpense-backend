# Design

## Context

Email verification (`EmailVerificationService`, table `email_verification`, `VerificationEmail`) already issues hashed 6-digit codes with a 15-minute lifetime, 5 attempts, a 60-second cooldown and 5 sends per 24 hours, and survives provider failure by undoing the stored code. `/api/v1/auth/**` is already public. Refresh tokens are rows in `refresh_token`, and access tokens are short-lived JWTs that cannot be revoked. See proposal.md for motivation.

## Goals / Non-Goals

**Goals:**
- Reuse the proven code mechanics for a reset without changing verification behavior.
- Not reveal whether an email is registered or verified.

**Non-Goals:**
- Password history checks (excluded by request).
- A server-side confirmation field or a changed sign-up API.
- Revoking already issued access tokens; they expire on their own.
- Email notification that the password changed.
- Rate limiting by IP.

## Decisions

- **Separate `password_reset` table and `PasswordResetService`**, with the same columns as `email_verification` (migration `V5`, RLS enabled like V4). A user can be verified and resetting at the same time, and the two flows must not replace each other's code or share limits. Alternative: add a `purpose` column to `email_verification` and one generic service. Rejected: it needs a primary key change, a migration of live data and edits to a tested flow, for little saved code.
- **Duplicate the code mechanics instead of extracting a shared base now.** The logic is about 100 lines and tightly bound to its repository. Extracting a shared helper is a later cleanup once both flows are stable.
- **Same constants as verification** (15 min, 5 attempts, 60 s, 5 per 24 h), declared in the new service so they can differ later.
- **`POST /api/v1/auth/forgot-password` (`{email}`) → 204 always**, **`POST /api/v1/auth/verify-reset-code` (`{email, code}`) → 204**, and **`POST /api/v1/auth/reset-password` (`{email, code, newPassword}`) → 204.** Unknown, unverified and wrong-code cases look the same (400 "Invalid or expired reset code" on check and reset, 204 on request). Only verified users get a code.
- **A non-consuming code check, because the prototype has a separate code screen.** The prototype asks for the code before the password and refuses a wrong code on that screen. `verify-reset-code` claims an attempt like the reset does (same atomic `claimAttempt`, so checking is not a way around the 5-attempt cap) but leaves the code in place. The reset sends the code again and checks it again; the server never trusts that an earlier check happened. Alternative: issue a short-lived reset token after the check. Rejected: it adds a second secret and its storage for the same guarantee.
- **New password validated with the sign-up rules.** Validation runs before the code is claimed, so a weak password does not burn an attempt. The pattern and size annotations are shared through one constant or a small custom annotation rather than copied a third time.
- **Reset in one transaction:** consume the code, update the password hash and delete the user's refresh tokens together, so a partial failure leaves the old password and the code intact.
- **No automatic sign-in.** Unlike verification, a reset does not return tokens; the user signs in again. It keeps the reset endpoint from being a second way to obtain a session.
- **Email wording in a new `PasswordResetEmail` component** using the same HTML template with a different subject, heading and intro, so the layout is shared. The template already uses placeholders for these.
- **Frontend:** one `forgot-password` page with four steps (email, code, new password, done) held in a signal, built from the prototype's markup and wording (reusing `AuthShell`, the six-box code input of the verify-email page and the existing field styles). The email and checked code live in memory only (like `PendingVerification`), and reload goes back to step one. If the final reset reports an invalid code, the page returns to the code step.
- **Sign-up confirmation is browser-only.** A "Confirm password" field is added to the sign-up mode of the auth page, compared with the password before any request, with the same message and styling as the reset's confirmation. The sign-up request body and endpoint stay as they are: the field exists to catch typing mistakes, and a client that skips it gains nothing. The "Forgot password?" button routes to `/forgot-password`, guarded to signed-out users.

## Risks / Trade-offs

- [Code guessing: 1,000,000 codes, 5 attempts] → Attempt cap per code, plus 5 sends per day, keeps the guess chance low.
- [Someone can trigger reset emails to a victim] → The 60-second and 5-per-day limits bound the spam; the email says to ignore it.
- [Email enumeration through timing or limit behavior] → Same 204 response; sending work happens only for verified users, so a small timing difference remains and is accepted.
- [Issued access tokens stay valid until they expire after a reset] → Accepted; lifetime is short and refresh tokens are revoked.
- [The code check lets someone test codes without changing the password] → It uses the same 5-attempt cap as the reset, so it gives no extra guesses.
- [Duplicated code mechanics drift between the two services] → Tests for both flows cover the same limits.

## Migration Plan

Deploy the backend with migration `V5` (creates an empty table; no change to existing data), then the frontend. Rollback: redeploy the previous version; the unused table is harmless.
