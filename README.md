# Tennis API — Spring Boot 4 · JWT · Flyway · PostgreSQL

![Java 25](https://img.shields.io/badge/Java-25-orange)
![Spring Boot 4](https://img.shields.io/badge/Spring%20Boot-4.0-6db33f)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Flyway-336791)
![Tests](https://img.shields.io/badge/tests-JUnit%205%20·%20Mockito%20·%20MockMvc-25a162)

REST API that manages **tennis players**, their **ATP-style ranking** and **tournaments**.
Built while following Dyma's Spring Boot course, then used as my sandbox to practise every layer of a
production Spring application: REST design, JPA, database migrations, security, tests, logging and Docker.

## Architecture

```mermaid
flowchart LR
    C[Client / Swagger UI] -->|JSON · Bearer JWT| SEC

    subgraph APP[tennis API · Spring Boot · port 8081]
        direction TB
        SEC[Spring Security<br/>JWT resource server · roles]
        CTRL[Controllers<br/>players · tournaments · accounts · healthcheck]
        SVC[Services<br/>PlayerService · TournamentService<br/>RegistrationService · RankingCalculator]
        REPO[Spring Data JPA repositories]
        SEC --> CTRL --> SVC --> REPO
    end

    REPO --> DB[(PostgreSQL<br/>Flyway migrations)]
    APP -.->|GELF / UDP logs| GL[Graylog<br/>+ MongoDB + Elasticsearch]
```

```
src/main/java/feusap/example/tenis/
├── web/          REST controllers + one @RestControllerAdvice per resource (error → JSON + HTTP status)
├── service/      business rules, ranking calculation, tournament registration, domain exceptions
├── repository/   JPA entities (Player, Tournament, User, Role), repositories, entity ↔ DTO mappers
├── security/     JWT encoding/decoding, SecurityFilterChain, UserDetailsService backed by the database
└── *.java        API records (Player, PlayerToCreate, PlayerToUpdate, Rank, Error…)
```

## Features

**Players**
- CRUD on `/players`, players exposed through a public UUID.
- **Ranking recomputed automatically** on every create, update or delete: `RankingCalculator` sorts all players
  by points and reassigns ranks 1..n.
- Duplicate players are rejected (unique constraint in the database + `PlayerAlreadyExistsException` → `400`).

**Tournaments**
- CRUD on `/tournaments` (name, dates, prize money, capacity); the Grand Slam tournaments are seeded by a migration.
- `RegistrationService` registers a player to a tournament and rejects the request if the tournament does not
  exist, is full, the player does not exist, or is already registered (many-to-many `player_tournament`).

**Security**
- `POST /accounts/login` → signed JWT (24 h) containing the user's roles; users and roles live in PostgreSQL,
  passwords hashed with BCrypt.
- Stateless API: `GET` routes need `ROLE_USER`, write routes (`POST`, `PUT`, `DELETE`) need `ROLE_ADMIN`,
  Actuator is admin-only, Swagger and the health check are public.
- Security headers: Content-Security-Policy, `X-Frame-Options: DENY`, Permissions-Policy.

**Operations**
- Database schema versioned with **Flyway**, with separate seed data for `dev`, `prod` and `test`
  (`db/migrations/{common,dev,prod,test}`).
- Maven profiles `dev` / `prod` select the Spring profile at build time.
- Structured logs sent to **Graylog** over GELF (Docker Compose stack provided), SQL query logging with
  `datasource-proxy` in dev.
- `open-in-view` disabled, Actuator `health` and `metrics` exposed.
- OpenAPI documentation with a bearer-token security scheme.
- Two-stage Docker image (Maven + JDK 25 → JRE 25) running as a non-root user.

## Data model

```mermaid
erDiagram
    PLAYER }o--o{ TOURNAMENT : "registered in (player_tournament)"
    DYMA_USER }o--o{ DYMA_ROLE : "has (dyma_user_role)"
    PLAYER {
        uuid identifier
        varchar last_name
        varchar first_name
        date birth_date
        int points
        int rank
    }
    TOURNAMENT {
        uuid identifier
        varchar name "unique"
        date start_date
        date end_date
        int prize_money
        smallint capacity
    }
```

## Run it locally

Requirements: Java 25, Docker.

```bash
# PostgreSQL
docker compose -f src/main/docker/postgresql.yml up -d

# Optional: Graylog stack for centralised logs (UI on http://localhost:9000)
docker compose -f src/main/docker/graylog.yml up -d

# API with the dev profile (dev seed data: players + users)
./mvnw spring-boot:run -Pdev
```

- Swagger UI: http://localhost:8081/swagger-ui/index.html
- Health check: http://localhost:8081/healthcheck

```bash
# Sign in with a user seeded by the dev migrations, then call the API with the token
TOKEN=$(curl -s -X POST http://localhost:8081/accounts/login \
  -H "Content-Type: application/json" \
  -d '{"login":"<login>","password":"<password>"}' | jq -r .token)

curl http://localhost:8081/players -H "Authorization: Bearer $TOKEN"
```

## Tests

```bash
./mvnw test
```

| Level | What is tested | Tools |
|---|---|---|
| Unit | `PlayerService`, `TournamentService`, `RegistrationService` (ranking, error cases, registration rules) | JUnit 5, Mockito, AssertJ |
| Web slice | Controllers: JSON mapping, HTTP status codes, error handlers | `@WebMvcTest`, `MockMvcTester` |
| Integration | Services against a real schema built by Flyway | `@SpringBootTest`, H2 in PostgreSQL mode |
| End to end | Full HTTP round trips on a random port | `@SpringBootTest(RANDOM_PORT)`, `TestRestTemplate` |

## Docker

```bash
docker build -t tennis-api .
docker run -p 8081:8081 \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://<host>:5432/<db> \
  -e SPRING_DATASOURCE_USERNAME=<user> -e SPRING_DATASOURCE_PASSWORD=<password> \
  -e JWT_BASE64SECRET=$(openssl rand -base64 64) \
  tennis-api
```

## Tech stack

Java 25 · Spring Boot 4 · Spring Web MVC · Spring Data JPA · Spring Security (OAuth2 resource server, JWT) ·
Jakarta Validation · Flyway · PostgreSQL · H2 · springdoc-openapi · Actuator · Logback + GELF · Graylog ·
datasource-proxy · JUnit 5 · Mockito · AssertJ · MockMvc · Maven · Docker
