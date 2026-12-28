# Fitness Tracker

[![CI](https://github.com/PranavSL/fitness-tracker-microservices/actions/workflows/ci.yml/badge.svg)](https://github.com/PranavSL/fitness-tracker-microservices/actions/workflows/ci.yml)

Track what you eat and how you train in one place. Take a photo of your plate to estimate its calories and macros, log your workouts, and see what is left for the day. The backend is a set of Spring Boot microservices, the frontend is React.

## Demo

https://github.com/user-attachments/assets/f4a9cf0b-3fe5-4b0e-b534-0d67a34d1972



![Daily view with calories, protein, meals and workouts](docs/today.png)

## How it works

```mermaid
flowchart LR
    UI[React frontend] -->|sign in, PKCE| KC[Keycloak]
    UI -->|JWT| GW[API gateway]
    GW --> US[User service]
    GW --> AS[Activity service]
    GW --> AI[AI service]
    GW --> NS[Nutrition service]
    US --> PG[(PostgreSQL)]
    AS --> M1[(MongoDB)]
    AS -->|activity-events| K{{Kafka}}
    K --> AI
    K --> NS
    NS --> G
    NS --> M3[(MongoDB)]
    AI --> G[Gemini API]
    AI --> M2[(MongoDB)]
    K -.-> DLT{{activity-events.DLT}}
```

1. The gateway checks the Keycloak token, creates the user profile on the first request, and passes the user id on to the services.
2. The activity service saves the workout, publishes it to Kafka and answers right away.
3. The AI service reads the event, asks Gemini for feedback and stores the result. The frontend polls until it is there.
4. The nutrition service reads the same event and adds the burned calories to the daily view.
5. For a meal, the nutrition service sends the photo or description to Gemini and returns an estimate. The user corrects and confirms it before anything is saved.

The services find each other through Eureka and get their settings from a Spring Cloud Config server.

## Run it

You need Docker.

```bash
cp .env.example .env    # optional: add a Gemini API key
docker compose up --build
```

The first build downloads all dependencies and takes a while. Once the containers are up, the services need about a minute to find each other.

| What | Where | Login |
|---|---|---|
| App | http://localhost:5173 | `demo` / `demo`, or register |
| Eureka dashboard | http://localhost:8761 | |
| Keycloak admin | http://localhost:8181 | `admin` / `admin` |

Without a Gemini key you can log meals and workouts by hand, but there are no photo estimates and only generic feedback. These logins are for local use only.

## Tests

```bash
cd "Microservice Fitness/Fitness/activityservice"
./mvnw test
```

This works the same way in every service. Docker must be running, otherwise the Testcontainers tests are skipped. They cover PostgreSQL (including the schema migration), MongoDB and Kafka. The AI service's retry and dead-letter handling runs against an embedded Kafka broker. GitHub Actions runs everything on each push.

## Design decisions

- **Kafka between activity and AI service.** Gemini can take seconds or be down. Saving a workout doesn't depend on it.
- **Retries, then a dead-letter topic.** A failed AI call is retried twice with growing pauses. After that the user gets generic feedback, and the event is kept in `activity-events.DLT` so it can be replayed. Rejected requests, such as a wrong API key, are not retried.
- **Safe redelivery.** Feedback is stored under the activity's id, so processing an event twice overwrites instead of duplicating.
- **The user id comes from the token.** The gateway overwrites any `X-User-ID` header sent by a client. The services behind it trust that header, so Docker Compose doesn't publish their ports.
- **AI answers are checked before use.** A meal estimate is rejected if its calories don't match its macros, or if a food has more nutrients than weight. Estimates come with a range, because a photo can't show oil or the exact portion.
- **Java does the maths.** The daily numbers are calculated in code. The AI only words the tip, and a tip with a number it wasn't given is replaced by a rule-based one.
- **One event, two readers.** Workouts reach the daily view through the existing Kafka topic, so the activity service didn't have to change. The activity id is the key, so a repeated event counts once.
- **Photos are not stored.** The browser shrinks them and removes metadata such as the location. They are sent to Gemini for the estimate and kept in memory only.
- **No passwords in the app.** Keycloak stores the credentials. The user service only keeps profile data.

### Known limits

- Meal estimates are rough. Their accuracy has not been measured yet.
- An activity is saved before it is published. If Kafka is down at that moment, the activity is kept but gets no feedback. An outbox table would close that gap.
- The frontend polls for feedback. Server-sent events would avoid the extra requests.

## Tech stack

Java 21, Spring Boot 3.5, Spring Cloud (Gateway, Config, Eureka), Kafka, PostgreSQL, MongoDB, Keycloak, Flyway, React 19, Material UI, JUnit, Testcontainers, Docker, GitHub Actions
