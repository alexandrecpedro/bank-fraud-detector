# AGENTS.md

Bank fraud detection REST API (AI study project): Java 25, Spring Boot, Weka (J48), PostgreSQL, Flyway, Maven Wrapper.

## Running

Prerequisites: JDK 25 and Docker.

```sh
cp -n .env.example .env        # does not overwrite an existing .env; fill FRAUD_INITIAL_ADMIN_* to be able to log in (README)
docker compose up -d --wait    # PostgreSQL and Mailpit (http://localhost:8025)
./mvnw spring-boot:run         # or: docker compose --profile app up -d --wait (not both, same port)
```

- Swagger: http://localhost:8080/swagger-ui.html; health: `/actuator/health`
- Build and tests: use `.claude/scripts/mvn-quiet.sh <goals>` (prints only the result and the failures), e.g. `test`, `verify`, `test -Dtest=FooTest -Djacoco.skip=true`. Both `test` and `verify` need Docker.

## Architecture (`com.ai.ml.weka.fraud`)

- `domain`: models and exceptions in plain Java; `model` has the `analysis`, `paging`, `report`, `throttling`, `training` and `user` subpackages; `rule` has the fraud rules.
- `application`: services and ports; `port.in` has the use case interfaces and `port.out` the interfaces that `infrastructure` implements; does not depend on `infrastructure`.
- Controllers and runners depend on `port.in`, never on a concrete service.
- `infrastructure`: Weka, JPA, configuration, monitoring; implements the ports. `persistence` has the `analysis`, `evaluation` and `training` subpackages; `report` has the OpenPDF generator.
- `presentation.rest`: `controller` (endpoints), `request` and `response` (DTOs), `exception` (error handling), `security` (access token authentication, IP rate limit, `SecurityConfig`, 401/403/429 handlers), `documentation` (OpenAPI config and reusable annotations).

## Conventions

- Clean Code, SOLID and Clean Architecture.
- Code, messages and OpenAPI in English.
- Ports are prefixed with `I`; constructor injection with `private final`.
- Enum type names are prefixed with `E` (`EOrigin`, `EFraudLabel`); fields and variables do not take the prefix (`origin`).
- `record` for domain and DTOs; invariants in the compact constructor.
- SLF4J logs with `{}`, no secrets.
- Never commit `.env`.
- The user writes the code unless they ask otherwise: show one file at a time and check it afterwards.

## Area rules

Read the file of the area before changing it. Claude Code loads them by path on its own.

| Area | File in `.claude/rules/` |
|---|---|
| Training data, Weka, evaluation | `training-model.md` |
| Fraud rules and verdict | `fraud-rules.md` |
| Endpoints, errors, filters, report | `rest-api.md` |
| JPA, Flyway, history | `persistence.md` |
| Tests and architecture rules | `testing.md` |
| Maven, Docker, CI, coverage | `build-and-docker.md` |

Keep this file short: a new convention goes into the rule file of its area.
