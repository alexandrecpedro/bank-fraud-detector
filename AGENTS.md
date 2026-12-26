# AGENTS.md

API REST de detecção de fraude bancária (estudo de IA): Java 25, Spring Boot, Weka (J48), PostgreSQL, Flyway, Maven Wrapper.

## Rodar

Pré-requisitos: JDK 25 e Docker.

```sh
cp -n .env.example .env   # não sobrescreve um .env existente
docker compose up -d --wait
./mvnw spring-boot:run
```

- Swagger: http://localhost:8080/swagger-ui.html
- Saúde e métricas: `/actuator/health`, `/actuator/metrics`
- Testes: `./mvnw test` (o `AppTest` precisa do banco no ar)
- Vulnerabilidades: `NVD_API_KEY=<chave> ./mvnw verify -Psecurity`

## Arquitetura (`com.ai.ml.weka.fraud`)

- `domain`: modelos e exceções em Java puro; `model` tem os subpacotes `analysis`, `paging` e `training`.
- `application`: serviços e portas (`port`); não depende de `infrastructure`.
- `infrastructure`: Weka, JPA, configuração, monitoramento; implementa as portas.
- `presentation.rest`: `controller` (endpoints), `request` e `response` (DTOs), `exception` (tratamento de erros).

## Convenções

- Clean Code, SOLID e Clean Architecture.
- Código, mensagens e OpenAPI em inglês.
- Portas com prefixo `I`; injeção por construtor com `private final`.
- Enums com prefixo `E` no nome do tipo (`EOrigin`, `EFraudLabel`); campos e variáveis não levam o prefixo (`origin`).
- Dados de treino (fictícios) em `src/main/resources/data`, com as colunas `amount`, `origin` e `isFraud`; `transactions.arff` e `transactions.csv` têm os mesmos exemplos, altere os dois juntos.
- A fonte é escolhida em `fraud.model.training-source`: `arff` (padrão, `ArffTrainingDataProvider`) ou `csv` (`CsvTrainingDataProvider`); o `fraud.model.training-data` troca o arquivo da fonte ativa.
- Leitura e validação dos datasets ficam no `WekaTrainingDataReader`; cada provider só escolhe o `Loader` do Weka.
- `record` para domínio e DTOs; invariantes no construtor compacto.
- Robustez do treino: linha inválida no dataset é ignorada com `warn`; coluna ausente, `amount` não numérico ou falta de uma das classes (fraude e legítima) recusam o treino.
- O `WekaFraudDetector` treina uma cópia do classificador e só a publica se der certo; um retreino com falha mantém o modelo anterior.
- Treino em background pelo `ModelTrainingService` (usa um `Executor`), tanto na subida (`ModelTrainingRunner`) quanto pelo endpoint; um treino por vez.
- `POST /api/v1/fraud/model/training` responde 202 (ou 409 se já houver treino); `GET` no mesmo caminho devolve o estado da última tentativa (`ETrainingStatus`: `NOT_TRAINED`, `TRAINING`, `READY`, `FAILED`). Sem autenticação.
- Falha no treino não derruba a aplicação; sem modelo anterior, a saúde fica `OUT_OF_SERVICE` e as previsões respondem 503; não há nova tentativa automática.
- Viram 503: `ModelNotReadyException` e banco indisponível (`DataAccessResourceFailureException`, `CannotCreateTransactionException`, `JpaSystemException` com conexão perdida); `IllegalStateException` é erro inesperado (500).
- `GET /api/v1/fraud/analyses` é paginado e devolve `PagedResponse`: `page` (a partir de 1), `size` (padrão 20, máximo 100) e `sort` (`analyzedAt` ou `amount`, com `,asc` ou `,desc`; sem direção é `asc`; padrão `analyzedAt,desc`), com desempate por `id`.
- Filtros opcionais e combináveis: `origin`, `isFraud`, `minAmount`, `maxAmount`, `from` e `to` (instantes ISO-8601); os limites são inclusivos.
- Parâmetro inválido ou intervalo invertido responde 400; `GET /api/v1/fraud/analyses/{id}` responde 404 (`AnalysisNotFoundException`) se não existir.
- As análises são só de leitura pela API: sem atualização nem exclusão.
- Filtro novo entra no `FraudAnalysisFilter`, no `AnalysisSearchRequest` e no mapa do `FraudAnalysisSpecifications`; prefira `Map` a cadeias de `if`.
- Falha ao salvar o histórico não derruba a previsão: registra `error` e conta em `fraud.analyses.save.failures`.
- Espera por conexão com o banco limitada a 2 s (`spring.datasource.hikari.connection-timeout`); o banco continua obrigatório para subir (Flyway).
- Entidades JPA separadas do domínio (`fromDomain`, `toDomain`).
- Logs SLF4J com `{}`, sem segredos.
- Erros como `ProblemDetail` no `ApiExceptionHandler`; 5xx sem detalhes internos.
- Endpoints sob `/api/v1`, com anotações OpenAPI.
- Esquema muda só por migração Flyway nova (`db/migration/V<n>__descricao.sql`); não edite as aplicadas.
- Testes com JUnit 5, AssertJ e Mockito; unitários sem contexto Spring; controllers com `standaloneSetup`; mesmo pacote da classe testada.
- Versões ficam a cargo do Spring Boot; as fixadas por CVE têm comentário no `pom.xml`.
- Nunca versionar o `.env`.
