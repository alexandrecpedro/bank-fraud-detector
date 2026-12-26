package com.ai.ml.weka.fraud.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI fraudOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Bank Fraud Detection API")
                .version("v1")
                .description("Classifies bank transactions using a Weka model."));
    }
}
