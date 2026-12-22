# user-auth Specification

## Purpose

Describes how users register, authenticate and end their sessions in ProExpense, using a short-lived access token (JWT) and a server-stored refresh token. This is a baseline of the behavior as implemented today.

## Requirements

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

### Requirement: Sign-up input validation
The system SHALL validate sign-up input: name and email are required and at most 255 characters, the email must be well-formed, and the password must be 8 to 72 characters and contain a letter, a digit and a special character.

#### Scenario: Weak password
- **WHEN** a client signs up with the password "password"
- **THEN** the system responds 400 and lists the error "Password must contain letters, numbers and special characters" under the field "password"

#### Scenario: Several invalid fields
- **WHEN** a client signs up with a blank name and an invalid email
- **THEN** the system responds 400 with the detail "One or more fields are invalid" and the errors grouped by field name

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

### Requirement: Access token
The system SHALL issue the access token as an HS256-signed JWT whose subject is the user's email, and SHALL give it a lifetime set by configuration.

#### Scenario: Token contents
- **WHEN** a user signs in or refreshes
- **THEN** the returned access token is signed with the server secret, has the user's email as its subject and carries an expiration time

### Requirement: Request authentication
The system SHALL authenticate a request that carries a valid, unexpired access token in an "Authorization: Bearer" header as the user named in the token. A request with a missing, malformed, tampered or expired token SHALL be treated as unauthenticated.

#### Scenario: Valid token
- **WHEN** a client calls a protected endpoint with a valid access token
- **THEN** the request is processed as the user named in the token

#### Scenario: Invalid token
- **WHEN** a client calls a protected endpoint with an expired or tampered access token
- **THEN** the request is treated as unauthenticated and the endpoint's protected behavior is not executed

### Requirement: Public endpoints
The system SHALL allow unauthenticated access only to the authentication endpoints, the ping endpoint and the API documentation, and SHALL require authentication for every other endpoint.

#### Scenario: Auth endpoints are public
- **WHEN** an unauthenticated client calls sign-up, sign-in, refresh or logout
- **THEN** the request is processed without requiring an access token

### Requirement: Refresh token issuing and storage
The system SHALL issue a new random refresh token on every successful sign-in or email verification and persist it with its owner and its expiry time, 7 days by default and configurable. Issuing a refresh token SHALL NOT invalidate the user's other refresh tokens.

#### Scenario: Sign-in issues a stored token
- **WHEN** a user signs in successfully
- **THEN** a new refresh token is stored with an expiry 7 days ahead, by default, and returned in the response

#### Scenario: Multiple sessions
- **WHEN** a user signs in twice
- **THEN** both refresh tokens remain valid

### Requirement: Access token refresh
The system SHALL exchange a stored, unexpired refresh token for a new access token. It SHALL NOT change the refresh token, and the response SHALL contain only the new access token and its type.

#### Scenario: Successful refresh
- **WHEN** a client sends a stored, unexpired refresh token to the refresh endpoint
- **THEN** the system responds 200 with a new access token and the type "Bearer", and the same refresh token stays valid

#### Scenario: Unknown refresh token
- **WHEN** a client sends a refresh token that is not stored
- **THEN** the system responds 401 with the message "Invalid refresh token"

#### Scenario: Expired refresh token
- **WHEN** a client sends a stored refresh token whose expiry time has passed
- **THEN** the system responds 401 with the message "Refresh token expired"

### Requirement: Logout
The system SHALL delete the refresh token sent by the client, and SHALL respond 204 whether or not that token exists. It SHALL NOT invalidate access tokens already issued.

#### Scenario: Logout with a stored token
- **WHEN** a client sends a stored refresh token to the logout endpoint
- **THEN** the system deletes it, responds 204, and later refresh attempts with that token respond 401

#### Scenario: Logout with an unknown token
- **WHEN** a client sends a refresh token that is not stored to the logout endpoint
- **THEN** the system responds 204 and changes nothing

### Requirement: Refresh and logout input validation
The system SHALL require a non-blank refresh token in the refresh and logout request bodies.

#### Scenario: Missing refresh token
- **WHEN** a client calls the refresh or logout endpoint with a blank or missing refreshToken
- **THEN** the system responds 400 with the error "Refresh token is required" under the field "refreshToken"

### Requirement: Sign-up password confirmation
The web application SHALL ask for the password twice on the sign-up form and SHALL NOT create the account unless both entries are the same. The check happens in the browser; the sign-up endpoint is unchanged.

#### Scenario: Passwords match
- **WHEN** a visitor submits the sign-up form with the same value in "Password" and "Confirm password"
- **THEN** the application sends the sign-up request

#### Scenario: Passwords do not match
- **WHEN** a visitor submits the sign-up form with different values in the two fields
- **THEN** the application shows "The passwords don't match." under "Confirm password" and sends no request

#### Scenario: Confirmation left empty
- **WHEN** a visitor submits the sign-up form without filling "Confirm password"
- **THEN** the application asks them to confirm the password and sends no request

#### Scenario: Sign-in form
- **WHEN** a visitor opens the sign-in form
- **THEN** it shows no "Confirm password" field
