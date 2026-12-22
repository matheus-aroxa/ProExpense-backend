# expense-notifications Specification

## Purpose

Keeps the members of an account informed by email when another member registers an expense, without ever affecting the registration itself.

## Requirements

### Requirement: Notify members of a registered expense
The system SHALL email every active member of the account, except the member who registered the expense, once the expense has been registered.

#### Scenario: Other active members are emailed
- **WHEN** an active member registers an expense on an account that has two other active members
- **THEN** each of those two members receives one email and the registrant receives none

#### Scenario: Inactive members are not emailed
- **WHEN** an expense is registered on an account that has a member whose membership is inactive
- **THEN** that member receives no email

#### Scenario: Registrant is the only active member
- **WHEN** the only active member of the account registers an expense
- **THEN** no email is sent

#### Scenario: Registration rejected
- **WHEN** an expense registration is rejected, for example with a 400 or 403 response
- **THEN** no email is sent

#### Scenario: Update and delete
- **WHEN** an expense is updated or deleted
- **THEN** no email is sent

### Requirement: One email per purchase
The system SHALL send one email per recipient for each registration, however many installments the purchase has.

#### Scenario: Installment purchase
- **WHEN** a member registers an expense in 6 installments
- **THEN** each recipient receives exactly one email, not six

### Requirement: Notification content
The email SHALL be titled "<registrant name> added an expense" and state the account name, the expense name, its description (or "No description"), the total amount in R$ with two decimals and the registrant's name. An expense in installments SHALL also show the number of installments. It SHALL have an HTML body and a plain text body, a "View in ProExpense" button linking to the app, and every value taken from user input SHALL be escaped in the HTML body.

#### Scenario: Single expense
- **WHEN** Matheus registers expense "Groceries" of 245.90 with a description on account "Nubank"
- **THEN** the email is titled "Matheus added an expense" and shows "Nubank", "Groceries", the description, "R$ 245.90" and "Registered by Matheus", and does not mention installments

#### Scenario: No description
- **WHEN** an expense is registered without a description
- **THEN** the email shows "No description"

#### Scenario: Long description
- **WHEN** the description is longer than 120 characters
- **THEN** the email shows it cut at 120 characters and ending in "..."

#### Scenario: Installment expense
- **WHEN** a member registers an expense of 600.00 in 6 installments
- **THEN** the email shows the total "R$ 600.00" and "in 6 installments"

#### Scenario: Markup in user input
- **WHEN** the expense name, description, account name or registrant name contains HTML such as `<b>x</b>`
- **THEN** the HTML body shows it as text and does not render it

### Requirement: Email problems never block registration
The system SHALL send notifications only after the expense has been saved, and a failure to send SHALL NOT change the registration response or undo the expense. The failure SHALL be logged without the message body.

#### Scenario: Provider fails
- **WHEN** the email provider rejects or times out on a notification
- **THEN** the registration still responds 201, the expense is saved and the failure is logged

#### Scenario: One recipient fails
- **WHEN** sending to one recipient fails and others remain
- **THEN** the remaining recipients are still emailed
