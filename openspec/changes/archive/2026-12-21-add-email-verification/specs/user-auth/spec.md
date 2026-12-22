# Spec Delta

## MODIFIED Requirements

### Requirement: User sign-up
The system SHALL create a user from a name, email and password and return the created user's id, name and email, never the password. The email is lowercased before it is stored. The user starts unverified.

#### Scenario: Successful sign-up
- **WHEN** a client sends a valid name, email and password to the sign-up endpoint
- **THEN** the system responds 201 with the user's id, name and normalized email and no password field, and a verification code is sent

#### Scenario: Email is normalized
- **WHEN** a client signs up with the email "Jane@Example.com"
- **THEN** the user is stored with the email "jane@example.com"

#### Scenario: Email with surrounding spaces
- **WHEN** a client signs up with the email " a@b.com "
- **THEN** the system responds 400 and lists the error "Email is invalid" under the field "email"

### Requirement: Unique email
The system SHALL reject a sign-up whose lowercased email belongs to a verified user, including when two sign-ups for the same email happen concurrently.

#### Scenario: Duplicate email
- **WHEN** a client signs up with the email of a verified user
- **THEN** the system responds 409 with the message "Email already registered"

#### Scenario: Concurrent duplicate sign-ups
- **WHEN** two sign-ups for the same new email are processed at the same time
- **THEN** one succeeds and the other responds 409 with the message "Email already registered"

#### Scenario: Pending email
- **WHEN** a client signs up with the email of an unverified user
- **THEN** the system responds 201 with the same user id, and the new name and password replace the old ones

### Requirement: User sign-in
The system SHALL authenticate a verified user by email and password and return an access token, the token type "Bearer" and a refresh token. The email is lowercased before the lookup, so its case does not matter.

#### Scenario: Successful sign-in
- **WHEN** a verified user sends the correct email and password to the sign-in endpoint
- **THEN** the system responds 200 with a token, the type "Bearer" and a refreshToken

#### Scenario: Email case is ignored
- **WHEN** a registered user signs in with their email in different letter case
- **THEN** the sign-in succeeds

#### Scenario: Email with surrounding spaces
- **WHEN** a client signs in with an email that has leading or trailing spaces
- **THEN** the system responds 400 and lists the error "Email is invalid" under the field "email"

#### Scenario: Wrong password or unknown email
- **WHEN** a client sends an unregistered email, or a registered email with the wrong password
- **THEN** the system responds 401 with the detail "Invalid email or password", the same response for both cases

#### Scenario: Unverified user
- **WHEN** an unverified user sends the correct email and password
- **THEN** the system responds 403 with the detail "Email not verified" and issues no tokens

### Requirement: Refresh token issuing and storage
The system SHALL issue a new random refresh token on every successful sign-in or email verification and persist it with its owner and its expiry time, 7 days by default and configurable. Issuing a refresh token SHALL NOT invalidate the user's other refresh tokens.

#### Scenario: Sign-in issues a stored token
- **WHEN** a user signs in successfully
- **THEN** a new refresh token is stored with an expiry 7 days ahead, by default, and returned in the response

#### Scenario: Multiple sessions
- **WHEN** a user signs in twice
- **THEN** both refresh tokens remain valid
