# Spec Delta

## ADDED Requirements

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
