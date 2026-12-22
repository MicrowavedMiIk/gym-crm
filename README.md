# Gym CRM

Gym CRM from the earlier modules, now with a REST API on Spring Boot. Data is stored with Hibernate in PostgreSQL 17.

## Required software

| Component | Version or setting |
|---|---|
| Java | 17 |
| Maven | 3.x |
| Docker | Docker Desktop with Docker Compose |
| PostgreSQL image | `postgres:17-alpine` |
| Database | `gym-db` on port 5432, user `postgres`, password `postgres` |

## Run

Start the database from the project directory and wait until it is healthy:

    docker compose up -d --wait

Create the tables and the training types. This is needed once for a new volume:

    docker compose cp db/schema.sql gym-db:/tmp/schema.sql
    docker compose exec gym-db psql -U postgres -d gym-db -f /tmp/schema.sql

Start the application:

    mvn spring-boot:run

It listens on port 8080.

- Swagger UI: http://localhost:8080/swagger-ui.html

`docker compose down` stops the database. The data stays in the `gym_pgdata` volume.

## Configuration

`compose.yaml` and the application both read `POSTGRES_DB`, `POSTGRES_USER` and `POSTGRES_PASSWORD` from a `.env` file next to `compose.yaml`. Without the file they use the values in the table above. `.env` is listed in `.gitignore` and must not be committed.

The schema is created by hand from `db/schema.sql`, and Hibernate only validates it at start-up. Liquibase can take over the script later.

## Tests

    mvn clean verify

The tests use an in-memory H2 database, so they do not need Docker. They build it from the same `db/schema.sql`. `verify` fails if line coverage drops under 80%. The report is in `target/site/jacoco/index.html`.

## Authentication

Registering a trainee or a trainer and changing a password are the only calls that need no login. Every other call sends the username and password in a standard HTTP Basic `Authorization` header. The task lists them as request fields of the login call. They are sent in the header instead so that passwords never appear in URLs, so `?username=...&password=...` returns 401.

    curl -u Nino.Beridze:abcDEF1234 http://localhost:8080/api/v1/trainees/Nino.Beridze

Missing or wrong credentials give 401 with a `WWW-Authenticate` header. Changing or deleting data that belongs to someone else gives 403.

## Endpoints

| # | Operation | Call | Success |
|---|---|---|---|
| 1 | Register trainee | `POST /api/v1/trainees` | 201 with username and password |
| 2 | Register trainer | `POST /api/v1/trainers` | 201 with username and password |
| 3 | Login | `GET /api/v1/auth/login` | 200 |
| 4 | Change password | `PUT /api/v1/auth/password` | 200 |
| 5 | Get trainee profile | `GET /api/v1/trainees/{username}` | 200 |
| 6 | Update trainee profile | `PUT /api/v1/trainees/{username}` | 200 with the profile |
| 7 | Delete trainee | `DELETE /api/v1/trainees/{username}` | 200 |
| 8 | Get trainer profile | `GET /api/v1/trainers/{username}` | 200 |
| 9 | Update trainer profile | `PUT /api/v1/trainers/{username}` | 200 with the profile |
| 10 | Active trainers not assigned to a trainee | `GET /api/v1/trainees/{username}/unassigned-trainers` | 200 |
| 11 | Replace the trainers of a trainee | `PUT /api/v1/trainees/{username}/trainers` | 200 with the list |
| 12 | Trainee trainings | `GET /api/v1/trainees/{username}/trainings?periodFrom&periodTo&trainerName&trainingType` | 200 |
| 13 | Trainer trainings | `GET /api/v1/trainers/{username}/trainings?periodFrom&periodTo&traineeName` | 200 |
| 14 | Add training | `POST /api/v1/trainings` | 200 |
| 15 | Activate or deactivate trainee | `PATCH /api/v1/trainees/{username}/activation` | 200 |
| 16 | Activate or deactivate trainer | `PATCH /api/v1/trainers/{username}/activation` | 200 |
| 17 | Training types | `GET /api/v1/training-types` | 200 |

Paths use plural nouns and kebab-case, with the version in the path. The two profile update calls also require `username` in the body, as the task lists it. It must match both the path and the logged-in user, otherwise the answer is 403. Other request and response fields follow the task description, with `isActive` as the JSON name of the active flag.

## Idempotency

