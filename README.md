# TaskFlow
REST API for personal task management, built as a learning and portfolio project.
Projects and tasks are isolated per user: every request is authorized by a JWT
and scoped to the authenticated owner.

## Stack

- Java 21, Spring Boot 4.2
- Spring Security with stateless JWT authentication (HS384, jjwt 0.12.6)
- Spring Data JPA / Hibernate (`ddl-auto: validate`)
- PostgreSQL 16 with Flyway migrations
- Maven wrapper

## Features

- email/password login issuing a JWT (1 hour lifetime)
- projects: create, list, get by id
- tasks: create and list within a project, get/update/delete by id
- ownership isolation: foreign resources return `404`, not `403`
- duplicate project name per owner returns `409`
- consistent JSON error format for `400`, `401`, `403`, `404`, `409`
- timestamps are always serialized in UTC (`Z`)

## Requirements

- JDK 21
- Docker with Compose

## Getting started

```bash
cp .env.sample .env
```

Generate a secret for signing tokens (HS384 needs at least 48 bytes):
```bash
openssl rand -base64 48
```

Put the result into `JWT_SECRET` in `.env`. The file must stay in the repository root:
the `local` profile imports it via `spring.config.import`.

Start the database and the application:

```bash
docker compose up -d --wait
./mvnw spring-boot:run
```

The API is available at http://localhost:8080/, PostgreSQL is exposed on `localhost:5433`.

## Configuration

| Variable            | Description                                   |
|---------------------|-----------------------------------------------|
| `POSTGRES_DB`       | database name                                 |
| `POSTGRES_USER`     | database user                                 |
| `POSTGRES_PASSWORD` | database password                             |
| `JWT_SECRET`        | base64-encoded signing key, at least 48 bytes |

Defaults live in `.env.sample`; `.env` is git-ignored.

## Test users

Seeded by `V2__seed.sql`:

| Email              | Password   | Role  |
|--------------------|------------|-------|
| `admin@test.local` | `qwerty`   | ADMIN |
| `user@test.local`  | `password` | USER  |

## API

All endpoints except login require `Authorization: Bearer <token>`.

| Method   | Path                              | Description                  |
|----------|-----------------------------------|------------------------------|
| `POST`   | `/api/auth/login`                 | obtain a JWT                 |
| `POST`   | `/api/projects`                   | create a project             |
| `GET`    | `/api/projects`                   | list own projects            |
| `GET`    | `/api/projects/{id}`              | get own project              |
| `POST`   | `/api/projects/{projectId}/tasks` | create a task in own project |
| `GET`    | `/api/projects/{projectId}/tasks` | list tasks of own project    |
| `GET`    | `/api/tasks/{id}`                 | get own task                 |
| `PATCH`  | `/api/tasks/{id}`                 | update own task              |
| `DELETE` | `/api/tasks/{id}`                 | delete own task              |

Errors use a single shape:

```json
{"status":404,"error":"Not Found","message":"Task not found: 42"}
```

## Example

```fish
set TOKEN (curl -s -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"user@test.local","password":"password"}' \
  | sed -E 's/.*"token":"([^"]+)".*/\1/')

set AUTH "Authorization: Bearer $TOKEN"

curl -s -X POST http://localhost:8080/api/projects -H $AUTH \
  -H 'Content-Type: application/json' -d '{"name":"Work"}'

curl -s -X POST http://localhost:8080/api/projects/1/tasks -H $AUTH \
  -H 'Content-Type: application/json' \
  -d '{"title":"Write API tests","priority":"HIGH"}'

curl -s -X PATCH http://localhost:8080/api/tasks/1 -H $AUTH \
  -H 'Content-Type: application/json' -d '{"status":"IN_PROGRESS"}'
```

## Project structure

Package by feature:
```
com.github.rglroguelike.taskflow
├── common      # shared errors and exception handling
├── project     # project entity, repository, service, controller
├── security    # JWT service, filter, security configuration
├── task        # task entity, repository, service, controller
└── user        # user entity and repository
```

## Testing

Black-box API tests live in a separate repository: `taskflow-qa`. The suite runs against a live instance of this application.

## Known limitations

- lists are not paginated
- project names are case-sensitive (`Work` and `work` are different projects)
- a task description cannot be reset to `null` via `PATCH`: `null` means "leave unchanged"
- any authenticated user may assign any registered user as an assignee
- concurrent creation of a project with a duplicate name may surface as `500` instead of `409` (the database constraint
  still protects data integrity)
- no refresh tokens; the JWT expires after 1 hour