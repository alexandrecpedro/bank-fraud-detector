package com.ai.ml.weka.fraud.infrastructure.config;

import com.ai.ml.weka.fraud.application.port.in.IInitialAdminRegistration;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Registers the initial administrator at startup, when one is configured.
 */
@Component
@EnableConfigurationProperties(InitialAdminProperties.class)
public class InitialAdminRunner implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(InitialAdminRunner.class);
    private final IInitialAdminRegistration initialAdminRegistration;
    private final InitialAdminProperties properties;

    public InitialAdminRunner(IInitialAdminRegistration initialAdminRegistration,
                              InitialAdminProperties properties) {
        this.initialAdminRegistration = initialAdminRegistration;
        this.properties = properties;
    }

    @Override
    public void run(@NonNull ApplicationArguments args) {
        if (this.properties.isNotConfigured()) {
            log.warn("Initial administrator not configured, none will be registered");
            return;
        }
        this.initialAdminRegistration.registerInitialAdmin(this.properties.toNewUser());
    }
}
