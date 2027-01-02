# Architecture

Hexagonal (ports and adapters): the application core depends only on interfaces, and source code dependencies point inwards. The domain is plain Java, shared by every layer. `ArchitectureTest` (ArchUnit) enforces these rules on every build.

## Request lifecycle

```mermaid
flowchart LR
    client([Client / Swagger UI])

    subgraph app["Spring Boot application"]
        direction LR
        subgraph security["Spring Security"]
            direction TB
            rateLimit["IP rate limit<br/>429"] --> bearer["Access token<br/>401"] --> rules["Route roles<br/>403"]
        end
        subgraph presentation["Presentation"]
            direction TB
            controllers["Controllers"]
            errors["ApiExceptionHandler<br/>ProblemDetail"]
        end
        subgraph core["Application"]
            direction TB
            inputPorts{{"Input ports"}} -.-> services["Services"] --> outputPorts{{"Output ports"}}
        end
        adapters["Infrastructure<br/>adapters"]
    end

    database[("PostgreSQL<br/>schema by Flyway")]
    mail["SMTP / Mailpit"]
    files[/"Secret keys<br/>ARFF / CSV"/]

    client --> rateLimit
    rules --> controllers --> inputPorts
    controllers -.->|exceptions| errors
    outputPorts -.-> adapters
    adapters --> database & mail & files

    subgraph delivery["Delivery"]
        direction LR
        developer([Developer]) --> github["GitHub"] --> ci["GitHub Actions<br/>build, tests, coverage"]
    end
```

The IP rate limit runs before authentication, so rejected requests cost neither a token verification nor a database query. Errors raised by the security filters are written by the handlers in `presentation.rest.security.handler`; errors raised after them are mapped by `ApiExceptionHandler`.

## Ports and adapters

Controllers and startup runners depend only on the input ports (`application.port.in`):

| Service | Input ports |
|---|---|
| `FraudAnalysisService` | `IFraudAnalyzer`, `IFraudAnalysisQuery` |
| `FraudReportService` | `IFraudReportQuery` |
| `ModelTrainingService` | `IModelTrainer`, `IModelTrainingStatusQuery` |
| `ModelEvaluationService` | `IModelEvaluationQuery`, `IModelEvaluationRecorder` |
| `AuthenticationService` | `IAuthentication` |
| `AccessTokenAuthenticationService` | `IAccessTokenAuthentication` |
| `UserRegistrationService` | `IUserRegistration`, `IInitialAdminRegistration` |
| `EmailChangeService` | `IEmailChange` |
| `PasswordAssignmentService` | `IPasswordAssignment` |
| `PasswordChangeService` | `IPasswordChange` |
| `PasswordResetService` | `IPasswordReset` |

User registration (beyond the initial administrator), e-mail change and the password use cases are implemented and tested, but have no REST endpoint yet.

The output ports (`application.port.out`) are implemented in `infrastructure`:

| Port | Adapter |
|---|---|
| `IFraudDetector` | `WekaFraudDetector` |
| `IModelEvaluator` | `WekaModelEvaluator` |
| `ITrainingDataSource` | `ArffTrainingDataProvider`, `CsvTrainingDataProvider` |
| `ITrainingDataProvider` | `TrainingDatasetService` (application) |
| `ITrainingDatasetRepository` | `JpaTrainingDatasetRepository` |
| `IFraudAnalysisRepository` | `JpaFraudAnalysisRepository` |
| `IModelEvaluationRepository` | `JpaModelEvaluationRepository` |
| `IReportGenerator` | `OpenPdfReportGenerator` |
| `IUserRepository` | `JpaUserRepository` |
| `ISessionTokenRepository` | `JpaSessionTokenRepository` |
| `ILoginAttemptsRepository` | `JpaLoginAttemptsRepository` |
| `IPasswordResetCodeRepository` | `JpaPasswordResetCodeRepository` |
| `IAccessTokenIssuer` | `JwtAccessTokenIssuer` |
| `IAccessTokenVerifier` | `JwtAccessTokenVerifier` |
| `IPasswordHasher` | `Argon2PasswordHasher` |
| `IPiiHasher` | `HmacPiiHasher` |
| `ISecretGenerator` | `RandomSecretGenerator` |
| `IPasswordResetSender` | `SmtpPasswordResetSender` |
| `ILoginRateLimiter` | `InMemoryLoginRateLimiter` |
| `IRateLimiter` | `InMemoryRateLimiter` |

## Authentication

A login opens a session that lasts 4 hours. The access token lasts 15 minutes and is renewed by the server while the session is valid; the refresh token stays the same until it expires or the user logs out. Only the hash of the refresh token is stored.

### Login

```mermaid
sequenceDiagram
    actor User
    participant API as AuthenticationController
    participant Auth as AuthenticationService
    participant DB as PostgreSQL

    User->>API: POST /api/v1/auth/login
    API->>Auth: login(username, password)
    Auth->>Auth: check the rate limit of the username
    Auth->>DB: find user and failed attempts
    Auth->>Auth: verify the Argon2id hash
    alt unknown, inactive, locked or wrong password
        Auth-->>API: InvalidCredentialsException
        API-->>User: 401, same message for every cause
    else valid credentials
        Auth->>DB: open session, store the refresh token hash
        Auth-->>API: access token and refresh token
        API-->>User: 200 and session cookies
    end
```

### Authenticated request and automatic renewal

```mermaid
sequenceDiagram
    actor User
    participant Filter as BearerTokenAuthenticationFilter
    participant Auth as Application services
    participant DB as PostgreSQL

    User->>Filter: request with Authorization header or cookie
    Filter->>Auth: authenticate(access token)
    Auth->>DB: is the session active?
    alt token and session valid
        Filter-->>User: request proceeds
    else access token missing or expired, refresh token cookie present
        Filter->>Auth: refresh(refresh token)
        Auth->>DB: find the session by the token hash
        alt session can be refreshed
            Filter-->>User: new access token cookie, request proceeds
        else expired or logged out
            Filter-->>User: 401 on protected routes
        end
    end
```

### Logout

```mermaid
sequenceDiagram
    actor User
    participant API as AuthenticationController
    participant Auth as AuthenticationService
    participant DB as PostgreSQL

    User->>API: POST /api/v1/auth/logout
    API->>Auth: logout
    Auth->>DB: revoke the session
    API-->>User: session cookies removed
```

## Model training and prediction

Training imports the dataset file into PostgreSQL when it is new, trains J48 in the background from the stored examples, publishes the model only on success and records its cross-validation metrics. A prediction combines the model probability with the fraud rules and stores the analysis with its reasons.

## Packages

```text
com.ai.ml.weka.fraud
├── domain            models, exceptions and fraud rules
├── application
│   ├── port/in       use case interfaces
│   ├── port/out      interfaces implemented by the infrastructure
│   └── service       use cases
├── infrastructure    config, data, mail, monitoring, persistence, report, security, weka
└── presentation/rest
    ├── controller, request, response
    ├── exception     ProblemDetail mapping
    ├── security      authentication, route rules, IP rate limit, 401/403/429
    └── documentation OpenAPI
```
