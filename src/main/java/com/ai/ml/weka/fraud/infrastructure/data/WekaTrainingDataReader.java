package com.ai.ml.weka.fraud.infrastructure.data;

import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.training.TrainingExample;
import com.ai.ml.weka.fraud.domain.model.Transaction;
import com.ai.ml.weka.fraud.infrastructure.weka.EDatasetAttribute;
import com.ai.ml.weka.fraud.infrastructure.weka.EFraudLabel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import weka.core.Attribute;
import weka.core.Instance;
import weka.core.Instances;
import weka.core.converters.Loader;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

@Component
public class WekaTrainingDataReader {
    private static final Logger log = LoggerFactory.getLogger(WekaTrainingDataReader.class);

    public List<TrainingExample> read(Resource resource, Loader loader) {
        log.info("Loading data from file {}", resource.getFilename());
        Instances dataset = load(resource, loader);
        Attribute amount = numericAttribute(dataset, EDatasetAttribute.AMOUNT.getLabel());
        Attribute origin = attribute(dataset, EDatasetAttribute.ORIGIN.getLabel());
        Attribute isFraud = attribute(dataset, EDatasetAttribute.IS_FRAUD.getLabel());

        List<TrainingExample> trainingExamples = IntStream.range(0, dataset.numInstances())
            .mapToObj(index -> parseRow(dataset.instance(index), index + 1, amount, origin, isFraud))
            .flatMap(Optional::stream)
            .toList();

        requireBothClasses(trainingExamples);
        log.info("Loaded {} of {} training examples", trainingExamples.size(), dataset.numInstances());
        return trainingExamples;
    }

    private static Instances load(Resource source, Loader loader) {
        try (InputStream input = source.getInputStream()) {
            loader.setSource(input);
            return loader.getDataSet();
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not read the training data: " + source, ex);
        }
    }

    private static Attribute numericAttribute(Instances dataset, String name) {
        Attribute attribute = attribute(dataset, name);
        if (!attribute.isNumeric()) {
            throw new IllegalStateException("Attribute in training data must be numeric: " + name);
        }
        return attribute;
    }

    private static Attribute attribute(Instances dataset, String name) {
        Attribute attribute = dataset.attribute(name);
        if (attribute == null) {
            throw new IllegalStateException("Missing attribute in training data: " + name);
        }
        return attribute;
    }

    private static Optional<TrainingExample> parseRow(Instance instanceRow,
                                                      int rowNumber,
                                                      Attribute amount,
                                                      Attribute origin,
                                                      Attribute isFraud) {
        try {
            return Optional.of(toExample(instanceRow, amount, origin, isFraud));
        } catch (IllegalArgumentException ex) {
            log.warn("Skipping invalid training data row {}: {}", rowNumber, ex.getMessage());
            return Optional.empty();
        }
    }

    private static void requireBothClasses(List<TrainingExample> trainingExamples) {
        if (trainingExamples.stream().map(TrainingExample::isFraud).distinct().count() < 2) {
            throw new IllegalStateException(
                "Training data must contain both fraud and legitimate examples!");
        }
    }

    private static TrainingExample toExample(Instance row,
                                             Attribute amount,
                                             Attribute origin,
                                             Attribute isFraud) {
        Transaction transaction = new Transaction(
            row.value(amount),
            EOrigin.fromLabel(row.stringValue(origin)));

        EFraudLabel fraudLabel = EFraudLabel.fromLabel(row.stringValue(isFraud));

        return new TrainingExample(transaction, fraudLabel.getIsFraud());
    }
}
