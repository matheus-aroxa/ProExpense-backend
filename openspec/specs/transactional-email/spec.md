# transactional-email Specification

## Purpose

Describes how the system sends transactional email and how the delivery provider is selected, so the provider can change without changing product behavior.

## Requirements

### Requirement: Provider selection
The system SHALL choose the email provider from configuration, offering "brevo" and "log", with "log" as the default. Email subjects and bodies SHALL be the same whichever provider is used.

#### Scenario: Brevo selected
- **WHEN** the provider is "brevo" and an email is sent
- **THEN** it is delivered through Brevo's REST API from the configured sender name and address

#### Scenario: Log provider
- **WHEN** the provider is "log" and an email is sent
- **THEN** nothing leaves the server and the recipient, subject and text body are written to the application log

### Requirement: Fail fast on bad configuration
The system SHALL refuse to start when the selected provider is unknown or lacks required settings.

#### Scenario: Missing Brevo settings
- **WHEN** the provider is "brevo" and the API key or sender address is blank
- **THEN** startup fails with an error naming the missing setting

#### Scenario: Unknown provider
- **WHEN** the provider is set to an unsupported value
- **THEN** startup fails

### Requirement: Bounded delivery attempts
The system SHALL give up on a provider that does not respond in time, and SHALL log the failure without logging credentials or the message body.

#### Scenario: Provider error
- **WHEN** the provider rejects a message or times out
- **THEN** the failure is logged and no API key or verification code appears in the log
