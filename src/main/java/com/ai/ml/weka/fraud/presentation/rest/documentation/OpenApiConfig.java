package com.ai.ml.weka.fraud.presentation.rest.documentation;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.OAuth2AccessToken;

@Configuration
public class OpenApiConfig {
    private static final String BEARER_FORMAT = "JWT";

    @Bean
    public OpenAPI fraudOpenApi() {
        return new OpenAPI()
            .info(new Info()
                .title("Bank Fraud Detection API")
                .version("v1")
                .description("Classifies bank transactions using a Weka model."))
            .components(new Components()
                .addSecuritySchemes(SecuritySchemes.BEARER, bearerScheme()));
    }

    private static SecurityScheme bearerScheme() {
        return new SecurityScheme()
            .type(SecurityScheme.Type.HTTP)
            .scheme(OAuth2AccessToken.TokenType.BEARER.getValue())
            .bearerFormat(BEARER_FORMAT);
    }
}
