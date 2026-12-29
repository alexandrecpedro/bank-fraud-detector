---
paths:
  - "src/**/persistence/**"
  - "src/main/resources/db/**"
  - "src/main/resources/application*"
  - "src/**/*Repository*"
---

# Persistence

- `fraudProbability` and `reasons` are stored with each analysis and returned by the history endpoints; analyses stored before migration `V5` have a null probability and no reasons. Reasons live in a child table without a `CHECK` on their names and are read in the enum declaration order.
- A failure to save the history does not fail the prediction: it logs an `error` and counts in `fraud.analyses.save.failures`.
- Waiting for a database connection is limited to 2 s (`spring.datasource.hikari.connection-timeout`); the database is still required at startup (Flyway).
- JPA entities are separate from the domain (`fromDomain`, `toDomain`).
- The schema changes only through a new Flyway migration (`db/migration/V<n>__description.sql`); do not edit applied ones.
- `transaction_origin` is a reference table: a new `EOrigin` value needs a migration that inserts it.
