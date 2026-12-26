package com.ai.ml.weka.fraud.infrastructure.data;

import com.ai.ml.weka.fraud.application.port.ITrainingDataProvider;
import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.model.training.TrainingExample;
//import org.springframework.stereotype.Component;

import java.util.List;

import static com.ai.ml.weka.fraud.domain.model.EOrigin.DOMESTIC;
import static com.ai.ml.weka.fraud.domain.model.EOrigin.INTERNATIONAL;

//@Component
public class InMemoryTrainingDataProvider implements ITrainingDataProvider {
    @Override
    public List<TrainingExample> getExamples() {
        return List.of(
                // Fraudulent: high amounts, international
                example(5000, INTERNATIONAL, true),
                example(10000, INTERNATIONAL, true),
                example(7500, INTERNATIONAL, true),
                example(8000, INTERNATIONAL, true),
                // Normal: low amounts, domestic
                example(200, DOMESTIC, false),
                example(150, DOMESTIC, false),
                example(400, DOMESTIC, false),
                example(300, DOMESTIC, false),
                // Fraudulent: medium/high amounts, domestic
                example(1000, DOMESTIC, true),
                example(1500, DOMESTIC, true),
                example(20000, DOMESTIC, true)
        );
    }

    private static TrainingExample example(double amount, EOrigin origin, boolean isFraud) {
        return TrainingExample.builder()
                .withAmount(amount)
                .withOrigin(origin)
                .withFraud(isFraud)
                .build();
    }
}
