package com.ai.ml.weka.fraud.domain.model.training;

import com.ai.ml.weka.fraud.domain.model.EOrigin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.*;

public class TrainingDatasetTest {
    private static final TrainingExample LEGITIMATE = example(100.0, EOrigin.DOMESTIC, false);
    private static final TrainingExample FRAUD = example(50000.0, EOrigin.INTERNATIONAL, true);

    @Test
    void checksumIsASha256InHexadecimal() {
        assertThat(dataset(LEGITIMATE, FRAUD).checksum()).matches("[0-9a-f]{64}");
    }

    @Test
    void checksumDependsOnTheExamplesAndNotOnTheSource() {
        TrainingDataset fromArff = new TrainingDataset("transactions.arff", List.of(LEGITIMATE, FRAUD));
        TrainingDataset fromCsv = new TrainingDataset("transactions.csv", List.of(LEGITIMATE, FRAUD));

        assertThat(fromArff.checksum()).isEqualTo(fromCsv.checksum());
    }

    static Stream<Arguments> differentExamples() {
        return Stream.of(
            Arguments.of("amount", List.of(example(101.0, EOrigin.DOMESTIC, false), FRAUD)),
            Arguments.of("origin", List.of(example(100.0, EOrigin.INTERNATIONAL, false), FRAUD)),
            Arguments.of("label", List.of(example(100.0, EOrigin.DOMESTIC, true), FRAUD)),
            Arguments.of("order", List.of(FRAUD, LEGITIMATE)),
            Arguments.of("size", List.of(LEGITIMATE))
        );
    }

    @ParameterizedTest(name = "different {0}")
    @MethodSource("differentExamples")
    void checksumChangesWithTheExamples(String difference, List<TrainingExample> examples) {
        TrainingDataset changed = new TrainingDataset("transactions.arff", examples);

        assertThat(changed.checksum()).isNotEqualTo(dataset(LEGITIMATE, FRAUD).checksum());
    }

    @Test
    void examplesAreAnImmutableCopy() {
        List<TrainingExample> examples = new ArrayList<>(List.of(LEGITIMATE));
        TrainingDataset dataset = new TrainingDataset("transactions.arff", examples);

        examples.add(FRAUD);

        assertThat(dataset.examples()).containsExactly(LEGITIMATE);
        assertThatThrownBy(() -> dataset.examples().add(FRAUD))
            .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void sourceIsRequired() {
        assertThatNullPointerException()
            .isThrownBy(() -> new TrainingDataset(null, List.of(LEGITIMATE)))
            .withMessage("Source is required!");
    }

    private static TrainingDataset dataset(TrainingExample... examples) {
        return new TrainingDataset("transactions.arff", List.of(examples));
    }

    private static TrainingExample example(double amount, EOrigin origin, boolean isFraud) {
        return TrainingExample.builder()
            .withAmount(amount)
            .withOrigin(origin)
            .withFraud(isFraud)
            .build();
    }
}
