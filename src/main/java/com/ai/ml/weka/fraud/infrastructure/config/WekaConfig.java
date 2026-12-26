package com.ai.ml.weka.fraud.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import weka.classifiers.Classifier;
import weka.classifiers.trees.J48;

@Configuration
public class WekaConfig {
    @Bean
    public Classifier classifier() {
        return new J48();
    }
}
