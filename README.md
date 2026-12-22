# ProExpense Backend

REST API for managing personal and shared expenses. Users own **accounts** that can be shared with other users. Each account has its own **cards** and **categories**. **Expenses** are recorded against an account and a card, and credit purchases can be split into installments.

## Tech stack

- **Java 25**
- **Spring Boot 4.1** (Web MVC, Data JPA, Validation, DevTools)
- **PostgreSQL 18** (via Docker Compose)
- **Hibernate** (schema managed with `ddl-auto: update`)
- **Lombok**
- **Maven** (wrapper included)

## Project structure

```
.
├── docker-compose.yaml        # PostgreSQL database
├── .env.example               # Environment variables template
└── backend/
    ├── pom.xml
    └── src/main/java/com/mat/proexpense_backend/
        ├── controller/        # REST endpoints
        ├── service/           # Business rules
        ├── repository/        # Spring Data JPA repositories
        ├── entitties/         # JPA entities
        ├── dto/               # Request / response records
        ├── enums/             # PaymentMethod, CardPaymentMethod, RecurrenceUnit
        ├── validation/        # Custom bean validation constraints
        └── exception/         # Global error handling
```

## Getting started

### Prerequisites

- JDK 25
- Docker and Docker Compose

### 1. Configure environment variables

Copy the template and set `JWT_SECRET` (for example, with `openssl rand -base64 48`). The other values work for local development:

```bash
cp .env.example .env
```

| Variable       | Used by        | Description                                    | Example                                     |
|----------------|----------------|------------------------------------------------|---------------------------------------------|
| `DB_USER`      | Docker Compose | PostgreSQL user created in the container       | `admin`                                     |
| `DB_PASSWORD`  | Both           | PostgreSQL password                            | `admin`                                     |
| `DB_NAME`      | Docker Compose | Database created in the container              | `proexpense`                                |
| `DB_PORT`      | Docker Compose | Host port mapped to the container's `5432`     | `5432`                                      |
| `DB_URL`       | Application    | JDBC connection URL                            | `jdbc:postgresql://localhost:5432/proexpense` |
| `DB_USERNAME`  | Application    | Database user used by the application          | `admin`                                     |
| `DB_POOL_SIZE` | Application    | Hikari maximum pool size (default: `5`)        | `5`                                         |
| `JWT_SECRET` | Application | Token signing key, at least 32 characters | (generate your own) |
| `JWT_EXPIRATION_MS` | Application | Access token lifetime in milliseconds | `900000` |
| `REFRESH_TOKEN_DURATION_MS` | Application | Refresh token lifetime (default: 7 days) | `604800000` |
| `PORT` | Application | HTTP port (default: `8090`) | `8090` |
| `EMAIL_PROVIDER` | Application | `log` prints emails to the backend log, `brevo` sends them (default: `log`) | `log` |
| `BREVO_API_KEY` | Application | Brevo API key, required for `brevo` | (from Brevo) |
| `MAIL_FROM_ADDRESS` | Application | Sender verified in Brevo, required for `brevo` | `no-reply@example.com` |
| `MAIL_FROM_NAME` | Application | Sender name (default: `ProExpense`) | `ProExpense` |
| `API_URL` | Frontend | Backend that receives `/api` calls | `http://localhost:8090` |
| `DOCKER_API_URL` | Docker Compose | Same, for the frontend container | `http://backend:8090` |
| `FRONTEND_PORT` | Docker Compose | Host port of the frontend container (default: `4200`) | `4200` |

The application reads `.env` from either the repository root or the `backend/` folder.

### 2. Start the whole environment

```bash
docker compose up -d --build
```

This builds and starts the database, the backend and the frontend. The app is at `http://localhost:4200` and the API at `http://localhost:8090`. The containers run built code, so run the command again after changing it. Follow the backend with `docker compose logs -f backend`.

### Developing outside Docker

Start only the database, then run each application in its own terminal:

```bash
docker compose up -d db
cd backend && ./mvnw spring-boot:run
cd frontend && npm install && npm start
```

### Running tests

```bash
cd backend
./mvnw test
```

## Sign-up and email verification

A new account starts unverified. Sign-up emails a 6-digit code, and sign-in answers 403 until the code is sent to `POST /api/v1/auth/verify-email`, which also signs the user in. `POST /api/v1/auth/resend-verification` sends a new code. A code lasts 15 minutes and allows 5 wrong tries. Each user gets at most one code a minute and 5 in 24 hours. With `EMAIL_PROVIDER=log`, read the code with `docker compose logs backend`.

### Adding an email provider

Implement `EmailSender` in the `email` package, add its bean to `MailConfiguration` and allow its name in `MailProperties`. Nothing else depends on the provider.

## Domain overview

| Entity          | Description                                                                                                |
|-----------------|------------------------------------------------------------------------------------------------------------|
| `User`          | A person using the system.                                                                                 |
| `Account`       | A group of expenses owned by a user. It can be shared with other users through members.                    |
| `AccountMember` | Links a user to an account. Members can be activated or deactivated.                                       |
| `Card`          | A card belonging to an account. It supports `CREDIT`, `DEBIT` or `BOTH`, and has an optional limit.        |
| `Category`      | An expense category scoped to an account. Names are unique per account.                                    |
| `Expense`       | A purchase linked to an account, a card and an optional category. It can be split into installments.       |

