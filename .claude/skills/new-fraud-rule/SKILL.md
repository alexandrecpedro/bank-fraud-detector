---
name: new-fraud-rule
description: Guide the creation of a fraud rule, one file at a time.
argument-hint: "<what the rule detects>"
disable-model-invocation: true
---

New rule: $ARGUMENTS

Read `.claude/rules/fraud-rules.md` and one existing `IFraudRule` with its test. Then show, one file at a time:

1. the new `EFraudReason` value;
2. the class implementing `IFraudRule`, with any setting under `fraud.rules.*`;
3. its unit test;
4. the bean in `FraudRulesConfig`;
5. the reason table and properties in `README.md`.
