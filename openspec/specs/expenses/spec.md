# expenses Specification

## Purpose

Describes how expenses are recorded against an account, a card and an optional category, as implemented today.

## Requirements

### Requirement: Single expense registration
The system SHALL register a single expense from a name, an amount, a payment method, a date, an owner user id, an account id and a card id, with an optional description and category, and return it with status 201 and a Location header.

#### Scenario: Successful registration
- **WHEN** an active member of an account registers an expense that is not in installments, with a card of the account
- **THEN** the system responds 201 with the expense's id, ownerId, accountId, categoryId, cardId, name, description, amount, paymentMethod, expenseDate, isInInstallments false, installmentsNumber 0 and currentInstallment 0

#### Scenario: Without a category
- **WHEN** a client registers an expense without a category
- **THEN** the expense is created with a null categoryId

#### Scenario: Without a card
- **WHEN** a client registers an expense without a card id
- **THEN** the system responds 400 with the error "Card is required" under "cardId"

### Requirement: Expense input validation
The system SHALL require a name of at most 255 characters, a description of at most 255 characters if given, an amount greater than zero with at most 10 integer digits and 2 decimal places, a payment method of CREDIT or DEBIT, and a date.

#### Scenario: Zero amount
- **WHEN** a client registers an expense with amount 0
- **THEN** the system responds 400 with the error "Amount must be greater than zero" under "amount"

#### Scenario: Too many decimals
- **WHEN** a client registers an expense with amount 10.123
- **THEN** the system responds 400 with the error "Amount must have at most 10 integer digits and 2 decimal places" under "amount"

### Requirement: Expense registration requires account access
The system SHALL register an expense only when the given owner is an active member of the given account. Otherwise it responds 403, including when the account or the user does not exist.

#### Scenario: Not a member
- **WHEN** a user who is not an active member of the account is given as the owner of a new expense
- **THEN** the system responds 403 with the detail "User does not have access to the account"

### Requirement: Card rules for expenses
The system SHALL attach an expense only to an active card of the same account whose payment method supports the expense's payment method.

#### Scenario: Unsupported payment method
- **WHEN** a client registers a debit expense on a credit-only card, or a credit expense on a debit-only card
- **THEN** the system responds 400 with the detail "Payment method not supported by the card"

#### Scenario: Inactive card
- **WHEN** a client registers an expense on an inactive card
- **THEN** the system responds 400 with the detail "Card is inactive"

#### Scenario: Card of another account or unknown card
- **WHEN** a client registers an expense with a card id that is not a card of the account
- **THEN** the system responds 400 with the detail "Card not found in the account"

### Requirement: Category rules for expenses
The system SHALL attach an expense to a category only when the category belongs to the same account and is active.

#### Scenario: Inactive category
- **WHEN** a client registers an expense with an inactive category
- **THEN** the system responds 400 with the detail "Category is inactive"

#### Scenario: Unknown category or other account
- **WHEN** a client registers an expense with a category id that is not a category of the account
- **THEN** the system responds 400 with the detail "Category not found in the account"

### Requirement: Expense lookup
The system SHALL return an expense by id and SHALL list every expense it holds, across all accounts.

#### Scenario: By id
- **WHEN** a client gets an existing expense by id
- **THEN** the system responds 200 with the expense

#### Scenario: Unknown id
- **WHEN** a client gets an expense id that does not exist
- **THEN** the system responds 404 with the detail "Expense not found"

#### Scenario: Invalid id
- **WHEN** a client gets an expense with an id that is not a UUID
- **THEN** the system responds 400

#### Scenario: Full list
- **WHEN** a client lists expenses
- **THEN** the response has every expense of every account, one entry per expense row

### Requirement: Expense update
The system SHALL update an expense's name, description, amount, payment method, date, category and card, and SHALL require the name, amount, payment method, date and card. The category is cleared when it is omitted. The owner and account cannot be changed.

#### Scenario: Successful update
- **WHEN** a client updates an expense with valid values and a card of the expense's account
- **THEN** the system responds 200 with the updated expense

#### Scenario: Category omitted
- **WHEN** a client updates an expense that has a category without sending a category id
- **THEN** the system responds 200 and the expense has a null categoryId

#### Scenario: Same card and category rules
- **WHEN** a client updates an expense to a payment method its card does not support, or to an inactive category
- **THEN** the system responds 400 with the same details as on registration

#### Scenario: Unknown expense
- **WHEN** a client updates an expense id that does not exist
- **THEN** the system responds 404 with the detail "Expense not found"

### Requirement: Expense deletion
The system SHALL delete one expense by id and respond 204.

#### Scenario: Successful deletion
- **WHEN** a client deletes an existing expense
- **THEN** the system responds 204 and the expense is no longer returned

#### Scenario: Already deleted
- **WHEN** a client deletes an expense id that does not exist
- **THEN** the system responds 404 with the detail "Expense not found"
