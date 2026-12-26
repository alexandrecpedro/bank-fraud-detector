package com.ai.ml.weka.fraud.infrastructure.data;

import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.training.TrainingExample;
import com.ai.ml.weka.fraud.domain.model.Transaction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import weka.core.converters.CSVLoader;

import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;

public class WekaTrainingDataReaderTest {
    private final WekaTrainingDataReader reader = new WekaTrainingDataReader();

    @Test
    void readsColumnsByNameRegardlessOfTheirOrder() {
        Resource resource = csv("""
                isFraud,amount,origin
                yes,5000,international
                no,200,domestic
                """);

        assertThat(this.reader.read(resource, new CSVLoader())).containsExactly(
            new TrainingExample(new Transaction(5000, EOrigin.INTERNATIONAL), true),
            new TrainingExample(new Transaction(200, EOrigin.DOMESTIC), false));
    }

    @Test
    void reportsAResourceThatCannotBeRead() {
        Resource resource = new ClassPathResource("data/missing.csv");

        assertThatThrownBy(() -> this.reader.read(resource, new CSVLoader()))
            .isInstanceOf(UncheckedIOException.class)
            .hasMessageStartingWith("Could not read the training data: ");
    }

    @ParameterizedTest(name = "skips the row \"{0}\"")
    @ValueSource(strings = {
        "-10,domestic,no",
        "300,unknown,no",
        "?,domestic,no",
        "300,domestic,maybe"
    })
    void skipsAnInvalidRow(String invalidRow) {
        Resource resource = csv("""
            amount,origin,isFraud
            5000,international,yes
            %s
            200,domestic,no
            """.formatted(invalidRow));

        assertThat(this.reader.read(resource, new CSVLoader())).containsExactly(
            new TrainingExample(new Transaction(5000, EOrigin.INTERNATIONAL), true),
            new TrainingExample(new Transaction(200, EOrigin.DOMESTIC), false));
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("unusableData")
    void rejectsUnusableData(String content, String expectedMessage) {
        Resource resource = csv(content);

        assertThatThrownBy(() -> this.reader.read(resource, new CSVLoader()))
            .isInstanceOf(IllegalStateException.class)
            .hasMessage(expectedMessage);
    }

    private static Stream<Arguments> unusableData() {
        return Stream.of(
            arguments("""
                amount,origin
                5000,international
                """, "Missing attribute in training data: isFraud"),
            arguments("""
                amount,origin,isFraud
                high,international,yes
                """, "Attribute in training data must be numeric: amount"),
            arguments("""
                amount,origin,isFraud
                200,domestic,no
                300,domestic,no
                """, "Training data must contain both fraud and legitimate examples!"));
    }

    private static Resource csv(String content) {
        return new ByteArrayResource(content.getBytes(StandardCharsets.UTF_8));
    }
}