- `GET` calls change nothing, so they are safe and idempotent. That includes login.
- `PUT` profile updates and trainer assignments are idempotent: repeating the same request leaves the same state.
- Password changes are not safely repeatable: after a successful change, the old password is no longer valid, so repeating the request returns 401.
- `DELETE` removes the trainee and their associated data. After successful deletion, the account no longer exists and its credentials cannot be used again.
- `POST` is not idempotent. Every call creates another profile or training, and a repeated name gets a numbered username (`John.Smith`, `John.Smith1`).
- `PATCH .../activation` is not idempotent, as the task requires. The body says which state is wanted, and asking for the state the account is already in fails with 409 Conflict. A deactivated user can still call it, to switch the account back on; every other call is refused for a deactivated user.

## Errors

Every error has the same JSON shape: `timestamp`, `status`, `error`, `message`, `path`, `transactionId` and, for validation errors, a sorted list of `details` such as `lastName: must not be blank`.

| Status | When |
|---|---|
| 400 | Missing or invalid fields, text longer than 255 characters, unreadable JSON, bad date or number, password shorter than 8 characters |
| 401 | Missing, malformed or wrong credentials, wrong role, deactivated account |
| 403 | The credentials are valid but the data belongs to someone else |
| 404 | Unknown username, training type or URL |
| 405 | Wrong HTTP method |
| 409 | Activation requested for the state the account is already in |
| 500 | Anything unexpected. The message is generic; details go to the log only |

## Logging

Two levels, both written with Logback.

- Transaction level: `TransactionIdFilter` gives every request a transaction id. It always generates a new UUID and ignores any id sent by the client. The id is put in the logging context, so every log line from that request (controller, service, repository) carries it. It is returned in the `X-Transaction-Id` response header and in error bodies, and `TransactionIdFilter.currentTransactionId()` gives it to any downstream call.
- Call level: `RestCallLoggingFilter` writes one line per call with the method, endpoint with query, request body, status and response body. It logs at INFO for 2xx and 3xx, WARN for 4xx and ERROR for 5xx. Swagger pages are skipped.

The `Authorization` header is not logged. The `password`, `oldPassword`, `newPassword`, `dateOfBirth` and `address` fields in request and response bodies are replaced with `***`.

## Data model

- `users`: names, username, password hash and the active flag. A trainee and a trainer each have exactly one user (one-to-one).
- `trainees` and `trainers` point to their user. A trainer also has a specialization.
- `trainee_trainer`: join table for the many-to-many relation between trainees and trainers. The trainee owns it.
- `trainings`: foreign keys to a trainee, a trainer and a training type, plus name, date and duration.
- `training_types`: a fixed list inserted by `db/schema.sql`. The application has no way to change it.

Registration always creates a new user row for the new profile, and no call attaches a second profile to an existing user, so nobody can be both a trainer and a trainee.

Why training types are a separate table: both a trainer's specialization and every training refer to a type, so keeping the names in one place avoids typos and different spellings of the same type, and renaming a type is a single change.

## How it works

- Controllers only translate HTTP to the `GymFacade`. Services hold the rules, repositories talk to Hibernate, and DTO records separate the REST contract from the entities.
- The Basic credentials are read by an argument resolver, so every controller method simply declares a `Credentials` parameter.
- Deactivated accounts cannot authenticate, except for the activation call itself. Unknown usernames cost as much time as wrong passwords, so response time does not reveal which usernames exist.
- Usernames are `First.Last`, with a number added if it is taken. The check ignores case and covers trainees and trainers together. Passwords are 10 random letters and digits and are shown only once, when the profile is created. Only a salted PBKDF2 hash is stored (600,000 iterations by default, set with `security.pbkdf2.iterations`; hashes keep the iteration count they were made with. The tests use 1,000 through a Surefire system property).
- Services use `@Transactional`, with read-only transactions for reads. Registration uses a `TransactionTemplate` inside a lock, so two people with the same name cannot get the same username.
- Deleting a trainee removes their user, their trainings and their trainer assignments in one transaction.
- The training type of a new training is the specialization of its trainer. Trainings cannot be changed or deleted through the API.
- A trainer's specialization is read only in the update call: a value sent by the client is ignored.
- Selecting a trainee loads the trainee, trainers, their users and specializations in one query, and other lazy data uses Hibernate batch fetching.
- Training filters by trainer or trainee name accept a first name, a last name or a full name in either order, ignoring case and extra spaces.
- A trainee profile can only be read by its owner. A trainer profile can be read by any trainer. Everything that changes data or lists private data is limited to the owner. A training can only be added by its trainee or its trainer.
- The list of trainers not assigned to a trainee only contains active trainers.
- Changing the list of trainers replaces it. If one username does not exist, nothing is changed.
