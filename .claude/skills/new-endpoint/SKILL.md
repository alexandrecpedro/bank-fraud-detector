---
name: new-endpoint
description: Guide the creation of an endpoint through the hexagonal layers, one file at a time.
argument-hint: "<method, path and purpose>"
disable-model-invocation: true
---

New endpoint: $ARGUMENTS

Read `.claude/rules/rest-api.md` and the closest existing endpoint. List the files needed, then show one at a time, inside out:

1. domain model or exception, only if needed;
2. `port.in` use case (and `port.out` if it needs new infrastructure);
3. service and its test;
4. adapter, and a new Flyway migration if the schema changes;
5. request and response records, controller with OpenAPI annotations, and its `standaloneSetup` test;
6. the route and its roles in `SecurityConfig.ACCESS_RULES` (unlisted routes are denied);
7. the API table in `README.md`, with the role.
