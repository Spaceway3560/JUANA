# JUANA

JUANA is a Spring Boot web app that connects students from different Kenyan universities.

## What it does

- Student registration and login
- Profile discovery by university, course, and interests
- Match suggestions based on shared interests and study context
- Direct messaging and inbox management
- Profile editing for students
- Student groups and campus events
- Notifications for messages, groups, and events
- REST API endpoints for integration
- H2 by default, PostgreSQL-ready for deployment

## Run locally

You need Java 17+ and Maven.

```bash
mvn spring-boot:run
```

Open `http://localhost:8080`.

## PostgreSQL option

To run PostgreSQL locally:

```bash
docker compose up -d
```

Then start the app with the `postgres` profile:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

## API

- `POST /api/auth/register`
- `POST /api/auth/login`
- `GET /api/students`
- `GET /api/students/search?q=...`
- `GET /api/students/{id}/matches`
- `PUT /api/students/{id}`
- `GET /api/messages/inbox/{studentId}`
- `POST /api/messages`
