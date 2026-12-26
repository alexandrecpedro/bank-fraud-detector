# Bank Fraud Detector

REST API that classifies bank transactions as fraudulent or legitimate using a Weka J48 decision tree, and keeps a searchable history of every analysis.

> Study project. The training data is fictitious and very small, so predictions have no statistical value.

## Features

- Real-time classification of a transaction by amount and origin
- Analysis history with filters, pagination and sorting
- Background model training; a failed retraining keeps the previous model
- Model evaluation with cross-validation (accuracy, precision, recall, F1)
- Training data from ARFF or CSV files
- Errors as `ProblemDetail`, health check, metrics and OpenAPI documentation

## Tech stack

Java 25 · Spring Boot 4 · Weka · PostgreSQL 18 · Flyway · springdoc-openapi · JUnit 5 · Mockito · AssertJ · Maven

## Architecture

Hexagonal (ports and adapters): the application core depends only on interfaces, so Weka and JPA can be replaced without touching the use cases.

```mermaid
flowchart LR
    client([HTTP client])

    subgraph driving["Driving adapters"]
        fraudApi["BankFraudDetectionController"]
        trainingApi["ModelTrainingController"]
        evaluationApi["ModelEvaluationController"]
        runner["ModelTrainingRunner<br/>(on startup)"]
    end

    subgraph core["Application core"]
        analysisService["FraudAnalysisService"]
        trainingService["ModelTrainingService"]
        detectorPort{{"IFraudDetector"}}
        repositoryPort{{"IFraudAnalysisRepository"}}
        evaluatorPort{{"IModelEvaluator"}}
        dataPort{{"ITrainingDataProvider"}}
        domain["Domain<br/>models and exceptions"]
    end

    subgraph driven["Driven adapters"]
        detector["WekaFraudDetector"]
        evaluator["WekaModelEvaluator"]
        repository["JpaFraudAnalysisRepository"]
        providers["ARFF / CSV providers"]
    end

    database[(PostgreSQL)]
    datasets[/Training datasets/]

    client --> fraudApi & trainingApi & evaluationApi
    fraudApi --> analysisService
    trainingApi --> trainingService
    runner --> trainingService
    evaluationApi --> evaluatorPort

    analysisService --> detectorPort
    analysisService --> repositoryPort
    trainingService --> detectorPort

    detector -. implements .-> detectorPort
    evaluator -. implements .-> evaluatorPort
    repository -. implements .-> repositoryPort
    providers -. implements .-> dataPort

    detector --> dataPort
    evaluator --> dataPort
    repository --> database
    providers --> datasets
```

Solid arrows are calls; dotted arrows show which adapter implements each port (hexagons). Dependencies point inwards: the core knows nothing about HTTP, Weka or JPA. The domain is plain Java, shared by every layer.

## Getting started

Requirements: JDK 25 and Docker.

```sh
cp -n .env.example .env
docker compose up -d --wait
./mvnw spring-boot:run
```

| Resource | URL |
|---|---|
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Health | http://localhost:8080/actuator/health |
| Metrics | http://localhost:8080/actuator/metrics |

## API

| Method | Path | Description |
|---|---|---|
| POST | `/api/v1/fraud/predictions` | Classify a transaction |
| GET | `/api/v1/fraud/analyses` | Search the history |
| GET | `/api/v1/fraud/analyses/{id}` | Find one analysis |
| POST | `/api/v1/fraud/model/training` | Start a training in background |
| GET | `/api/v1/fraud/model/training` | Training status |
| GET | `/api/v1/fraud/model/evaluation` | Model quality metrics |

### Classify a transaction

```sh
curl -X POST http://localhost:8080/api/v1/fraud/predictions \
  -H 'Content-Type: application/json' \
  -d '{"amount": 5000.00, "origin": "INTERNATIONAL"}'
```

```json
{"amount": 5000.00, "origin": "INTERNATIONAL", "isFraud": true}
```

### Search the history

```sh
curl 'http://localhost:8080/api/v1/fraud/analyses?isFraud=true&minAmount=1000&sort=amount,desc'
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

Database settings come from `.env` (see `.env.example`).

## Tests

```sh
docker compose up -d --wait
./mvnw test
```

Dependency vulnerability scan:

```sh
NVD_API_KEY=<key> ./mvnw verify -Psecurity
```

## Limitations and roadmap

- [ ] Larger dataset, separate test set and baseline comparison
- [ ] Fraud probability score with a configurable threshold
- [ ] End-to-end tests with Testcontainers
- [ ] CI pipeline with coverage report
- [ ] PDF report of metrics and history
- [ ] Authentication (the API is currently open)

See [IMPROVEMENTS.md](IMPROVEMENTS.md) for the full assessment.

## License

Distributed under the GNU General Public License v3.0, compatible with the Weka license. See [LICENSE](LICENSE).
