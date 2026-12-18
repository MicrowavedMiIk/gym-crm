# Gym CRM

Small Spring Core project for the gym CRM task. No web layer and no database, everything lives in memory.

## Run

Needs Java 17 and Maven.

    mvn clean verify
    mvn -q compile exec:java

`verify` runs the tests and fails if line coverage drops under 80%. The report is in `target/site/jacoco/index.html`.

## How it is put together

- Config is plain Java (`AppConfig`, `StorageConfig`), beans are found with component scan.
- Each entity has its own `EntityStorage` bean, a `ConcurrentHashMap` plus an id counter. The DAOs get the right one with `@Qualifier`.
- `StorageDataLoader` is a `BeanPostProcessor`. When a storage bean is created it fills it from the JSON file in `storage.init.file` (`application.properties`). A missing section, a bad record or a duplicate id stops the startup.
- Services get their DAOs through setters. `GymFacade` takes the three services in its constructor.
- Usernames are `First.Last`, with a number added if it is taken (`John.Smith`, `John.Smith1`). The check ignores case and covers both trainees and trainers. Passwords are 10 random letters and digits.

## Updates

`update` saves the whole profile you pass in, so the normal flow is get, change, update. Username and password are managed by the system and are always kept from the stored record, even if the object you pass has other values.

## Thread safety

Storage hands out copies, so changing an object you got back does not change what is stored. Registration (generate username and save) is done under one lock so two people with the same name never get the same username.

Known limitation: `TrainingService.create` checks that the trainee and trainer exist and then saves, and those two steps are not atomic. Nothing can be deleted through the facade for trainers, but a trainee deleted at the same moment could leave a training that points to nobody. A real database with foreign keys would solve this.

## Logging

SLF4J with Logback. Passwords are never logged and `User.toString()` leaves them out.
