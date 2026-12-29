---
paths:
  - "src/test/**"
---

# Tests

- Tests use JUnit 5, AssertJ and Mockito; unit tests without a Spring context; controllers with `standaloneSetup`; same package as the class under test.
- A `@SpringBootTest` imports `TestApiKeyConfiguration` along with `TestcontainersConfiguration` (both in the `support` package): it registers the hashes of the dummy `TestApiKeys`, computed at runtime, so tests do not depend on `.env`. Never hardcode a key hash.
- `ArchitectureTest` (ArchUnit, run by `./mvnw test`) enforces the layer dependencies, the absence of cycles between layers, the use of services only through ports, and the `I` (ports) and `E` (enums) prefixes; change the code to satisfy a rule, and change the rule only with an architecture decision. `application` may use only `java`, `domain`, `application`, SLF4J, Spring stereotypes and Micrometer instruments.
