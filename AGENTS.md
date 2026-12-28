# AGENTS.md

Bank fraud detection REST API (AI study project): Java 25, Spring Boot, Weka (J48), PostgreSQL, Flyway, Maven Wrapper.

## Running

Prerequisites: JDK 25 and Docker.

```sh
cp -n .env.example .env   # does not overwrite an existing .env
docker compose up -d --wait
./mvnw spring-boot:run
```

To run the application in Docker as well (no local JDK needed), use the Compose `app` profile; do not run it together with `./mvnw spring-boot:run`, both use port 8080:

```sh
docker compose --profile app up -d --wait   # rebuilds the image and waits until healthy
docker compose --profile app down           # keeps the database volume
```

- Without the profile only PostgreSQL starts; host ports are bound to `127.0.0.1` and set by `APP_PORT` (default 8080) and `DB_PORT` (default 5432).
- The `app` healthcheck calls `/actuator/health` through bash, because the JRE image has no `curl` or `wget`.
- Swagger: http://localhost:8080/swagger-ui.html
- Health and metrics: `/actuator/health`, `/actuator/metrics`
- Tests: `./mvnw test` runs the unit tests and `AppTest`; `./mvnw verify` also runs the `*IT` tests. Both need Docker (Testcontainers), not the compose database.
- Coverage: `./mvnw verify` fails below 90% line or 80% branch coverage (JaCoCo); report in `target/site/jacoco/index.html`.
- Vulnerabilities: `NVD_API_KEY=<key> ./mvnw verify -Psecurity`

## Architecture (`com.ai.ml.weka.fraud`)

- `domain`: models and exceptions in plain Java; `model` has the `analysis`, `paging`, `report` and `training` subpackages; `rule` has the fraud rules.
- `application`: services and ports; `port.in` has the use case interfaces and `port.out` the interfaces that `infrastructure` implements; does not depend on `infrastructure`.
- Controllers and runners depend on `port.in`, never on a concrete service.
- `infrastructure`: Weka, JPA, configuration, monitoring; implements the ports. `persistence` has the `analysis`, `evaluation` and `training` subpackages; `report` has the OpenPDF generator.
- `presentation.rest`: `controller` (endpoints), `request` and `response` (DTOs), `exception` (error handling), `documentation` (`ProblemResponses`: reusable OpenAPI error-response annotations).

## Conventions

