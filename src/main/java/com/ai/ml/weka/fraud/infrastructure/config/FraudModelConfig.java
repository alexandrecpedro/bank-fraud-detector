package com.ai.ml.weka.fraud.infrastructure.config;

import com.ai.ml.weka.fraud.domain.model.analysis.FraudThreshold;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FraudModelConfig {
    @Bean
    public FraudThreshold fraudThreshold(@Value("${fraud.model.threshold:0.5}") double threshold) {
        return new FraudThreshold(threshold);
    }
}
