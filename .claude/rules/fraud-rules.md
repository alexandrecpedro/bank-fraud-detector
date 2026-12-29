---
paths:
  - "src/**/domain/rule/**"
  - "src/**/*FraudRule*"
  - "src/**/*FraudReason*"
  - "src/**/*FraudAnalysis*"
---

# Fraud rules and verdict

- A prediction is fraud when the model or any `IFraudRule` says so; `reasons` lists all of them (`EFraudReason`, names are part of the API contract).
- The analysis time comes from an injected `Clock` (`ClockConfig`).
- A new fraud rule is a new `EFraudReason` value, a class implementing `IFraudRule` and a bean in `FraudRulesConfig`; settings live under `fraud.rules.*`.