Cards and categories can be deactivated. Inactive ones can't be used on new or updated expenses.

## Expenses and installments

- An expense's `paymentMethod` (`CREDIT` or `DEBIT`) must be supported by the selected card.
- Only `CREDIT` purchases can be split into installments, with **2 to 120** installments allowed.
- Each installment is stored as its own `Expense`, with a `currentInstallment` number (1..N) and its own `expenseDate`.
- **Amount splitting:** the total is divided with 2 decimal places, rounding down. The leftover cents go to the first installment.
  - Example: `100.00` in 3 installments → `33.34`, `33.33`, `33.33`.

### Installment due dates

When registering an installment purchase, pick **one** of these modes. Sending fields from both modes is rejected.

| Mode             | Fields                                                    | Behavior                                                                                                   |
|------------------|-----------------------------------------------------------|------------------------------------------------------------------------------------------------------------|
| Interval         | `recurrenceUnit` (`DAYS`, `MONTHS`, `YEARS`), `recurrenceInterval` (1–365) | Each installment is `interval × unit` after the previous one. With no fields sent, the default is every 1 month. |
| Fixed day        | `recurrenceDayOfMonth` (1–31)                             | The first installment falls on `expenseDate`. Later ones fall on the given day of each following month. Shorter months use their last day. |

Recurrence fields are not allowed on purchases that aren't split into installments.

### Example: register a purchase in 3 monthly installments

```http
POST /api/v1/expenses
Content-Type: application/json

{
  "name": "Notebook",
  "description": "Work laptop",
  "amount": 4500.00,
  "paymentMethod": "CREDIT",
  "expenseDate": "2026-11-18",
  "ownerId": "<user-id>",
  "accountId": "<account-id>",
  "categoryId": "<category-id>",
  "cardId": "<card-id>",
  "isInInstallments": true,
  "installmentsNumber": 3,
  "recurrenceDayOfMonth": 10
}
```

## API reference

Base path: `/api/v1`

### Users

| Method | Path          | Description        |
|--------|---------------|--------------------|
| GET    | `/users`      | List all users     |
| GET    | `/users/{id}` | Get a user by id   |
| POST   | `/users`      | Create a user      |

### Accounts

| Method | Path                                             | Description                                         |
|--------|--------------------------------------------------|-----------------------------------------------------|
| POST   | `/accounts`                                      | Create an account                                   |
| POST   | `/accounts/users`                                | Add a user to an account                            |
| GET    | `/accounts/users/{userId}`                       | List the accounts a user belongs to                 |
| GET    | `/accounts/{accountId}/users/active`             | List an account's active members                    |
| PATCH  | `/accounts/{accountId}/users/{userId}/activate`  | Activate a member                                   |
| PATCH  | `/accounts/{accountId}/users/{userId}/deactivate`| Deactivate a member                                 |
| GET    | `/accounts/access?userId=&accountId=`            | Check whether a user has access to an account       |

### Cards

| Method | Path                               | Description                          |
|--------|------------------------------------|--------------------------------------|
| GET    | `/cards/{id}`                      | Get a card by id                     |
| GET    | `/cards/accounts/{accountId}`      | List all cards of an account         |
| GET    | `/cards/accounts/{accountId}/active` | List active cards of an account    |
| POST   | `/cards`                           | Create a card                        |
| PUT    | `/cards/{id}`                      | Update a card                        |

### Categories

| Method | Path                                    | Description                               |
|--------|-----------------------------------------|-------------------------------------------|
| GET    | `/categories/{id}`                      | Get a category by id                      |
| GET    | `/categories/accounts/{accountId}`      | List all categories of an account         |
| GET    | `/categories/accounts/{accountId}/active` | List active categories of an account    |
| POST   | `/categories`                           | Create a category                         |
| PUT    | `/categories/{id}`                      | Update a category                         |

### Expenses

| Method | Path              | Description                                                      |
|--------|-------------------|------------------------------------------------------------------|
| GET    | `/expenses`       | List all expenses                                                |
| GET    | `/expenses/{id}`  | Get an expense by id                                             |
| POST   | `/expenses`       | Register an expense (creates one record per installment)         |
| PUT    | `/expenses/{id}`  | Update an expense                                                |
| DELETE | `/expenses/{id}`  | Delete an expense                                                |

## Error responses

Errors follow the [RFC 9457 Problem Details](https://www.rfc-editor.org/rfc/rfc9457) format. Validation errors include an `errors` map with the messages for each field:

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Um ou mais campos são inválidos",
  "instance": "/api/v1/expenses",
  "errors": {
    "installmentsNumber": ["Compras parceladas devem ter entre 2 e 120 parcelas"]
  }
}
```

> Validation and error messages returned by the API are in Portuguese (pt-BR).
