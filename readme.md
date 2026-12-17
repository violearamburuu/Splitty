# Splitty

![CI](https://github.com/violearamburuu/Splitty/actions/workflows/ci.yml/badge.svg)

A REST API for splitting shared expenses among groups: track who paid for what, compute everyone's balance, and get a short list of payments to settle up.

## Live demo

🚧 The live demo is currently offline and will be back soon. In the meantime, you can [run it locally](#quick-start).

## Features

- **Groups** — create, update and delete groups, manage their members, and transfer ownership. Members can only leave, and groups can only be deleted, once balances are settled.
- **Expenses with custom splits** — record an expense paid by one member and split it among the group in any amounts (not just evenly). Shares must add up to the total, and every debtor must belong to the group.
- **Balance calculation** — compute each member's net position (who is owed, who owes).
- **Debt simplification** — given the balances, compute a short list of transfers that settles everyone up, avoiding redundant back-and-forth payments. [How it works](docs/debt-simplification.md).
- **Settlements** — record real payments between members to square up debts.
- **JWT authentication** — stateless auth; passwords hashed with BCrypt, protected endpoints require a bearer token.
- **Per-group authorization** — only members can see a group's data, and only its owner can manage it.
- **Consistent errors** — clear status codes (400, 401, 403, 404, 409) with a JSON message. [Error format](docs/api.md#errors).

## Tech stack

| Area | Technology |
|------|-----------|
| Language | Java 25 (LTS) |
| Framework | Spring Boot 4.1 (Web, Data JPA, Security, Validation) |
| Persistence | PostgreSQL, Hibernate (JPA) |
| Auth | JWT (jjwt), BCrypt |
| Testing | JUnit 5, Mockito |
| Build | Maven |
| Containerization | Docker, Docker Compose |
| CI | GitHub Actions |
| Deployment | Render |

## Quick start

Run the app and a PostgreSQL database together in containers. Requires [Docker](https://www.docker.com/products/docker-desktop).

Create a `.env` file in the project root with the required secrets (it's ignored by Git):

```
DB_PASSWORD=yourpassword
JWT_SECRET=your-long-secret-key-at-least-32-characters
```

Then:

```bash
docker compose up --build
```

The API will be available at `http://localhost:8081`. Keep `--build` after code changes, otherwise Docker runs the previously built image.

To run it without Docker, see [Development](docs/development.md).

## Pending

**Features**

- Web UI
- Recording an expense paid by another member
- Editing expenses
- Password reset and account management
- Pagination for expense and settlement lists
- Integration tests for the controllers, security rules and repositories

**Known issues**

- Request bodies aren't validated: missing fields, invalid emails and empty passwords aren't rejected cleanly
- Amounts with more than two decimals are accepted, so rounding can make shares stop adding up to the total
- Emails are case-sensitive, so `Ana@test.com` and `ana@test.com` count as different users
- Adding the same member twice at the same moment can create a duplicate membership
- Deleting an old expense or settlement can leave a former member with an unsettled balance
- Errors raised by Spring itself, such as malformed JSON, use a different JSON format
- Login response time can reveal whether an email is registered
- With Docker Compose, the app can start before PostgreSQL is ready and exit on the first run
- Registering the same email twice at the same moment returns a 500 instead of a 409
- Any failure while authenticating a token, even a database outage, returns a 401 and isn't logged
- Calculating balances runs one extra query per expense, so it gets slower as a group's history grows
- SQL logging and automatic schema updates (`ddl-auto=update`) are enabled in every environment, and there are no database migrations
- Unused code: `CreateUserRequest` and `UserService.deleteUser`

## Documentation

- [API reference](docs/api.md): endpoints, permissions and an example flow
- [Architecture decisions](docs/architecture.md): the main design choices and why they were made
- [Debt simplification](docs/debt-simplification.md): the settle-up algorithm, with a worked example
- [Development](docs/development.md): local setup, testing and trying the API by hand
