package com.ai.ml.weka.fraud.e2e;

import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.analysis.EFraudReason;
import com.ai.ml.weka.fraud.domain.model.training.ETrainingStatus;
import com.ai.ml.weka.fraud.presentation.rest.response.*;
import com.ai.ml.weka.fraud.support.TestApiKeys;
import com.ai.ml.weka.fraud.support.TestApiKeyConfiguration;
import com.ai.ml.weka.fraud.support.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.params.provider.Arguments.arguments;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
@Import({TestcontainersConfiguration.class, TestApiKeyConfiguration.class})
public class FraudApiIT {
    private static final String PREDICTIONS = "/api/v1/fraud/predictions";
    private static final String ANALYSES = "/api/v1/fraud/analyses";
    private static final String TRAINING = "/api/v1/fraud/model/training";
    private static final String REPORT = "/api/v1/fraud/report";
    private static final String LATEST_EVALUATION = "/api/v1/fraud/model/evaluation";
    private static final String EVALUATIONS = "/api/v1/fraud/model/evaluations";
    private static final double THRESHOLD = 0.5;

    @Autowired
    private RestTestClient anonymousClient;

    /** Sends the admin key; predictions use the client key instead. */
    private RestTestClient client;

    @Autowired
    private JdbcClient jdbcClient;

    @BeforeEach
    void setUp() {
        this.client = this.anonymousClient.mutate()
            .defaultHeader(TestApiKeys.HEADER, TestApiKeys.ADMIN)
            .build();
        await().atMost(Duration.ofSeconds(30))
            .until(() -> trainingStatus() == ETrainingStatus.READY);
        this.jdbcClient.sql("DELETE FROM fraud_analysis").update();
    }

    static Stream<Arguments> predictions() {
        return Stream.of(
            arguments(200.0, EOrigin.DOMESTIC, List.of()),
            arguments(5000.0, EOrigin.INTERNATIONAL, List.of(EFraudReason.MODEL)),
            arguments(25000.0, EOrigin.DOMESTIC,
                List.of(EFraudReason.MODEL, EFraudReason.AMOUNT_ABOVE_LIMIT)),
            arguments(1.0, EOrigin.DOMESTIC, List.of(EFraudReason.CARD_TESTING))
        );
    }

