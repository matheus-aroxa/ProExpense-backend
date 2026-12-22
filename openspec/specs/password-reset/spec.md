# password-reset Specification

## Purpose

Describes how a user who forgot their password proves ownership of their verified email with a one-time code and chooses a new password.

## Requirements

### Requirement: Reset code delivery
The system SHALL offer a public endpoint that takes an email and sends a random 6-digit reset code to a verified user's address, and SHALL always respond 204, whether or not a code was sent.

#### Scenario: Verified user
- **WHEN** a client requests a reset for the email of a verified user who is within the sending limits
- **THEN** the system responds 204 and an email containing a 6-digit code is sent to the lowercased address

#### Scenario: Unknown or unverified email
- **WHEN** a client requests a reset for an unknown email or the email of an unverified user
- **THEN** the system responds 204 and sends nothing

#### Scenario: Invalid input
- **WHEN** a client omits the email or sends a malformed one
- **THEN** the system responds 400 with the errors grouped by field

#### Scenario: Delivery fails
- **WHEN** the email cannot be sent
- **THEN** the system still responds 204, a new request is allowed immediately and the failed attempt does not count toward the limits

### Requirement: Reset code check
The system SHALL offer a public endpoint that takes an email and a code and responds 204 when the code is the current reset code of a verified user, without using the code up.

#### Scenario: Right code
- **WHEN** a client sends the email and current unexpired code of a verified user
- **THEN** the system responds 204 and the same code can still be used to reset the password

#### Scenario: Wrong, replaced or expired code
- **WHEN** a client sends a wrong, replaced or expired code, or an unknown or unverified email
- **THEN** the system responds 400 with the detail "Invalid or expired reset code"

#### Scenario: Invalid input
- **WHEN** a client omits the email or sends a code that is not exactly 6 digits
- **THEN** the system responds 400 with the errors grouped by field

#### Scenario: Checking counts as an attempt
- **WHEN** a client sends 5 wrong codes to the check and then sends the right one to the check or to the reset
- **THEN** the system responds 400 with the detail "Invalid or expired reset code"

### Requirement: Password reset
The system SHALL replace a verified user's password given their email, the current reset code and a new password, and SHALL respond 204.

#### Scenario: Correct code
- **WHEN** a client sends the email, the current unexpired code and a valid new password
- **THEN** the system responds 204, the code stops working, and the user can sign in with the new password and no longer with the old one

#### Scenario: Reset does not sign in
- **WHEN** a password is reset successfully
- **THEN** the response carries no token or refreshToken

#### Scenario: Wrong code, unknown email or unverified user
- **WHEN** a client sends a wrong, replaced or expired code, or an unknown or unverified email
- **THEN** the system responds 400 with the detail "Invalid or expired reset code" and the password stays unchanged

#### Scenario: Invalid input
- **WHEN** a client omits the email, sends a code that is not exactly 6 digits, or sends a new password that breaks the sign-up password rules
- **THEN** the system responds 400 with the errors grouped by field, and the code is not used up

#### Scenario: Previous passwords are not checked
- **WHEN** a client resets the password to the one the user already has or had before
- **THEN** the reset succeeds

### Requirement: Reset code validity
The system SHALL accept only the most recently sent reset code, for 15 minutes and for at most 5 wrong attempts, counting those sent to the code check and to the reset together.

#### Scenario: Replaced or expired code
- **WHEN** a client sends a code that was replaced by a newer one or is older than 15 minutes
- **THEN** the system responds 400 with the detail "Invalid or expired reset code"

#### Scenario: Attempts exhausted
- **WHEN** 5 wrong codes have been sent and the right code is sent next
- **THEN** the system responds 400 with the detail "Invalid or expired reset code"

### Requirement: Reset sending limits
The system SHALL send at most one reset code per user every 60 seconds and at most 5 per user in 24 hours, counted apart from verification codes.

#### Scenario: Too soon
- **WHEN** a request arrives less than 60 seconds after the last reset code was sent
- **THEN** no email is sent, the response is still 204 and the last code stays valid

#### Scenario: Daily limit
- **WHEN** 5 reset codes were sent to a user within the last 24 hours
- **THEN** further requests send nothing until the 24-hour window ends

### Requirement: Sessions end on reset
The system SHALL end every existing session of a user whose password was reset.

#### Scenario: Old refresh token
- **WHEN** a user refreshes with a refresh token issued before the reset
- **THEN** the system responds 401 with the detail "Invalid refresh token"

### Requirement: Reset email content
The system SHALL send the reset code in an email whose subject and wording tell the recipient it is for resetting their password, SHALL NOT include the user's name, and SHALL NOT log the code.

#### Scenario: Email text
- **WHEN** a reset code is sent
- **THEN** the email subject is "Your ProExpense password reset code" and the text says to ignore the email if the recipient did not ask for it

### Requirement: Forgot password screens
The web application SHALL let a signed-out user reset their password from the sign-in screen through four screens: email, code, new password with confirmation, and a confirmation that the password changed.

#### Scenario: Open from sign-in
- **WHEN** the user selects "Forgot password?" on the sign-in screen
- **THEN** the application shows the screen that asks for their email

#### Scenario: Email not valid
- **WHEN** the user submits an email that is not well-formed
- **THEN** the application shows "Email is invalid" and sends no request

#### Scenario: Email submitted
- **WHEN** the user submits a valid email
- **THEN** the application shows the code screen with the address and says that, if it has an account, a code is on its way

#### Scenario: Wrong code
- **WHEN** the user submits a code the system refuses
- **THEN** the application marks the six digits as wrong, shows "That code isn't right. Check the email and try again." and keeps the user on the code screen

#### Scenario: Right code
- **WHEN** the user submits the current code
- **THEN** the application shows the new password screen for that address

#### Scenario: Resend
- **WHEN** the user asks for a new code
- **THEN** the application requests one, says the old code no longer works and disables the resend action for 60 seconds

#### Scenario: Use another email
- **WHEN** the user selects "Use another email" on the code screen
- **THEN** the application returns to the email screen

#### Scenario: Password too weak
- **WHEN** the user submits a new password that breaks the sign-up password rules
- **THEN** the application shows "Use 8 to 72 characters with letters, numbers and a symbol." under the field and sends no request

#### Scenario: Passwords do not match
- **WHEN** the user submits a confirmation different from the new password
- **THEN** the application shows "The passwords don't match." under the confirmation and sends no request

#### Scenario: Password changed
- **WHEN** the user submits a valid new password and the same confirmation
- **THEN** the application shows "Password changed" with a button to sign in

#### Scenario: Code no longer valid at the end
- **WHEN** the system refuses the code when the new password is saved, because it expired or was replaced
- **THEN** the application returns to the code screen and shows the error

#### Scenario: Screen opened without an email
- **WHEN** the code or new password screen is opened directly or reloaded
- **THEN** the application returns to the email screen
