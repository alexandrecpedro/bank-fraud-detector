# Suggested improvements

Assessment from 2026-12-24, updated on 2027-01-01.

**Summary:** as Java engineering, this is a solid base for a study project. As data science, not yet: the pipeline works, but the metrics and predictions have no statistical value.

## What is done well

- Separate layers with input and output ports; adding the ARFF and CSV sources did not touch the services.
- Evaluation history and a PDF report built only from stored data.
- Domain invariants, errors as `ProblemDetail`, Flyway, metrics, model health check and OpenAPI.
- Unit and end-to-end tests with a coverage gate, and an `AGENTS.md` that guides AI assistants.

## Where to start

1. Finish [user authentication](#user-authentication-in-progress), which is half done.
2. Get much more data, then choose the decision threshold from precision and recall.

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

- [x] **Authentication:** registered users with Argon2id passwords, short-lived JWT access tokens and a refresh token; unlisted routes are denied.
- [x] **Authorization:** `CLIENT` can only classify; history, training, evaluation, report and metrics need `ADMIN`.
- [x] Test the authentication filter, the 401/403 handlers and the access rules end to end.
- [ ] Request limits per endpoint, against abuse and denial of service: see [Rate limiting and DoS protection](#rate-limiting-and-dos-protection-in-progress).
- [x] In production, disable Swagger and `/v3/api-docs`.

## 4. Engineering

- [x] Create the Git repository (`.env` must not be committed).
- [x] Set up CI to run the tests.
- [x] Use Testcontainers in `AppTest`, so it no longer depends on a running database.
- [ ] In `pom.xml`, consider removing `hibernate-community-dialects` (seems unnecessary with PostgreSQL) and `spring-boot-starter` (redundant).
- [x] Smoke test `docker compose --profile app up` with the security variables set.
- [x] CI: build the Docker image (`docker build`).
- [x] CI: add `concurrency` to cancel outdated runs of the same branch.
- [x] CI: decided not to pin the actions by commit SHA; only official `actions/*` are used, referenced by version tag.
- [x] Review the security code.

## 5. Cleanup after tests (not started)

- [ ] Subagent in `.claude/agents/` that runs on a cheaper model (`model: haiku`) and keeps project memory (`memory: project`) of what it found, removed and was told to keep.
- [ ] It looks for leftovers of builds and tests: unnecessary files and shadow (orphaned or duplicated) files in the code, and unused resources in the environment (Docker images, containers, volumes or others).
- [ ] It lists the candidates first and deletes only what the user authorizes. Never `.env`, `secrets/`, the database volumes or resources of other projects.
  - Already authorized, once the tested code is committed: temporary files and copies created by the tests.
- [ ] Consider a hook after commits to trigger it. Commits are made in IntelliJ, which Claude Code hooks do not see: it would need a Git `post-commit` hook, and that one should only report candidates.

## Rate limiting and DoS protection (in progress)

Noted on 2027-01-01. Two limits exist so far, both fixed-window and in memory:

- Per username, on login, in the application service (`fraud.security.login-rate-limit`, 5 per minute by default); over the limit it answers like wrong credentials.
- Per client IP, on every request, before authentication (`fraud.security.ip-rate-limit`: login 10, session 30, health 60, anything else 120 per minute); over the limit it answers `429` with `Retry-After`. `X-Forwarded-For` is ignored.

There is no limit per authenticated user yet. Finish it before exposing the API publicly.

**Scope:** limits in the application slow down abuse, brute force and expensive calls. They do not stop a volumetric DDoS, which has to be filtered before it reaches the application (CDN, WAF or reverse proxy with connection limits).

### Limits per endpoint

Starting values, to be tuned with real traffic and configured in properties. Endpoints marked "planned" do not exist yet. Of these, only the limits by IP and the login limit by username are applied.

| Endpoint | Main risk | Key | Starting limit |
|---|---|---|---|
| Login | password guessing; Argon2id cost | IP; username | 10/min; 5/min |
| Password reset request (planned) | email bombing | IP; email | 5/h; 3/h |
| Password reset confirmation (planned) | code guessing | IP; email | 10/h; 5/h |
| Refresh and logout | token guessing, flooding | IP | 30/min |
| User registration (planned) | mass account creation | user | 10/h |
| Password change, password assignment, email change (planned) | Argon2id cost, takeover | user | 5/h |
| `POST /api/v1/fraud/predictions` | flooding; every call writes a history row | user | 60/min |
| Model training `POST` | CPU (one training at a time already) | user | 2/h |
| `GET /api/v1/fraud/report` | CPU and memory to build the PDF | user | 5/min |
| History, evaluations, training status (`GET`) | database load (page size is capped at 100) | user | 60/min |
| `/actuator/health` | flooding | IP | 60/min |
| Any other request, including rejected ones | flooding, token guessing | IP | 120/min |

### Points to settle in the design

- Answer `429` with `Retry-After` and a generic message from `EErrorMessage`, without saying which limit or key was hit.
- The limit must not reveal whether an account exists: count unknown usernames and emails like existing ones. For the reset request, keep the usual answer and just do not send the email.
- Check the limit before hashing the password, and cap the number of Argon2id hashes running at once: each one uses 19 MiB, and Tomcat accepts 200 concurrent requests by default.
- The account lock (5 failures, 15 minutes) lets anyone who knows a username lock its owner out. The IP limit reduces this but does not remove it (many IPs). It also does not see one password tried on many usernames: the IP limit covers that.
- Client IP: trust `X-Forwarded-For` only from a known proxy, otherwise the caller chooses the key. Users behind the same NAT share an IP limit.
- The limiter must not become a memory problem: bounded number of keys, with expiry. In memory is enough for one instance; several instances need a shared store.
- Request size and time: JSON bodies have no size limit by default, so set one; review connection, thread and database pool limits and timeouts.

### To do

- [x] Login limit per username: `ILoginRateLimiter` port and in-memory fixed-window adapter, checked before the user lookup and the password hash.
- [x] Generalize the limiter for other endpoints and keys: `IRateLimiter` port and `InMemoryRateLimiter` adapter, with a bounded number of keys (`fraud.security.rate-limiter.max-tracked-clients`). Bucket4j was not needed.
- [x] IP limit filter before authentication, with the policies per route in an enum (`EIpRateLimitPolicy`).
- [ ] User limit filter after authentication.
- [x] Limits per IP and of the login in configuration properties, validated at startup.
- [ ] Concurrency cap for password hashing.
- [ ] Maximum request body size.
- [ ] Metric and log of rejected requests, without personal data.
- [ ] End-to-end test of a `429` through the real filter chain.
- [ ] Tests for the limits still missing: limit reached, window renewed, keys independent, same answer for existing and unknown accounts.
- [ ] Production: reverse proxy or WAF with its own limits, and `server.forward-headers-strategy` set for it.

## User authentication (in progress)

Registered users replaced the API keys. Updated on 2027-01-02. Registration, password and email have use cases but no endpoint yet.

### Decisions

- An administrator registers administrators and clients; a client registers only clients; an initial administrator is seeded.
- The initial administrator is created through the same registration flow, with name, username, password and email from environment variables (`.env`), only when no active administrator exists; password and email can be changed afterwards.
- The reset code is sent only by email. An account with only a mobile number cannot recover by itself: an administrator sets a new password.
- A user may change their email, provided no other user has it.
- Login with username and password. A user has a name, a unique username (always lower case), a password and at least one of email or mobile. Passwords are hashed with Argon2id (Bouncy Castle, `m=19456, t=2, p=1`) and never returned.
- Email and mobile are stored only as HMAC-SHA256 hashes; refresh tokens and reset codes, only as hashes.
- Access token: JWT (HS256, 15 minutes, claims `sub`, `sid`, `role`, `iat`, `exp`, no personal data). Refresh token: opaque, not rotated, 4 hours from login or until logout; the access token never outlives it, and expired tokens are never issued or accepted. Each request checks that the session is still active.
- Secrets are generated by the application and kept in `secrets/`, not in environment variables.
- The password reset code is sent by SMTP, to Mailpit in Docker Compose.

### Done

- [x] Domain model, input and output ports, and the registration, authentication, password change and password reset services.
- [x] Migration `V7__create_user_authentication.sql` (committed: do not edit it).
- [x] Unit tests for the user domain classes and the four services; `clean verify` passes the coverage gate again.

### Next, in this order

- [x] JPA entities and repositories, password and PII hashers, secret generator; annotate the services with `@Service`.
  - Saving a token creates its session only when absent, so a refresh cannot reactivate a revoked session.
  - `markReplaced` changes only a token that is neither replaced nor revoked.
  - Login attempts are updated atomically, locking the `users` row.
  - Unique violations become `DuplicateUserException`.
- [x] SMTP adapter (asynchronous, never throws, so it does not reveal whether an email exists), `spring-boot-starter-mail` and Mailpit in Docker Compose.
- [x] JWT issuing and authentication; `ERole.authority()` moved out of the domain.
- [x] Rename `ApiUser` to `User` (table `users`, migration `V8`).
- [x] Username and mobile: value objects, migrations, login by username, email or mobile required.
- [x] Initial administrator seed: use case in the registration service and runner.
- [x] Use case for an administrator to set a new password for a user without email.
- [x] Email change use case, rejecting an email already used by another user.
- [x] Login and logout endpoints, with handlers for 401, 403 and 409.
- [ ] Endpoints for registration, password and email, with their permissions and request limits.
- [x] Remove the API keys and update the documentation.
- [ ] Integration tests of the authentication flows still missing.

## About the use of AI

The project uses classic machine learning (a J48 decision tree), not generative AI. That is a suitable choice for this problem; an LLM would not be the best tool to classify transactions.