- Clean Code, SOLID and Clean Architecture.
- Code, messages and OpenAPI in English.
- Ports are prefixed with `I`; constructor injection with `private final`.
- Enum type names are prefixed with `E` (`EOrigin`, `EFraudLabel`); fields and variables do not take the prefix (`origin`).
- Training data (fictitious) lives in `src/main/resources/data`, with the columns `amount`, `origin` and `isFraud`; `transactions.arff` and `transactions.csv` hold the same examples, change both together.
- The source is chosen with `fraud.model.training-source`: `arff` (default, `ArffTrainingDataProvider`) or `csv` (`CsvTrainingDataProvider`); `fraud.model.training-data` replaces the file of the active source.
- Dataset reading and validation belong to `WekaTrainingDataReader`; each provider only chooses the Weka `Loader`.
- File data is imported into the database before training: the file providers implement `ITrainingDataSource`, and `TrainingDatasetService` implements `ITrainingDataProvider`.
- A dataset is identified by the checksum of its examples and imported only when it is absent; changed content creates a new dataset and the old ones are kept as history.
- Training reads the stored examples ordered by `id` (their order matters to J48).
- The model says fraud when its probability reaches `fraud.model.threshold` (`FraudThreshold`, above 0 up to 1, default 0.5); responses return it as `fraudProbability`. The model evaluation does not apply the threshold.
- A prediction is fraud when the model or any `IFraudRule` says so; `reasons` lists all of them (`EFraudReason`, names are part of the API contract).
- `fraudProbability` and `reasons` are stored with each analysis and returned by the history endpoints; analyses stored before migration `V5` have a null probability and no reasons. Reasons live in a child table without a `CHECK` on their names and are read in the enum declaration order.
- The analysis time comes from an injected `Clock` (`ClockConfig`).
- A new fraud rule is a new `EFraudReason` value, a class implementing `IFraudRule` and a bean in `FraudRulesConfig`; settings live under `fraud.rules.*`.
- `record` for domain and DTOs; invariants in the compact constructor.
- Training robustness: an invalid dataset row is skipped with a `warn`; a missing column, a non-numeric `amount` or the absence of one of the classes (fraud and legitimate) rejects the training.
- `WekaFraudDetector` trains a copy of the classifier and publishes it only on success; a failed retraining keeps the previous model.
- Training runs in the background through `ModelTrainingService` (uses an `Executor`), both at startup (`ModelTrainingRunner`) and from the endpoint; one training at a time.
- `POST /api/v1/fraud/model/training` answers 202 (or 409 if a training is already running); `GET` on the same path returns the state of the last attempt (`ETrainingStatus`: `NOT_TRAINED`, `TRAINING`, `READY`, `FAILED`). No authentication.
- Each successful training evaluates the model and stores the result; a failed evaluation does not fail the training. The metrics include `prAuc` and `baselinePrAuc` (area under the precision-recall curve of the fraud class); evaluations stored before migration `V6` have both null.
- `GET /api/v1/fraud/model/evaluation` returns the latest stored evaluation without recalculating, and answers 404 (`ModelEvaluationNotFoundException`) if there is none.
- `GET /api/v1/fraud/model/evaluations` returns the evaluation history as `PagedResponse`, newest first (`page` and `size`, same rules as the analyses); `GET /api/v1/fraud/model/evaluations/{id}` answers 404 if it does not exist.
- `GET /api/v1/fraud/report` returns a PDF that `FraudReportService` builds only from stored data (latest evaluation, total analyses and frauds, 50 most recent analyses), rendered through `IReportGenerator` (`OpenPdfReportGenerator`); it answers 404 if there is no evaluation.
- A training failure does not bring the application down; without a previous model, health is `OUT_OF_SERVICE` and predictions answer 503; there is no automatic retry.
- These become 503: `ModelNotReadyException` and an unavailable database (`DataAccessResourceFailureException`, `CannotCreateTransactionException`, `JpaSystemException` with a lost connection); `IllegalStateException` is an unexpected error (500).
- `GET /api/v1/fraud/analyses` is paginated and returns `PagedResponse`: `page` (starting at 1), `size` (default 20, maximum 100) and `sort` (`analyzedAt` or `amount`, with `,asc` or `,desc`; no direction means `asc`; default `analyzedAt,desc`), with `id` as the tiebreaker.
- Optional, combinable filters: `origin`, `isFraud`, `minAmount`, `maxAmount`, `from` and `to` (ISO-8601 instants); bounds are inclusive.
- An invalid parameter or an inverted range answers 400; `GET /api/v1/fraud/analyses/{id}` answers 404 (`AnalysisNotFoundException`) if it does not exist.
- Analyses are read-only through the API: no update or delete.
- A new filter goes into `FraudAnalysisFilter`, `AnalysisSearchRequest` and the criteria list of `FraudAnalysisSpecifications`; prefer a `Map` or a dynamically traversed list over `if` chains.
- A failure to save the history does not fail the prediction: it logs an `error` and counts in `fraud.analyses.save.failures`.
- Waiting for a database connection is limited to 2 s (`spring.datasource.hikari.connection-timeout`); the database is still required at startup (Flyway).
- JPA entities are separate from the domain (`fromDomain`, `toDomain`).
- SLF4J logs with `{}`, no secrets.
- Errors are returned as `ProblemDetail` by `ApiExceptionHandler`; 5xx responses carry no internal details.
- Endpoints live under `/api/v1`, with OpenAPI annotations.
- The schema changes only through a new Flyway migration (`db/migration/V<n>__description.sql`); do not edit applied ones.
- `transaction_origin` is a reference table: a new `EOrigin` value needs a migration that inserts it.
- Tests use JUnit 5, AssertJ and Mockito; unit tests without a Spring context; controllers with `standaloneSetup`; same package as the class under test.
- `ArchitectureTest` (ArchUnit, run by `./mvnw test`) enforces the layer dependencies, the absence of cycles between layers, the use of services only through ports, and the `I` (ports) and `E` (enums) prefixes; change the code to satisfy a rule, and change the rule only with an architecture decision. `application` may use only `java`, `domain`, `application`, SLF4J, Spring stereotypes and Micrometer instruments.
- Versions are managed by Spring Boot; the ones pinned because of a CVE have a comment in `pom.xml`.
- Never commit `.env`.
