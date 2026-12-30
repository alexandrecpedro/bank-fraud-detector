# Suggested improvements

Assessment from 2026-12-24, updated on 2026-12-29.

**Summary:** as Java engineering, this is a solid base for a study project. As data science, not yet: the pipeline works, but the metrics and predictions have no statistical value.

## What is done well

- Separate layers with input and output ports; adding the ARFF and CSV sources did not touch the services.
- Evaluation history and a PDF report built only from stored data.
- Domain invariants, errors as `ProblemDetail`, Flyway, metrics, model health check and OpenAPI.
- Unit and end-to-end tests with a coverage gate, and an `AGENTS.md` that guides AI assistants.

## Where to start

1. Get much more data, then choose the decision threshold from precision and recall.

## 1. Data and model (high priority)

- [x] **More examples:** there are 28, 13 of them fraud, with legitimate international cases and values close to the decision boundary.
- [x] **Baseline:** the evaluation also measures `ZeroR`, which always answers the majority class, with the same folds and seed. On the 28 rows, J48 reaches 92.9% accuracy and `ZeroR` 53.6%.
- [ ] **Test set:** the evaluation uses cross-validation, so each row is classified by a model that did not see it. A separate test set would have about 8 rows today, each error worth 12.5 points; set one aside once there is much more data.
- [x] **Metrics:** fraud is usually rare, so besides accuracy the evaluation reports precision, recall, F1 and the area under the precision-recall curve (PR-AUC), the latter also for `ZeroR`.
- [ ] **Attributes:** besides amount and origin, consider time of day, transaction frequency, country and merchant type.
- [x] **Score:** predictions return the probability from `distributionForInstance`, and `fraud.model.threshold` (default 0.5) sets the decision.
- [ ] **Threshold choice:** 0.5 was not derived from the data, and the evaluation does not apply the configured threshold. With 28 rows the probabilities are too coarse to tune it.

Today the tree uses amount and origin: up to 850 is legitimate; above it, domestic transactions are fraud and international ones only above 3000.

When changing the data, update `transactions.arff` and `transactions.csv` together, in the same order: `TrainingDataFilesTest` compares them. The expected results in `FraudApiIT` may need adjusting too. `InMemoryTrainingDataProvider` is a frozen test fixture and does not change with the files.

## 2. Model lifecycle (MLOps)

- [ ] Train outside application startup, save the model to a file and load it in the application.
- [ ] Record the model version in each `fraud_analysis` (new Flyway migration).
- [ ] Store the actual outcome (fraud or not) to measure degradation and retrain.

## 3. Security

- [x] **Authentication:** API keys in `X-API-Key`, configured only as SHA-256 hashes and compared in constant time; unlisted routes are denied.
- [x] **Authorization:** `CLIENT` can only classify; history, training, evaluation, report and metrics need `ADMIN`.
- [x] Test the authentication filter, the 401/403 handlers and the access rules end to end.
- [ ] Rate limiting, to slow down abuse of the API.
- [x] In production, disable Swagger and `/v3/api-docs`.

## 4. Engineering

- [x] Create the Git repository (`.env` must not be committed).
- [x] Set up CI to run the tests.
- [x] Use Testcontainers in `AppTest`, so it no longer depends on a running database.
- [ ] In `pom.xml`, consider removing `hibernate-community-dialects` (seems unnecessary with PostgreSQL) and `spring-boot-starter` (redundant).
- [x] Smoke test `docker compose --profile app up` with the API key hashes set.
- [x] CI: build the Docker image (`docker build`).
- [x] CI: add `concurrency` to cancel outdated runs of the same branch.
- [x] CI: decided not to pin the actions by commit SHA; only official `actions/*` are used, referenced by version tag.
- [x] Review the security code.

## About the use of AI

The project uses classic machine learning (a J48 decision tree), not generative AI. That is a suitable choice for this problem; an LLM would not be the best tool to classify transactions.
