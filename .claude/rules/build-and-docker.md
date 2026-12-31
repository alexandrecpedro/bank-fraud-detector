---
paths:
  - "pom.xml"
  - "Dockerfile"
  - "docker-compose.y*ml"
  - ".dockerignore"
  - ".env.example"
  - ".github/**"
---

# Build and Docker

- Without the profile only PostgreSQL and Mailpit (local SMTP server) start; host ports are bound to `127.0.0.1` and set by `APP_PORT` (default 8080), `DB_PORT` (default 5432), `MAIL_PORT` (default 1025) and `MAIL_UI_PORT` (default 8025).
- The application needs `FRAUD_CLIENT_API_KEY_HASH` and `FRAUD_ADMIN_API_KEY_HASH` at startup: the `app` service receives them from `.env`, and `.env.example` holds only placeholders.
- The `app` healthcheck calls `/actuator/health` through bash, because the JRE image has no `curl` or `wget`.
- Versions are managed by Spring Boot; the ones pinned because of a CVE have a comment in `pom.xml`.
- Vulnerabilities: `NVD_API_KEY=<key> ./mvnw verify -Psecurity`
- Coverage: `./mvnw verify` fails below 90% line or 80% branch coverage (JaCoCo); report in `target/site/jacoco/index.html`.
