# email-verification Specification

## Purpose

Describes how a new user proves ownership of their email address with a one-time code, and what stays unavailable until they do.

## Requirements

### Requirement: Verification code delivery
The system SHALL send a random 6-digit code to the user's email when a sign-up creates or replaces a pending registration, subject to the sending limits.

#### Scenario: Code after sign-up
- **WHEN** a client signs up with a new email
- **THEN** an email containing a 6-digit code is sent to the lowercased address

#### Scenario: Delivery fails
- **WHEN** the email cannot be sent during sign-up
- **THEN** sign-up still responds 201, and a resend is allowed immediately and the failed attempt does not count toward the limits

### Requirement: Email verification
The system SHALL verify a user given their email and current code, and SHALL respond 200 with the same token, type and refreshToken as a sign-in.

#### Scenario: Correct code
- **WHEN** a client sends the email and current unexpired code of an unverified user to the verify endpoint
- **THEN** the user becomes verified, the code stops working and the response signs the user in

#### Scenario: Unknown or already verified email
- **WHEN** a client sends an unknown or already verified email to the verify endpoint
- **THEN** the system responds 400 with the detail "Invalid or expired verification code" and issues no tokens

#### Scenario: Invalid input
- **WHEN** a client omits the email, or sends a code that is not exactly 6 digits
- **THEN** the system responds 400 with the errors grouped by field

### Requirement: Code validity
The system SHALL accept only the most recently sent code, for 15 minutes and for at most 5 wrong attempts.

#### Scenario: Wrong, replaced or expired code
- **WHEN** a client sends a wrong, replaced or expired code for an unverified user
- **THEN** the system responds 400 with the detail "Invalid or expired verification code"

#### Scenario: Attempts exhausted
- **WHEN** 5 wrong codes have been sent and the right code is sent next
- **THEN** the system responds 400 with the detail "Invalid or expired verification code"

### Requirement: Resending the code
The system SHALL offer a public resend endpoint that takes an email and always responds 204, whether or not a code was sent.

#### Scenario: Pending user
- **WHEN** a client requests a resend for an unverified user who is within the sending limits
- **THEN** a new code is sent and earlier codes stop working

#### Scenario: Unknown or verified email
- **WHEN** a client requests a resend for an unknown or already verified email
- **THEN** the system responds 204 and sends nothing

### Requirement: Sending limits
The system SHALL send at most one code per user every 60 seconds and at most 5 codes per user in 24 hours.

#### Scenario: Too soon
- **WHEN** a resend or repeated sign-up arrives less than 60 seconds after the last code was sent
- **THEN** no email is sent and the last code stays valid

#### Scenario: Daily limit
- **WHEN** 5 codes were sent to a user within the last 24 hours
- **THEN** further requests send nothing until the 24-hour window ends

### Requirement: Unverified users are unavailable
The system SHALL treat an unverified user as nonexistent when listing or fetching users and when creating accounts or adding members.

#### Scenario: User list
- **WHEN** an authenticated client lists users or fetches an unverified user by id
- **THEN** the list omits the user, and the fetch responds 404 with the detail "User not found"

#### Scenario: Account owner or member
- **WHEN** a client creates an account for, or adds, an unverified user
- **THEN** the system responds 404 with the detail "User not found"

### Requirement: Existing users are verified
The system SHALL treat every user registered before this capability existed as verified.

#### Scenario: Existing user signs in
- **WHEN** a user registered before the upgrade signs in with the correct password
- **THEN** the sign-in succeeds without a code

### Requirement: Verification screen
The web application SHALL send a user who has just signed up, or whose sign-in was refused as unverified, to a screen that asks for the code, and SHALL give no access to the application until the code is accepted.

#### Scenario: After sign-up
- **WHEN** a visitor completes the sign-up form
- **THEN** the application shows the code screen with the address the code was sent to

#### Scenario: Unverified sign-in
- **WHEN** an unverified user signs in with the correct password
- **THEN** the application shows the code screen and requests a new code

#### Scenario: Correct code entered
- **WHEN** the user submits the correct code
- **THEN** the application signs them in and opens the dashboard

#### Scenario: Refused code
- **WHEN** the submitted code is refused
- **THEN** the application shows an error and clears the six digits

#### Scenario: Resend
- **WHEN** the user asks for a new code
- **THEN** the application requests one and disables the resend action for 60 seconds

#### Scenario: Screen opened without a pending email
- **WHEN** the code screen is opened directly or reloaded
- **THEN** the application redirects to sign-in
