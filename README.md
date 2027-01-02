# Bank Fraud Detector

[![CI](https://github.com/alexandrecpedro/bank-fraud-detector/actions/workflows/ci.yml/badge.svg)](https://github.com/alexandrecpedro/bank-fraud-detector/actions/workflows/ci.yml)

REST API that classifies bank transactions as fraudulent or legitimate using a Weka J48 decision tree combined with business rules, and keeps a searchable history of every analysis.

> Study project. The training data is fictitious and very small, so predictions have no statistical value.

## Features

- Real-time classification of a transaction by amount and origin
- Fraud probability for every prediction, with a configurable decision threshold
- Fraud rules (amount limit and card testing), with the reasons of every verdict
- Analysis history with filters, pagination and sorting
- Background model training; a failed retraining keeps the previous model
- Model evaluation with cross-validation (accuracy, precision, recall, F1, PR-AUC), compared with a `ZeroR` baseline
- Evaluation history, to follow the model across trainings
- PDF report with the latest evaluation, totals and recent analyses
- Training data from ARFF or CSV files, imported into PostgreSQL before training
- User login with short-lived access tokens, `CLIENT` and `ADMIN` roles; unlisted routes are denied
- Rate limits per client IP and per login, and account lock after repeated failures
- Errors as `ProblemDetail`, health check, metrics and OpenAPI documentation

---

## Architecture

Hexagonal (ports and adapters): the application core depends only on interfaces, so Weka, JPA, mail and token libraries can be replaced without touching the use cases.

Read it from top to bottom: a request comes in, is checked, is handled by the business core and only then reaches the technology.

```mermaid
flowchart TB
    subgraph people["👥 Who uses it"]
        client(["🧑 Client<br/>checks transactions"])
        admin(["🧑‍💼 Admin<br/>trains the model,<br/>reads history and reports"])
    end

    subgraph gate["🛡️ 1. Security gate"]
        direction LR
        limit["🚦 Too many requests<br/>from one address?"] --> token["🎫 Valid login<br/>token?"] --> role["🔑 Allowed for<br/>this role?"]
    end

    subgraph api["🚪 2. Front door: REST API"]
        controllers["Receives the request<br/>and returns the answer"]
    end

    subgraph core["🧠 3. Core: the business, with no vendor technology"]
        direction LR
        inputPorts{{"Input ports<br/>what the system can do"}} --> services["⚙️ Services<br/>coordinate each task"]
        services --> rules["📏 Domain<br/>fraud rules and verdict"]
        services --> outputPorts{{"Output ports<br/>what the system needs"}}
    end

    subgraph tools["🔌 4. Adapters: the technology, replaceable"]
        weka["🤖 Weka J48<br/>decision tree"]
        jpa["🗂️ JPA and Flyway<br/>read and write data"]
        pdf["📄 OpenPDF<br/>builds the report"]
        crypto["🔐 JWT and Argon2<br/>tokens and hashes"]
        mail["✉️ SMTP<br/>sends reset codes"]
    end

    subgraph outside["🗄️ 5. Where things are kept or sent"]
        database[("🐘 PostgreSQL")]
        keys[("🗝️ Secret key files")]
        mailbox["📬 Mail server<br/>Mailpit in development"]
    end

    people ==>|"sends a request"| gate
    gate ==>|"only if every check passes"| api
    api ==>|"asks for a task"| core
    core ==>|"uses, through output ports"| tools
    jpa --> database
    crypto --> keys
    mail --> mailbox

    classDef person fill:#1d4ed8,stroke:#1e3a8a,color:#ffffff
    classDef guard fill:#b91c1c,stroke:#7f1d1d,color:#ffffff
    classDef door fill:#c2410c,stroke:#7c2d12,color:#ffffff
    classDef brain fill:#15803d,stroke:#14532d,color:#ffffff
    classDef port fill:#bbf7d0,stroke:#15803d,color:#14532d
    classDef adapter fill:#6d28d9,stroke:#4c1d95,color:#ffffff
    classDef store fill:#334155,stroke:#0f172a,color:#ffffff

    class client,admin person
    class limit,token,role guard
    class controllers door
    class services,rules brain
    class inputPorts,outputPorts port
    class weka,jpa,pdf,crypto,mail adapter
    class database,keys,mailbox store

    style people fill:#dbeafe,stroke:#1d4ed8,color:#1e3a8a
    style gate fill:#fee2e2,stroke:#b91c1c,color:#7f1d1d
    style api fill:#ffedd5,stroke:#c2410c,color:#7c2d12
    style core fill:#dcfce7,stroke:#15803d,color:#14532d
    style tools fill:#ede9fe,stroke:#6d28d9,color:#4c1d95
    style outside fill:#e2e8f0,stroke:#334155,color:#0f172a
```

| Color | Block | In plain words |
|---|---|---|
| 🟦 Blue | Who uses it | The people who send requests |
| 🟥 Red | Security gate | Three checks in a row; failing one stops the request (`429`, `401`, `403`) |
| 🟧 Orange | Front door | The only way in: the HTTP API |
| 🟩 Green | Core | The business decisions; it only knows interfaces (ports) |
| 🟪 Purple | Adapters | The tools that do the technical work and can be swapped |
| ⬛ Gray | Storage and mail | Where data is kept and where messages go |

Public routes, such as login and health, skip the token and role checks. See [docs/architecture.md](docs/architecture.md) for the request lifecycle, every port and its adapter, the login and token renewal sequences and the package tree.

---

## Tech stack

**Core:** Java 25 · Spring Boot 4 · Spring Security · Weka (J48) · OpenPDF

**Data:** PostgreSQL 18 · Flyway · Spring Data JPA / Hibernate

**API and observability:** springdoc-openapi · Spring Boot Actuator · Micrometer

**Tests and delivery:** JUnit 5 · Mockito · AssertJ · Testcontainers · ArchUnit · JaCoCo · Maven · Docker · GitHub Actions

---

## Database

The schema is versioned with Flyway.

```mermaid
erDiagram
    TRANSACTION_ORIGIN ||--o{ FRAUD_ANALYSIS : classifies
    TRANSACTION_ORIGIN ||--o{ TRAINING_EXAMPLE : classifies
    FRAUD_ANALYSIS ||--o{ FRAUD_ANALYSIS_REASON : has
    TRAINING_DATASET ||--o{ TRAINING_EXAMPLE : contains
    USERS |o--o{ USERS : creates
    USERS ||--o{ AUTH_SESSION : opens
    AUTH_SESSION ||--o{ SESSION_TOKEN : issues
    USERS ||--o| LOGIN_ATTEMPT : accumulates
    USERS ||--o{ PASSWORD_RESET_CODE : requests

    TRANSACTION_ORIGIN {
        string code PK
        string description
    }
    FRAUD_ANALYSIS {
        bigint id PK
        decimal amount
        string origin FK
        boolean is_fraud
        double fraud_probability
        timestamp analyzed_at
    }
    FRAUD_ANALYSIS_REASON {
        bigint analysis_id PK, FK
        string reason PK
    }
    TRAINING_DATASET {
        bigint id PK
        string source
        string checksum UK
        timestamp imported_at
    }
    TRAINING_EXAMPLE {
        bigint id PK
        bigint dataset_id FK
        decimal amount
        string origin FK
        boolean is_fraud
    }
    MODEL_EVALUATION {
        bigint id PK
        timestamp evaluated_at
        int total_examples
        int folds
        double accuracy
        double f1_score
        double pr_auc
    }
    USERS {
        uuid id PK
        string name
        string username UK
        string email_hash UK
        string mobile_hash UK
        string password_hash
        string role
        boolean active
        uuid created_by FK
    }
    AUTH_SESSION {
        uuid id PK
        uuid user_id FK
        timestamp revoked_at
    }
    SESSION_TOKEN {
        uuid id PK
        uuid session_id FK
        string refresh_token_hash UK
        timestamp issued_at
    }
    LOGIN_ATTEMPT {
        uuid user_id PK, FK
        int failures
        timestamp locked_until
    }
    PASSWORD_RESET_CODE {
        uuid id PK
        uuid user_id FK
        string code_hash UK
        timestamp issued_at
        timestamp used_at
    }
```

E-mail, mobile, passwords, refresh tokens and reset codes are stored only as hashes. `MODEL_EVALUATION` shows its main columns.

---

## Getting started

Requirements: JDK 25 and Docker.

```sh
cp -n .env.example .env
```

To be able to log in, fill in the initial administrator in `.env` before the first start:

| Variable | Value |
|---|---|
| `FRAUD_INITIAL_ADMIN_NAME` | Name of the administrator |
| `FRAUD_INITIAL_ADMIN_USERNAME` | Login, stored in lower case |
| `FRAUD_INITIAL_ADMIN_PASSWORD` | Password, at least 8 characters |
| `FRAUD_INITIAL_ADMIN_EMAIL` | Email address |

With none of them set, no user is registered; with only some of them, the application does not start. Avoid `$`, quotes and backslashes in the values. Then:

```sh
docker compose up -d --wait
./mvnw spring-boot:run
```

| Resource | URL | Access |
|---|---|---|
| Swagger UI (use **Authorize** to send the access token) | http://localhost:8080/swagger-ui.html | public |
| Health | http://localhost:8080/actuator/health | public |
| Metrics | http://localhost:8080/actuator/metrics | `ADMIN` token |

### Run everything in Docker

With the `app` profile, Compose also builds and starts the application, so only Docker is needed (no local JDK):

```sh
cp -n .env.example .env   # then set the initial administrator, as above
docker compose --profile app up -d --wait
```

The command returns when PostgreSQL and the application are healthy, and every `up` rebuilds the image, so the container runs the current code. The URLs above are the same.

```sh
docker compose --profile app logs -f app   # follow the application logs
docker compose --profile app down          # stop; the database volume is kept
```

Without the profile only PostgreSQL and Mailpit start, which leaves port 8080 free for `./mvnw spring-boot:run`. Ports are bound to `127.0.0.1`; change them with `APP_PORT` (application, profile only), `DB_PORT` (database), `MAIL_PORT` (SMTP) and `MAIL_UI_PORT` (mail inbox) in `.env`.

[Mailpit](https://mailpit.axllent.org) is the local SMTP server: it delivers nothing outside your machine, and the emails the application sends are read at http://localhost:8025.

### Production profile

The `prod` profile turns off the API contract (`/v3/api-docs`) and Swagger UI, which answer 404. Set it in `.env`, or as an environment variable, for both ways of running the application:

```sh
SPRING_PROFILES_ACTIVE=prod   # empty for development
```

## API

Log in, then send the access token in the `Authorization: Bearer` header. A missing, invalid or expired token answers 401, and a role without access answers 403, both as `ProblemDetail`. `ADMIN` can call every endpoint; `CLIENT` can only classify transactions and log out.

```sh
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username": "<username>", "password": "<password>"}'
```

The response carries `tokenType`, `accessToken` and `accessExpiresAt`:

```sh
ACCESS_TOKEN=<accessToken of the response>
```

The access token lasts 15 minutes. Login also sets `HttpOnly`, `Secure` and `SameSite=Strict` cookies: a client that keeps them has the access token renewed automatically while the refresh token is valid (4 hours, or until logout).

Too many requests answer 429 with `Retry-After`. Per client IP and minute: 10 logins, 30 session calls, 60 health checks and 120 other requests; each username also has 5 login attempts per minute, and the account is locked for a while after 5 failures.

| Method | Path | Role | Description |
|---|---|---|---|
| POST | `/api/v1/auth/login` | public | Log in with username and password |
| POST | `/api/v1/auth/logout` | `CLIENT`, `ADMIN` | End the session |
| POST | `/api/v1/fraud/predictions` | `CLIENT`, `ADMIN` | Classify a transaction |
| GET | `/api/v1/fraud/analyses` | `ADMIN` | Search the history |
| GET | `/api/v1/fraud/analyses/{id}` | `ADMIN` | Find one analysis |
| POST | `/api/v1/fraud/model/training` | `ADMIN` | Start a training in background |
| GET | `/api/v1/fraud/model/training` | `ADMIN` | Training status |
| GET | `/api/v1/fraud/model/evaluation` | `ADMIN` | Quality metrics saved after the last training (404 if none) |
| GET | `/api/v1/fraud/model/evaluations` | `ADMIN` | Evaluation history, newest first (`page`, `size`) |
| GET | `/api/v1/fraud/model/evaluations/{id}` | `ADMIN` | Find one evaluation |
| GET | `/api/v1/fraud/report` | `ADMIN` | PDF report built from stored data (404 without an evaluation) |

### Classify a transaction

```sh
curl -X POST http://localhost:8080/api/v1/fraud/predictions \
  -H "Authorization: Bearer $ACCESS_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"amount": 5000.00, "origin": "INTERNATIONAL"}'
```

```json
{"amount": 5000.00, "origin": "INTERNATIONAL", "isFraud": true, "reasons": ["MODEL"], "fraudProbability": 1.0}
```

A transaction is fraud when the model or any rule says so. `reasons` is empty for a legitimate one.

`fraudProbability` (0 to 1) is the estimate of the model alone, so a transaction flagged only by a rule can have a low value. The history keeps the probability and the reasons of each analysis; analyses stored before this was added have neither.

| Reason | Meaning |
|---|---|
| `MODEL` | The fraud probability of the J48 tree reached the threshold |
| `AMOUNT_ABOVE_LIMIT` | The amount exceeds the limit of its origin |
| `CARD_TESTING` | The amount is very small, typical of a test of a stolen card |

### Search the history

```sh
curl -H "Authorization: Bearer $ACCESS_TOKEN" \
  'http://localhost:8080/api/v1/fraud/analyses?isFraud=true&minAmount=1000&sort=amount,desc'   # ADMIN token
```

| Parameter | Description |
|---|---|
| `origin` | `DOMESTIC` or `INTERNATIONAL` |
| `isFraud` | `true` or `false` |
| `minAmount`, `maxAmount` | Amount range, inclusive |
| `from`, `to` | ISO-8601 instants, inclusive |
| `page` | Starts at 1 |
| `size` | Default 20, maximum 100 |
| `sort` | `analyzedAt` or `amount`, with `,asc` or `,desc`; default `analyzedAt,desc` |

## Configuration

| Property | Default | Description |
|---|---|---|
| `fraud.model.training-source` | `arff` | `arff` or `csv` |
| `fraud.model.training-data` | bundled file | Replaces the dataset of the active source |
| `fraud.model.threshold` | `0.5` | The model flags fraud from this probability on; above 0, up to 1 |
| `fraud.rules.amount-limits.international` | `10000` | Amounts above it are fraud |
| `fraud.rules.amount-limits.domestic` | `20000` | Amounts above it are fraud |
| `fraud.rules.card-testing-max-amount` | `1` | Amounts up to it are flagged as card testing |
| `fraud.security.initial-admin.name` | empty | From `FRAUD_INITIAL_ADMIN_NAME` |
| `fraud.security.initial-admin.username` | empty | From `FRAUD_INITIAL_ADMIN_USERNAME` |
| `fraud.security.initial-admin.password` | empty | From `FRAUD_INITIAL_ADMIN_PASSWORD` |
| `fraud.security.initial-admin.email` | empty | From `FRAUD_INITIAL_ADMIN_EMAIL` |
| `fraud.security.ip-rate-limit.policies.login.max-attempts` | `10` | Requests per client IP, per `...policies.login.window` (`1m`) |
| `fraud.security.ip-rate-limit.policies.session.max-attempts` | `30` | Requests per client IP, per `...policies.session.window` (`1m`) |
| `fraud.security.ip-rate-limit.policies.health.max-attempts` | `60` | Requests per client IP, per `...policies.health.window` (`1m`) |
| `fraud.security.ip-rate-limit.policies.default.max-attempts` | `120` | Requests per client IP, per `...policies.default.window` (`1m`) |
| `fraud.security.login-rate-limit.max-attempts` | `5` | Login attempts per username, per `...login-rate-limit.window` (`1m`) |

The training file is imported into PostgreSQL and the model is trained from the stored examples. A changed file is imported as a new dataset.

Database settings and the initial administrator come from `.env` (see `.env.example`). Token secrets are generated by the application and kept in `secrets/` (in Docker, in the `secrets-data` volume, so they survive a new container).

## Tests

```sh
./mvnw verify
```

Docker must be running: the integration tests start their own PostgreSQL with Testcontainers, so neither Docker Compose nor a `.env` file is needed.

`verify` runs the unit and integration tests and fails if JaCoCo coverage drops below 90% of lines or 80% of branches. The HTML report is written to `target/site/jacoco/index.html`.

The architecture rules (layer dependencies, ports and naming) are checked by `ArchitectureTest` with ArchUnit, as part of the unit tests.

Dependency vulnerability scan:

```sh
NVD_API_KEY=<key> ./mvnw verify -Psecurity
```

## Working with Claude Code

The repository ships a Claude Code setup that keeps the context small: each task loads only what it needs.

| Piece | Where | What it does |
|---|---|---|
| Project guide | `AGENTS.md` | Short essentials, loaded in every session |
| Area rules | `.claude/rules/` | Conventions loaded only when matching files are touched |
| Skills | `.claude/skills/` | `/check-step`, `/new-endpoint`, `/new-fraud-rule` |
| Subagents | `.claude/agents/` | `test-runner` (Haiku), `code-reviewer` and `docs-writer` (Sonnet) |
| Hooks | `.claude/settings.json` | Git snapshot at session start; blocks reading `.env`, editing applied migrations and verbose Maven runs |
| Quiet build | `.claude/scripts/mvn-quiet.sh` | `./mvnw` that prints only the result and the failures |

The hooks need `bash` and `python3`. Personal settings go in `.claude/settings.local.json`, which is not versioned.

## Limitations and roadmap

- [x] Baseline comparison in the model evaluation
- [ ] Larger dataset and a separate test set
- [x] Fraud probability score with a configurable threshold
- [x] End-to-end tests with Testcontainers
- [x] CI pipeline with coverage report
- [x] PDF report of metrics and history
- [x] User authentication with roles (login, logout, access and refresh tokens)
- [x] Production profile without Swagger and the API contract
- [x] Rate limiting per client IP and per login
- [ ] Endpoints for user registration, password and email
- [ ] Rate limit counters shared between instances (today they are kept in memory)

See [IMPROVEMENTS.md](IMPROVEMENTS.md) for the full assessment.

## License

Distributed under the GNU General Public License v3.0, compatible with the Weka license. See [LICENSE](LICENSE).