    @ParameterizedTest
    @MethodSource("predictions")
    void classifiesTransaction(double amount, EOrigin origin, List<EFraudReason> reasons) {
        FraudPredictionResponse response = predict(amount, origin);

        assertThat(response).isEqualTo(new FraudPredictionResponse(
            amount, origin, !reasons.isEmpty(), reasons, response.fraudProbability()));
        assertThat(response.fraudProbability()).isBetween(0.0, 1.0);
        assertThat(response.fraudProbability() >= THRESHOLD)
            .isEqualTo(reasons.contains(EFraudReason.MODEL));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
        sort=amount,asc              | 200,5000,25000
        sort=amount,desc             | 25000,5000,200
        isFraud=true&sort=amount,asc | 5000,25000
        origin=DOMESTIC&sort=amount  | 200,25000
        minAmount=200&maxAmount=5000&sort=amount | 200,5000
        page=2&size=2&sort=amount    | 25000
        """)
    void searchesHistory(String query, String expectedAmounts) {
        predict(5000.0, EOrigin.INTERNATIONAL);
        predict(200.0, EOrigin.DOMESTIC);
        predict(25000.0, EOrigin.DOMESTIC);

        PagedResponse<FraudAnalysisResponse> page = search(query);

        assertThat(page.content())
            .extracting(FraudAnalysisResponse::amount)
            .containsExactlyElementsOf(Stream.of(expectedAmounts.split(","))
                .map(Double::valueOf)
                .toList());
    }

    @Test
    void findsStoredAnalysisById() {
        predict(5000.0, EOrigin.INTERNATIONAL);
        FraudAnalysisResponse stored = search("size=1").content().getFirst();

        this.client.get().uri(ANALYSES + "/{id}", stored.id())
            .exchange()
            .expectStatus().isOk()
            .expectBody(FraudAnalysisResponse.class)
            .isEqualTo(stored);
    }

    @ParameterizedTest
    @CsvSource({
        ANALYSES + "/999999, NOT_FOUND",
        ANALYSES + "?page=0, BAD_REQUEST",
        ANALYSES + "?size=101, BAD_REQUEST",
        "'" + ANALYSES + "?sort=id,asc', BAD_REQUEST",
        ANALYSES + "?minAmount=10&maxAmount=1, BAD_REQUEST",
        EVALUATIONS + "/999999, NOT_FOUND",
        EVALUATIONS + "/abc, BAD_REQUEST",
        EVALUATIONS + "?page=0, BAD_REQUEST",
        EVALUATIONS + "?size=101, BAD_REQUEST",
        ANALYSES + "?page=2147483647&size=100, BAD_REQUEST",
        EVALUATIONS + "?page=2147483647&size=100, BAD_REQUEST"
    })
    void rejectsInvalidQuery(String uri, HttpStatus status) {
        this.client.get().uri(uri)
            .exchange()
            .expectStatus().isEqualTo(status)
            .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{\"amount\": -1, \"origin\": \"DOMESTIC\"}",
        "{\"amount\": 10, \"origin\": \"MARS\"}",
        "{}"
    })
    void rejectsInvalidTransaction(String body) {
        this.anonymousClient.post().uri(PREDICTIONS)
            .header(TestApiKeys.HEADER, TestApiKeys.CLIENT)
            .contentType(MediaType.APPLICATION_JSON)
            .body(body)
            .exchange()
            .expectStatus().isBadRequest()
            .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
    }

    @Test
    void downloadsReportBuiltFromStoredData() throws IOException {
        predict(5000.0, EOrigin.INTERNATIONAL);
        predict(200.0, EOrigin.DOMESTIC);
        predict(25000.0, EOrigin.DOMESTIC);
        int totalExamples = this.jdbcClient
            .sql("SELECT total_examples FROM model_evaluation ORDER BY evaluated_at DESC LIMIT 1")
            .query(Integer.class)
            .single();

        byte[] pdf = this.client.get().uri(REPORT)
            .exchange()
            .expectStatus().isOk()
            .expectHeader().contentType(MediaType.APPLICATION_PDF)
            .expectHeader().valueEquals(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"fraud-report.pdf\"")
            .expectBody(byte[].class)
            .returnResult()
            .getResponseBody();

        assertThat(textWithoutSpaces(pdf)).contains(
            "Totalexamples" + totalExamples,
            "Totalanalyses3",
            "Totalfrauds2",
            "5000.00",
            "25000.00",
            "200.00",
            "INTERNATIONAL",
            "AMOUNT_ABOVE_LIMIT");
    }

    @Test
    void keepsEvaluationHistoryAcrossTrainings() {
        ModelEvaluationResponse previous = latestEvaluation();

        train();

        ModelEvaluationResponse latest = latestEvaluation();
        assertThat(latest.id()).isGreaterThan(previous.id());
        assertThat(evaluations().content()).containsSubsequence(latest, previous);
    }

    @Test
    void findsStoredEvaluationById() {
        ModelEvaluationResponse stored = latestEvaluation();

        this.client.get().uri(EVALUATIONS + "/{id}", stored.id())
            .exchange()
            .expectStatus().isOk()
            .expectBody(ModelEvaluationResponse.class)
            .isEqualTo(stored);
    }

    private void train() {
        this.client.post().uri(TRAINING)
            .exchange()
            .expectStatus().isAccepted();
        await().atMost(Duration.ofSeconds(30))
            .until(() -> trainingStatus() == ETrainingStatus.READY);
    }

    private ModelEvaluationResponse latestEvaluation() {
        ModelEvaluationResponse response = this.client.get().uri(LATEST_EVALUATION)
            .exchange()
            .expectStatus().isOk()
            .expectBody(ModelEvaluationResponse.class)
            .returnResult()
            .getResponseBody();

        return Objects.requireNonNull(response, "Evaluation response has no body!");
    }

    private PagedResponse<ModelEvaluationResponse> evaluations() {
        PagedResponse<ModelEvaluationResponse> response = this.client.get().uri(EVALUATIONS)
            .exchange()
            .expectStatus().isOk()
            .expectBody(new ParameterizedTypeReference<PagedResponse<ModelEvaluationResponse>>() {
            })
            .returnResult()
            .getResponseBody();

        return Objects.requireNonNull(response, "Evaluation history response has no body!");
    }

    private ETrainingStatus trainingStatus() {
        ModelTrainingResponse response = client.get().uri(TRAINING)
            .exchange()
            .expectStatus().isOk()
            .expectBody(ModelTrainingResponse.class)
            .returnResult()
            .getResponseBody();

        return Objects.requireNonNull(response, "Training response has no body!").status();
    }

    private FraudPredictionResponse predict(double amount, EOrigin origin) {
        return this.anonymousClient.post().uri(PREDICTIONS)
            .header(TestApiKeys.HEADER, TestApiKeys.CLIENT)
            .contentType(MediaType.APPLICATION_JSON)
            .body(new TransactionPayload(amount, origin))
            .exchange()
            .expectStatus().isOk()
            .expectBody(FraudPredictionResponse.class)
            .returnResult()
            .getResponseBody();
    }

    private PagedResponse<FraudAnalysisResponse> search(String query) {
        return this.client.get().uri(ANALYSES + "?" + query)
            .exchange()
            .expectStatus().isOk()
            .expectBody(new ParameterizedTypeReference<PagedResponse<FraudAnalysisResponse>>() {
            })
            .returnResult()
            .getResponseBody();
    }

    private static String textWithoutSpaces(byte[] pdf) throws IOException {
        try (PdfReader reader = new PdfReader(pdf)) {
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            StringBuilder text = new StringBuilder();
            for (int page = 1; page <= reader.getNumberOfPages(); page++) {
                text.append(extractor.getTextFromPage(page));
            }
            return text.toString().replaceAll("\\s", "");
        }
    }

    private record TransactionPayload(double amount, EOrigin origin) {
    }
}
