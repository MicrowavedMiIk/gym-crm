# Gym CRM

Small Spring Core project for the gym CRM task. No web layer and no database, everything lives in memory.

## Run

Needs Java 17 and Maven.

    mvn clean verify
    mvn -q compile exec:java

`verify` runs the tests and fails if line coverage drops under 80%. `mvn test` already writes the coverage report (`target/site/jacoco/index.html`) and an HTML test report.

## How it is put together

- Config is plain Java (`AppConfig`, `StorageConfig`), beans are found with component scan.
- Each entity has its own `EntityStorage` bean, a `ConcurrentHashMap` plus an id counter. Each DAO gets the right one by its generic type.
- `StorageDataLoader` is a `BeanPostProcessor`. When a storage bean is created it fills it from the JSON file in `storage.init.file` (`application.properties`). A missing section, a bad record or a duplicate id stops the startup.
- All dependencies are injected through constructors (Lombok `@RequiredArgsConstructor`).
- Registration and update rules shared by trainees and trainers live in `ProfileManager`, which both services use.
- Usernames are `First.Last`, with a number added if it is taken (`John.Smith`, `John.Smith1`). The check ignores case and covers both trainees and trainers. Passwords are 10 random letters and digits.

## Updates

`update` saves the whole profile you pass in, so the normal flow is get, change, update. Username and password are managed by the system and are always kept from the stored record, even if the object you pass has other values.

## Thread safety

Storage hands out copies (the models know nothing about this), so changing an object you got back does not change what is stored. Registration (generate username and save) is done under one lock so two people with the same name never get the same username.

Known limitation: `TrainingService.create` checks that the trainee and trainer exist and then saves, and those two steps are not atomic. Nothing can be deleted through the facade for trainers, but a trainee deleted at the same moment could leave a training that points to nobody. A real database with foreign keys would solve this.

## Logging

SLF4J with Logback. Passwords are never logged and `User.toString()` leaves them out.
