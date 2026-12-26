# Suggested improvements

Assessment from 2026-12-24.

**Summary:** as Java engineering, this is a solid base for a study project. As data science, not yet: the pipeline works, but the metrics and predictions have no statistical value.

## What is done well

- Separate layers with Weka behind ports; adding the ARFF and CSV sources did not touch the services.
- Domain invariants, errors as `ProblemDetail`, Flyway, metrics, model health check and OpenAPI.
- Unit tests and an `AGENTS.md` that guides AI assistants.

## Where to start

1. Put the project under Git version control.
2. Grow the dataset.

## 1. Data and model (high priority)

- [ ] **More examples:** there are 11, 7 of them fraud, and no legitimate international case. Also include values close to the decision boundary.
- [ ] **Evaluation:** the 90.9% comes from cross-validation on 11 rows. Set aside a test set and compare against a baseline (`ZeroR`).
- [ ] **Metrics:** fraud is usually rare; prioritize precision, recall and the area under the precision-recall curve over accuracy.
- [ ] **Attributes:** besides amount and origin, consider time of day, transaction frequency, country and merchant type.
- [ ] **Score:** use `distributionForInstance` to return a probability and define the decision threshold.

Today the result depends only on the amount (above 400 is fraud); the origin has no weight in the tree.

When changing the data, update `transactions.arff`, `transactions.csv` and `InMemoryTrainingDataProvider` together: the provider tests compare each file against it. The expected results in `WekaFraudDetectorTest` may need adjusting too.

## 2. Model lifecycle (MLOps)

- [ ] Train outside application startup, save the model to a file and load it in the application.
- [ ] Record the model version in each `fraud_analysis` (new Flyway migration).
- [ ] Store the actual outcome (fraud or not) to measure degradation and retrain.

## 3. Security

- [ ] Add authentication: today, anyone who can reach the port can see the history.
- [ ] Protect or cache `/api/v1/fraud/model/evaluation`, which retrains the model on every call.
- [ ] In production, disable Swagger and `/v3/api-docs`.

## 4. Engineering

- [ ] Create the Git repository (`.env` must not be committed).
- [ ] Set up CI to run the tests.
- [ ] Use Testcontainers in `AppTest`, so it no longer depends on a running database.
- [ ] In `pom.xml`, consider removing `hibernate-community-dialects` (seems unnecessary with PostgreSQL) and `spring-boot-starter` (redundant).

## About the use of AI

The project uses classic machine learning (a J48 decision tree), not generative AI. That is a suitable choice for this problem; an LLM would not be the best tool to classify transactions.
