---
paths:
  - "src/**/presentation/**"
  - "src/**/*Report*"
  - "src/**/*Specification*"
  - "src/**/*Filter*"
---

# REST API

- `POST /api/v1/fraud/model/training` answers 202 (or 409 if a training is already running); `GET` on the same path returns the state of the last attempt (`ETrainingStatus`: `NOT_TRAINED`, `TRAINING`, `READY`, `FAILED`).
- `GET /api/v1/fraud/model/evaluation` returns the latest stored evaluation without recalculating, and answers 404 (`ModelEvaluationNotFoundException`) if there is none.
- `GET /api/v1/fraud/model/evaluations` returns the evaluation history as `PagedResponse`, newest first (`page` and `size`, same rules as the analyses); `GET /api/v1/fraud/model/evaluations/{id}` answers 404 if it does not exist.
- `GET /api/v1/fraud/report` returns a PDF that `FraudReportService` builds only from stored data (latest evaluation, total analyses and frauds, 50 most recent analyses), rendered through `IReportGenerator` (`OpenPdfReportGenerator`); it answers 404 if there is no evaluation.
- These become 503: `ModelNotReadyException` and an unavailable database (`DataAccessResourceFailureException`, `CannotCreateTransactionException`, `JpaSystemException` with a lost connection); `IllegalStateException` is an unexpected error (500).
- `GET /api/v1/fraud/analyses` is paginated and returns `PagedResponse`: `page` (starting at 1), `size` (default 20, maximum 100) and `sort` (`analyzedAt` or `amount`, with `,asc` or `,desc`; no direction means `asc`; default `analyzedAt,desc`), with `id` as the tiebreaker.
- Optional, combinable filters: `origin`, `isFraud`, `minAmount`, `maxAmount`, `from` and `to` (ISO-8601 instants); bounds are inclusive.
- An invalid parameter or an inverted range answers 400; `GET /api/v1/fraud/analyses/{id}` answers 404 (`AnalysisNotFoundException`) if it does not exist.
- Analyses are read-only through the API: no update or delete.
- A new filter goes into `FraudAnalysisFilter`, `AnalysisSearchRequest` and the criteria list of `FraudAnalysisSpecifications`; prefer a `Map` or a dynamically traversed list over `if` chains.
- Errors are returned as `ProblemDetail` by `ApiExceptionHandler`; 5xx responses carry no internal details.
- Endpoints live under `/api/v1`, with OpenAPI annotations.
- The `prod` profile (`SPRING_PROFILES_ACTIVE`) disables `/v3/api-docs` and Swagger UI; never set `spring.profiles.active` inside `application-prod.properties`.
- Requests authenticate with `Authorization: Bearer <access token>` from `POST /api/v1/auth/login` (the browser also gets it in a cookie); roles are `ERole.CLIENT` (predictions and logout) and `ERole.ADMIN` (everything). Public: login, health, Swagger UI and `/v3/api-docs`.
- A new route must be added to `ACCESS_RULES` in `SecurityConfig`, otherwise it is denied.
- Every request is limited per client IP before authentication (`IpRateLimitFilter`, `429` with `Retry-After`); a route gets the `default` policy unless `EIpRateLimitPolicy` maps it to another one.
- 401 and 403 are written as `ProblemDetail` by the handlers in `security.handler`, not by `ApiExceptionHandler`.
- A protected controller has `@SecurityRequirement(name = SecuritySchemes.BEARER)` and documents `ProblemResponses.Unauthorized` and `Forbidden`.
