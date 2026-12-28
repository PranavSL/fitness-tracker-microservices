# Fitness Tracker

[![CI](https://github.com/PranavSL/fitness-tracker-microservices/actions/workflows/ci.yml/badge.svg)](https://github.com/PranavSL/fitness-tracker-microservices/actions/workflows/ci.yml)

Log a workout and get AI feedback on it. The backend is a set of Spring Boot microservices, the frontend is React.

![Activity overview](docs/activities.png)

## How it works

```mermaid
flowchart LR
    UI[React frontend] -->|sign in, PKCE| KC[Keycloak]
    UI -->|JWT| GW[API gateway]
    GW --> US[User service]
    GW --> AS[Activity service]
    GW --> AI[AI service]
    US --> PG[(PostgreSQL)]
    AS --> M1[(MongoDB)]
    AS -->|activity-events| K{{Kafka}}
    K --> AI
    AI --> G[Gemini API]
    AI --> M2[(MongoDB)]
    K -.-> DLT{{activity-events.DLT}}
```

1. The gateway checks the Keycloak token, creates the user profile on the first request, and passes the user id on to the services.
2. The activity service saves the workout, publishes it to Kafka and answers right away.
3. The AI service reads the event, asks Gemini for feedback and stores the result. The frontend polls until it is there.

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

Without a Gemini key the app works, but shows generic feedback. These logins are for local use only.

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
- **No passwords in the app.** Keycloak stores the credentials. The user service only keeps profile data.

### Known limits

- An activity is saved before it is published. If Kafka is down at that moment, the activity is kept but gets no feedback. An outbox table would close that gap.
- The frontend polls for feedback. Server-sent events would avoid the extra requests.

## Tech stack

Java 21, Spring Boot 3.5, Spring Cloud (Gateway, Config, Eureka), Kafka, PostgreSQL, MongoDB, Keycloak, Flyway, React 19, Material UI, JUnit, Testcontainers, Docker, GitHub Actions
