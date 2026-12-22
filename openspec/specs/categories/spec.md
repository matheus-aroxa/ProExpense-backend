# categories Specification

## Purpose

Describes the per-account categories used to label expenses, as implemented today.

## Requirements

### Requirement: Category registration
The system SHALL create a category from a name and an account id and return it with status 201 and a Location header. A new category is active.

#### Scenario: Successful registration
- **WHEN** a client registers a category with a valid name for an existing account
- **THEN** the system responds 201 with the category's id, accountId, name and isActive true, and a Location header pointing at the category

#### Scenario: Unknown account
- **WHEN** a client registers a category for an account that does not exist
- **THEN** the system responds 404 with the detail "Account not found"

#### Scenario: Invalid input
- **WHEN** a client registers a category with a blank name and no account id
- **THEN** the system responds 400 with the error "Name is required" under "name" and "Account id is required" under "accountId"

### Requirement: Unique category name per account
The system SHALL NOT allow two categories in the same account with names that match when letter case is ignored. The same name may be used in different accounts.

#### Scenario: Duplicate on registration
- **WHEN** a client registers "food" in an account that already has "Food"
- **THEN** the system responds 409 with the detail "A category with this name already exists in the account"

#### Scenario: Duplicate on rename
- **WHEN** a client renames a category to a name another category of the account already has, ignoring case
- **THEN** the system responds 409 with the same detail and the category keeps its name

### Requirement: Category update
The system SHALL update a category's name and active flag, and SHALL require both. A category's own name may be re-submitted with a different letter case.

#### Scenario: Rename
- **WHEN** a client updates a category with a new unused name and isActive true
- **THEN** the system responds 200 with the updated category

#### Scenario: Own name in another case
- **WHEN** a client updates a category named "Groceries" with the name "GROCERIES"
- **THEN** the system responds 200 and the name is "GROCERIES"

#### Scenario: Deactivation
- **WHEN** a client updates a category with isActive false
- **THEN** the system responds 200 and the category is no longer in the account's active categories

#### Scenario: Missing flag
- **WHEN** a client updates a category without isActive
- **THEN** the system responds 400 with the error "Category status is required" under "isActive"

#### Scenario: Unknown category
- **WHEN** a client updates a category id that does not exist
- **THEN** the system responds 404 with the detail "Category not found"

### Requirement: Category lookup
The system SHALL return a category by id, list all categories of an account, and list only the active categories of an account.

#### Scenario: By id
- **WHEN** a client gets an existing category by id
- **THEN** the system responds 200 with its id, accountId, name and isActive

#### Scenario: Unknown id
- **WHEN** a client gets a category id that does not exist
- **THEN** the system responds 404 with the detail "Category not found"

#### Scenario: Lists
- **WHEN** a client lists the categories of an account that has one active and one inactive category
- **THEN** the full list has both and the active list has only the active one

#### Scenario: Account without categories
- **WHEN** a client lists the categories of an account id that has none or does not exist
- **THEN** the system responds 200 with an empty list

### Requirement: Categories are deactivated, not deleted
The system SHALL keep categories after they stop being used. It offers no way to delete one, and an inactive category cannot be attached to new or updated expenses.

#### Scenario: No delete
- **WHEN** a client wants to remove a category
- **THEN** the only available action is updating it with isActive false
