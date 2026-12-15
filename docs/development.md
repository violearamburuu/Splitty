# Development

[← Back to the readme](../readme.md)

## Running locally

### Option A — Docker Compose (recommended)

Runs the app and a PostgreSQL database together in containers. Requires [Docker](https://www.docker.com/products/docker-desktop).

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

### Option B — run against a local PostgreSQL

Requires Java 25, Maven, and a running PostgreSQL instance with a database named `splitty`.

Set the following environment variables (in your run configuration or shell):

```
DB_USERNAME=postgres
DB_PASSWORD=yourpassword
JWT_SECRET=your-long-secret-key-at-least-32-characters
```

Then:

```bash
mvn spring-boot:run
```

The API will be available at `http://localhost:8080`.

The app reads its datasource URL from `SPRING_DATASOURCE_URL` and falls back to `jdbc:postgresql://localhost:5432/splitty` if it isn't set.

## Testing

Unit tests cover the service layer, including the balance calculation and debt-simplification algorithm, using JUnit 5 and Mockito (repositories are mocked, so no database is required). The exception handler is tested with MockMvc, checking the status and body of the responses.

```bash
mvn test
```

Tests run automatically via GitHub Actions on pushes and pull requests to `main`.

## Trying the API

Open [`requests.http`](../requests.http) in IntelliJ and run the requests in order. It covers the full flow, and saves the tokens and IDs that later requests need. Set `@baseUrl` at the top to match the port you're using.
