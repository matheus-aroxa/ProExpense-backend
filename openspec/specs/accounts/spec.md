# accounts Specification

## Purpose

Describes shared expense accounts, who belongs to them and who has access, as implemented today. Access to an account means an active membership.

## Requirements

### Requirement: Account creation
The system SHALL create an account from a name and an owner user id, make the owner an active member of it, and return the account's id, name and ownerId with status 200. Several accounts may share a name.

#### Scenario: Successful creation
- **WHEN** a client creates an account with a valid name and the id of an existing user
- **THEN** the system responds 200 with the account's id, name and ownerId, and the owner appears in the account's active members

#### Scenario: Unknown owner
- **WHEN** a client creates an account with an owner id that matches no user
- **THEN** the system responds 404 with the detail "User not found"

#### Scenario: Invalid input
- **WHEN** a client creates an account with a blank name and no owner id
- **THEN** the system responds 400 with the error "Name is required" under "name" and "Account owner is required" under "ownerId"

#### Scenario: Repeated name
- **WHEN** the same user creates two accounts with the same name
- **THEN** both accounts are created with different ids

### Requirement: Add member
The system SHALL add an existing user to an existing account as an active member and return the account.

#### Scenario: Successful add
- **WHEN** a client adds an existing user who is not yet a member to an existing account
- **THEN** the system responds 200 and the user appears in the account's active members

#### Scenario: Already a member
- **WHEN** a client adds a user who already has a membership in the account, active or deactivated
- **THEN** the system responds 409 with the detail "User is already a member of the account"

#### Scenario: Unknown user or account
- **WHEN** a client adds a user id or an account id that does not exist
- **THEN** the system responds 404 with the detail "User not found" or "Account not found"

### Requirement: Deactivate member
The system SHALL mark a member of an account as inactive, and SHALL NOT deactivate the account's owner.

#### Scenario: Successful deactivation
- **WHEN** a client deactivates an active member who is not the owner
- **THEN** the system responds 200 and the member no longer appears in the account's active members

#### Scenario: Owner
- **WHEN** a client deactivates the account's owner
- **THEN** the system responds 409 with the detail "Account owner cannot be deactivated"

#### Scenario: Not a member
- **WHEN** a client deactivates a user who has no membership in the account
- **THEN** the system responds 404 with the detail "User is not a member of the account"

#### Scenario: Unknown account
- **WHEN** a client deactivates a member of an account that does not exist
- **THEN** the system responds 404 with the detail "Account not found"

### Requirement: Activate member
The system SHALL mark a member of an account as active. Activating a member who is already active succeeds without change.

#### Scenario: Reactivation
- **WHEN** a client activates a deactivated member
- **THEN** the system responds 200 and the member appears in the account's active members again

#### Scenario: Already active
- **WHEN** a client activates a member who is already active
- **THEN** the system responds 200 and nothing changes

#### Scenario: Not a member
- **WHEN** a client activates a user who has no membership in the account
- **THEN** the system responds 404 with the detail "User is not a member of the account"

### Requirement: List active members
The system SHALL list the active members of an account, each with userId, name and isActive, and SHALL leave out deactivated members.

#### Scenario: Active members
- **WHEN** a client lists the active members of an account that has an owner and one deactivated member
- **THEN** the response contains only the owner, with isActive true

#### Scenario: Unknown account
- **WHEN** a client lists the active members of an account that does not exist
- **THEN** the system responds 404 with the detail "Account not found"

### Requirement: Account access check
The system SHALL report, for a user id and an account id given as query parameters, whether the user is an active member of the account, as userId, accountId and hasAccess. Ids that match nothing report no access and are not an error.

#### Scenario: Active member
- **WHEN** a client checks access for an active member
- **THEN** the response has hasAccess true

#### Scenario: Deactivated member or non-member
- **WHEN** a client checks access for a deactivated member or a user with no membership
- **THEN** the response has hasAccess false

#### Scenario: Missing parameter
- **WHEN** a client omits the accountId parameter
- **THEN** the system responds 400 with the error "Account is required" under "accountId"

### Requirement: List a user's accounts
The system SHALL list every account in which a user has a membership, active or deactivated, each with id, name and ownerId.

#### Scenario: Member accounts
- **WHEN** a client lists the accounts of a user who owns one account and is a member of another
- **THEN** the response contains both accounts

#### Scenario: Deactivated membership
- **WHEN** a client lists the accounts of a user whose membership in an account is deactivated
- **THEN** that account is still in the response
