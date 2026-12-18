# Gym CRM

Gym CRM from the Spring Core module, now storing its data with Hibernate in an H2 database.

## Run

Needs Java 17 and Maven.

    mvn clean verify
    mvn -q compile exec:java

`verify` runs the tests and fails if line coverage drops under 80%. The report is in `target/site/jacoco/index.html`. The demo (`GymCrmApplication`) walks through the main operations and prints the results.

The database is in memory, so everything is gone when the application stops. The connection settings are in `application.properties`; a `gym-crm.properties` file in the working directory overrides them.

## Data model

- `users`: names, username, password hash and the active flag. A trainee and a trainer each have exactly one user (one-to-one).
- `trainees` and `trainers` point to their user. A trainer also has a specialization.
- `trainee_trainer`: join table for the many-to-many relation between trainees and trainers. The trainee owns it.
- `trainings`: foreign keys to a trainee, a trainer and a training type, plus name, date and duration.
- `training_types`: a fixed list loaded from `import.sql` when the schema is created. The application has no way to change it.

Why training types are a separate table: both a trainer's specialization and every training refer to a type, so keeping the names in one place avoids typos and different spellings of the same type, and renaming a type is a single change.

## How it works

- Every operation except creating a profile takes `Credentials` and checks the username and password first. Trainee-only and trainer-only operations also check the role.
- Deactivated accounts cannot authenticate. The one exception is the activate/de-activate switch itself, so a deactivated user can turn the account back on. `credentialsMatch` is `false` for a deactivated account.
- Unknown usernames cost as much time as wrong passwords (`PasswordHasher.consumeTime`), so response time does not reveal which usernames exist.
- Usernames are `First.Last`, with a number added if it is taken. The check ignores case and covers trainees and trainers together. Passwords are 10 random letters and digits and are shown only once, when the profile is created. Only a salted PBKDF2 hash is stored (600,000 iterations by default, set with `security.pbkdf2.iterations`; hashes keep the iteration count they were made with, so changing it never locks anyone out. The tests run with 1,000 through a Surefire system property).
- Services use `@Transactional`, with read-only transactions for reads. Registration uses a `TransactionTemplate` inside a lock, so two people with the same name cannot get the same username.
- Deleting a trainee removes their user, their trainings and their trainer assignments in one transaction.
- Selecting a trainee loads the trainee, trainers, their users and specializations in one query; everything else lazy uses Hibernate batch fetching (`hibernate.default_batch_fetch_size`), so there is no query per trainer.
- `User`, `Trainee` and `Trainer` compare by id, so the trainer set behaves correctly even with different instances of the same row.
- Training filters by trainer or trainee name accept a first name, a last name or a full name ("Levan Kapanadze" or "Kapanadze Levan"), ignoring case and extra spaces.
- Selecting a profile needs credentials of the same role as the profile: a trainee's credentials select trainee profiles and a trainer's select trainer profiles. Any trainee may look up any trainee by username (and likewise for trainers); everything that changes or lists private data is limited to the owner.
- Services return plain DTO records, so nothing lazy leaks out of a transaction and password hashes never leave the service layer.

## Behaviour worth knowing

- Update replaces the whole editable profile (names, date of birth, address for trainees; names and specialization for trainers). Username and password cannot be changed that way.
- Activate/de-activate is a switch: every call flips the flag and returns the new state.
- Changing the list of trainers replaces it. If one username does not exist, nothing is changed.
- A trainee can only delete or list the trainings of their own profile. A training can only be added by its trainee or its trainer.

## Logging

SLF4J with Logback. Passwords and hashes are never logged, and `Credentials.toString()` leaves the password out.
