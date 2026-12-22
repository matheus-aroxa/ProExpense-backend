# api-security Specification

## Purpose

Describes which endpoints need authentication, how the API treats cross-origin and session concerns, what authenticated users may do and how errors are reported, as implemented today.

## Requirements

### Requirement: Authentication required by default
The system SHALL require a valid access token for every endpoint that is not listed as public, and SHALL answer 403 to a request without one.

#### Scenario: No token
- **WHEN** a client calls a protected endpoint without an Authorization header
- **THEN** the system responds 403

#### Scenario: Token without the Bearer prefix
- **WHEN** a client sends a valid access token in the Authorization header without the "Bearer " prefix
- **THEN** the system responds 403

#### Scenario: Invalid token
- **WHEN** a client sends a tampered or malformed access token to a protected endpoint
- **THEN** the system responds 403

### Requirement: Public endpoints
The system SHALL serve without authentication the endpoints under /api/v1/auth, the ping endpoint and the API documentation. A token sent to these endpoints is ignored.

#### Scenario: Ping
- **WHEN** a client calls GET /api/v1/ping without a token
- **THEN** the system responds 204

#### Scenario: API documentation
- **WHEN** a client calls /v3/api-docs or /swagger-ui/index.html without a token
- **THEN** the system responds 200

#### Scenario: Invalid token on a public endpoint
- **WHEN** a client signs in and sends an invalid access token in the same request
- **THEN** the sign-in succeeds

### Requirement: Stateless requests without CORS
The system SHALL keep no session between requests, SHALL NOT use CSRF protection, and SHALL NOT send CORS headers.

#### Scenario: Preflight request
- **WHEN** a browser sends an OPTIONS preflight request with an Origin header to a protected endpoint
- **THEN** the system responds 403 and sends no Access-Control headers

### Requirement: All authenticated users are equal
The system SHALL give every authenticated user the same access to every protected endpoint. The only restriction by resource is the active-membership check on registering cards and expenses.

#### Scenario: Another user's data
- **WHEN** an authenticated user calls an endpoint that reads or changes data of an account the user does not belong to, other than registering a card or an expense
- **THEN** the request is processed as for a member

### Requirement: Problem-detail error responses
The system SHALL answer errors with a problem-detail body (status, title, detail, instance). Field validation errors SHALL list messages by field under "errors".

#### Scenario: Validation error
- **WHEN** a request body fails validation
- **THEN** the system responds 400 with the detail "One or more fields are invalid" and the messages grouped by field

#### Scenario: Malformed body
- **WHEN** a client sends a body that is not valid JSON
- **THEN** the system responds 400 with the detail "Invalid request body"

#### Scenario: Wrong value type
- **WHEN** a client sends a value that cannot be read as the field's type, such as an unknown enum value
- **THEN** the system responds 400 with the message "Invalid value" under the field's name

#### Scenario: Wrong media type
- **WHEN** a client sends a form-encoded body to a JSON endpoint
- **THEN** the system responds 415

#### Scenario: Wrong method
- **WHEN** a client calls an endpoint with a method it does not support
- **THEN** the system responds 405

### Requirement: Unknown routes
The system SHALL answer 404 to an authenticated request for a route that does not exist, and 403 to an unauthenticated one.

#### Scenario: Authenticated unknown route
- **WHEN** an authenticated client calls a path that is not an endpoint
- **THEN** the system responds 404

#### Scenario: Unauthenticated unknown route
- **WHEN** an unauthenticated client calls a path that is not an endpoint
- **THEN** the system responds 403
