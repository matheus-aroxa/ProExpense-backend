# cards Specification

## Purpose

Describes payment cards that expenses are charged to, including which payment methods each card supports, as implemented today.

## Requirements

### Requirement: Card registration
The system SHALL create a card from a name, a payment method, an optional limit, an owner user id and an account id, and return it with status 201 and a Location header. A new card is active.

#### Scenario: Successful registration
- **WHEN** an active member of an account registers a card with a valid name, payment method and limit
- **THEN** the system responds 201 with the card's id, ownerId, accountId, name, paymentMethod, limit and isActive true, and a Location header pointing at the card

#### Scenario: No limit
- **WHEN** a client registers a card without a limit
- **THEN** the card is created with a null limit

#### Scenario: Repeated name
- **WHEN** a client registers two cards with the same name in the same account
- **THEN** both are created

### Requirement: Card registration requires account access
The system SHALL register a card only when the given owner is an active member of the given account. Otherwise it responds 403, including when the account or the user does not exist.

#### Scenario: Not a member
- **WHEN** a user who is not a member of the account is given as the owner of a new card
- **THEN** the system responds 403 with the detail "User does not have access to the account"

#### Scenario: Unknown account
- **WHEN** a client registers a card for an account id that does not exist
- **THEN** the system responds 403 with the same detail

### Requirement: Card input validation
The system SHALL require a name of at most 255 characters, a payment method of CREDIT, DEBIT or BOTH, an owner id and an account id, and SHALL accept a limit only from 0 to 9,999,999,999.99 with at most two decimal places.

#### Scenario: Negative limit
- **WHEN** a client registers a card with the limit -1
- **THEN** the system responds 400 with the error "Limit cannot be negative" under "limit"

#### Scenario: Unknown payment method
- **WHEN** a client registers a card with the payment method "PIX"
- **THEN** the system responds 400 with the error "Invalid value" under "paymentMethod"

### Requirement: Card update
The system SHALL update a card's name, payment method, limit and active flag, and SHALL require the payment method and the flag. Its owner and account cannot be changed.

#### Scenario: Successful update
- **WHEN** a client updates a card with valid values
- **THEN** the system responds 200 with the updated card

#### Scenario: Deactivation
- **WHEN** a client updates a card with isActive false
- **THEN** the system responds 200 and the card is no longer in the account's active cards

#### Scenario: Missing flag
- **WHEN** a client updates a card without isActive
- **THEN** the system responds 400 with the error "Card status is required" under "isActive"

#### Scenario: Unknown card
- **WHEN** a client updates a card id that does not exist
- **THEN** the system responds 404 with the detail "Card not found"

### Requirement: Payment method change guard
The system SHALL reject a card update whose new payment method would no longer support the payment method of an expense already registered on the card.

#### Scenario: Narrowing a card in use
- **WHEN** a client changes a CREDIT card that has credit expenses to DEBIT
- **THEN** the system responds 409 with the detail "The card has expenses with a payment method that would no longer be supported"

#### Scenario: Widening a card
- **WHEN** a client changes a CREDIT card that has credit expenses to BOTH
- **THEN** the system responds 200

### Requirement: Payment method support
A card with payment method CREDIT SHALL support credit payments only, DEBIT debit payments only, and BOTH both.

#### Scenario: Support matrix
- **WHEN** an expense is registered with a payment method that the card does not support
- **THEN** the expense is rejected as described in the `expenses` capability

### Requirement: Card lookup
The system SHALL return a card by id, list all cards of an account, and list only the active cards of an account.

#### Scenario: By id
- **WHEN** a client gets an existing card by id
- **THEN** the system responds 200 with the card

#### Scenario: Unknown id
- **WHEN** a client gets a card id that does not exist
- **THEN** the system responds 404 with the detail "Card not found"

#### Scenario: Lists
- **WHEN** a client lists the cards of an account that has one active and one inactive card
- **THEN** the full list has both and the active list has only the active one
