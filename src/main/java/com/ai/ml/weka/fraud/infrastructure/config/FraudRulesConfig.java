package com.ai.ml.weka.fraud.infrastructure.config;

import com.ai.ml.weka.fraud.domain.model.EOrigin;
import com.ai.ml.weka.fraud.domain.rule.AmountLimitRule;
import com.ai.ml.weka.fraud.domain.rule.CardTestingRule;
import com.ai.ml.weka.fraud.domain.rule.IFraudRule;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Configuration
@EnableConfigurationProperties(FraudRulesConfig.FraudRulesProperties.class)
public class FraudRulesConfig {
    @ConfigurationProperties("fraud.rules")
    public record FraudRulesProperties(@DefaultValue Map<EOrigin, Double> amountLimits,
                                       double cardTestingMaxAmount) {
    }

    @Bean
    public IFraudRule amountLimitRule(FraudRulesProperties properties) {
        return new AmountLimitRule(properties.amountLimits());
    }

    @Bean
    public IFraudRule cardTestingRule(FraudRulesProperties properties) {
        return new CardTestingRule(properties.cardTestingMaxAmount());
    }
}
