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
- API key authentication with `CLIENT` and `ADMIN` roles; unlisted routes are denied
- Errors as `ProblemDetail`, health check, metrics and OpenAPI documentation

## Tech stack

Java 25 · Spring Boot 4 · Spring Security · Weka · PostgreSQL 18 · Flyway · springdoc-openapi · OpenPDF · JUnit 5 · Mockito · AssertJ · Testcontainers · JaCoCo · Maven

## Architecture

Hexagonal (ports and adapters): the application core depends only on interfaces, so Weka and JPA can be replaced without touching the use cases.

```mermaid
flowchart TB
    client([HTTP client])

    subgraph driving["Driving adapters"]
        rest["REST API"]
        runner["Startup<br/>training"]
    end

    subgraph core["Application core"]
        inputPort{{"Input<br/>ports"}}
        services["Services"]
        repositoryPort{{"Repository<br/>port"}}
        detectorPort{{"Detector<br/>port"}}
        evaluatorPort{{"Evaluator<br/>port"}}
        reportPort{{"Report<br/>port"}}
        providerPort{{"Data<br/>port"}}
        dataset["Dataset<br/>service"]
        sourcePort{{"Source<br/>port"}}
        datasetPort{{"Dataset<br/>port"}}
    end

    subgraph driven["Driven adapters"]
        jpa["JPA"]
        weka["Weka J48"]
        files["File<br/>readers"]
        pdf["OpenPDF"]
    end

    database[(PostgreSQL)]
    datasets[/"ARFF / CSV"/]

    client --> rest
    rest & runner --> inputPort
    inputPort -.-> services
    services --> repositoryPort & detectorPort
    services --> evaluatorPort & reportPort
    repositoryPort -.-> jpa
    detectorPort & evaluatorPort -.-> weka
    reportPort -.-> pdf
    jpa --> database
    weka --> providerPort
    providerPort -.-> dataset
    dataset --> sourcePort & datasetPort
    sourcePort -.-> files
    datasetPort -.-> jpa
    files --> datasets
```

Solid arrows are calls; dotted arrows go from each port (hexagon) to what implements it. Source code dependencies point inwards: the core knows nothing about HTTP, Weka or JPA. The domain is plain Java, shared by every layer.

Controllers and the startup runner depend only on the input ports (`application.port.in`), which the services implement. The output ports (`application.port.out`) are:

| Port | Adapter | Used by |
|---|---|---|
| `IFraudDetector` | `WekaFraudDetector` | `FraudAnalysisService`, `ModelTrainingService` |
| `IFraudAnalysisRepository` | `JpaFraudAnalysisRepository` | `FraudAnalysisService`, `FraudReportService` |
| `IModelEvaluator` | `WekaModelEvaluator` | `ModelEvaluationService` |
| `IModelEvaluationRepository` | `JpaModelEvaluationRepository` | `ModelEvaluationService`, `FraudReportService` |
| `IReportGenerator` | `OpenPdfReportGenerator` | `FraudReportService` |
| `ITrainingDataProvider` | `TrainingDatasetService` | Weka adapters |
| `ITrainingDataSource` | `ArffTrainingDataProvider`, `CsvTrainingDataProvider` | `TrainingDatasetService` |
| `ITrainingDatasetRepository` | `JpaTrainingDatasetRepository` | `TrainingDatasetService` |

## Getting started

Requirements: JDK 25 and Docker.

```sh
cp -n .env.example .env
```

The API is protected by two API keys, one per role. Run this once for each role, keep the key and put its hash in `.env` (`FRAUD_CLIENT_API_KEY_HASH` and `FRAUD_ADMIN_API_KEY_HASH`):

```sh
API_KEY=$(openssl rand -hex 32)
echo "key:  $API_KEY"
printf '%s' "$API_KEY" | shasum -a 256 | cut -d' ' -f1   # hash; on Linux, sha256sum also works
```

The application does not start unless both hashes are set and different. Then:

```sh
docker compose up -d --wait
./mvnw spring-boot:run
```

| Resource | URL | Access |
|---|---|---|
| Swagger UI (use **Authorize** to send the key) | http://localhost:8080/swagger-ui.html | public |
| Health | http://localhost:8080/actuator/health | public |
| Metrics | http://localhost:8080/actuator/metrics | `ADMIN` key |

### Run everything in Docker

With the `app` profile, Compose also builds and starts the application, so only Docker is needed (no local JDK):

```sh
cp -n .env.example .env   # then set the two API key hashes, as above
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

Send the key in the `X-API-Key` header. A missing or unknown key answers 401, and a key without the required role answers 403, both as `ProblemDetail`. `ADMIN` can call every endpoint; `CLIENT` can only classify transactions.

| Method | Path | Role | Description |
|---|---|---|---|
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
  -H "X-API-Key: $API_KEY" \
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
curl -H "X-API-Key: $API_KEY" \
  'http://localhost:8080/api/v1/fraud/analyses?isFraud=true&minAmount=1000&sort=amount,desc'   # ADMIN key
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
| `fraud.security.api-key-hashes.client` | none (required) | SHA-256 hex of the client key; from `FRAUD_CLIENT_API_KEY_HASH` |
| `fraud.security.api-key-hashes.admin` | none (required) | SHA-256 hex of the admin key; from `FRAUD_ADMIN_API_KEY_HASH` |

The training file is imported into PostgreSQL and the model is trained from the stored examples. A changed file is imported as a new dataset.

Database settings and API key hashes come from `.env` (see `.env.example`); only the hashes are configured, never the keys.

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
- [x] API key authentication with roles
- [x] Production profile without Swagger and the API contract
- [ ] Rate limiting

See [IMPROVEMENTS.md](IMPROVEMENTS.md) for the full assessment.

## License

Distributed under the GNU General Public License v3.0, compatible with the Weka license. See [LICENSE](LICENSE).
