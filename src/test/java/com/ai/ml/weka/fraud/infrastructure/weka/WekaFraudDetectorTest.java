package com.ai.ml.weka.fraud.infrastructure.weka;

import com.ai.ml.weka.fraud.application.port.out.ITrainingDataProvider;
import com.ai.ml.weka.fraud.domain.exception.FraudDetectionException;
import com.ai.ml.weka.fraud.domain.exception.ModelNotReadyException;
import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.Transaction;
import com.ai.ml.weka.fraud.infrastructure.data.ArffTrainingDataProvider;
import com.ai.ml.weka.fraud.infrastructure.data.CsvTrainingDataProvider;
import com.ai.ml.weka.fraud.infrastructure.data.InMemoryTrainingDataProvider;
import com.ai.ml.weka.fraud.infrastructure.data.WekaTrainingDataReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.Resource;
import weka.classifiers.trees.J48;
import weka.core.converters.ArffLoader;
import weka.core.converters.CSVLoader;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.isA;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WekaFraudDetectorTest {
    private static final double THRESHOLD = 0.5;

    @Mock
    private WekaTrainingDataReader wekaTrainingDataReader;

    @Mock
    private Resource trainingData;

    @TransactionCases
    void classifiesWithInMemorySource(double amount, EOrigin origin, boolean expectedFraud) {
        assertClassification(new InMemoryTrainingDataProvider(), amount, origin, expectedFraud);
    }

    @TransactionCases
    void classifiesWithArffSource(double amount, EOrigin origin, boolean expectedFraud) {
        when(this.wekaTrainingDataReader.read(same(this.trainingData), isA(ArffLoader.class)))
                .thenReturn(new InMemoryTrainingDataProvider().getExamples());

        assertClassification(new ArffTrainingDataProvider(this.wekaTrainingDataReader, this.trainingData)::getExamples,
                amount, origin, expectedFraud);
    }

    @TransactionCases
    void classifiesWithCsvSource(double amount, EOrigin origin, boolean expectedFraud) {
        when(this.wekaTrainingDataReader.read(same(this.trainingData), isA(CSVLoader.class)))
                .thenReturn(new InMemoryTrainingDataProvider().getExamples());

        assertClassification(new CsvTrainingDataProvider(this.wekaTrainingDataReader, this.trainingData)::getExamples,
                amount, origin, expectedFraud);
    }

    @Test
    void rejectsPredictionsBeforeTraining() {
        WekaFraudDetector wekaFraudDetector = new WekaFraudDetector(
            new J48(), new InMemoryTrainingDataProvider(), new WekaTransactionMapper()
        );

        assertThat(wekaFraudDetector.isReady()).isFalse();
        assertThatThrownBy(() -> wekaFraudDetector.fraudProbability(new Transaction(5000, EOrigin.INTERNATIONAL)))
            .isInstanceOf(ModelNotReadyException.class);
    }

    @Test
    void keepsThePreviousModelWhenRetrainingFails() {
        ITrainingDataProvider trainingDataProvider = mock(ITrainingDataProvider.class);
        when(trainingDataProvider.getExamples())
            .thenReturn(new InMemoryTrainingDataProvider().getExamples())
            .thenThrow(new IllegalStateException("Broken training data!"));

        WekaFraudDetector wekaFraudDetector = new WekaFraudDetector(
            new J48(), trainingDataProvider, new WekaTransactionMapper()
        );
        wekaFraudDetector.train();

        assertThatThrownBy(wekaFraudDetector::train).isInstanceOf(FraudDetectionException.class);
        assertThat(wekaFraudDetector.fraudProbability(new Transaction(5000, EOrigin.INTERNATIONAL)))
            .isGreaterThan(THRESHOLD);
    }

    private static void assertClassification(ITrainingDataProvider trainingDataProvider,
                                             double amount, EOrigin origin, boolean expectedFraud) {
        WekaFraudDetector detector = new WekaFraudDetector(
                new J48(), trainingDataProvider, new WekaTransactionMapper());
        detector.train();

        double probability = detector.fraudProbability(new Transaction(amount, origin));

        assertThat(probability).isBetween(0.0, 1.0);
        assertThat(probability >= THRESHOLD).isEqualTo(expectedFraud);
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @ParameterizedTest(name = "{0} {1} -> fraud={2}")
    @CsvSource({
            "5000, INTERNATIONAL, true",
            "200, DOMESTIC, false",
            "10000, INTERNATIONAL, true",
            "150, DOMESTIC, false",
            "7500, INTERNATIONAL, true",
            "300, DOMESTIC, false",
            "8000, INTERNATIONAL, true",
            "400, DOMESTIC, false",
            "401, DOMESTIC, true",
            "1, INTERNATIONAL, false"
    })
    private @interface TransactionCases {
    }
}
