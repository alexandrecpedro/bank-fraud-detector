package com.ai.ml.weka.fraud.infrastructure.config;

import com.ai.ml.weka.fraud.application.port.in.IInitialAdminRegistration;
import com.ai.ml.weka.fraud.domain.exception.EErrorMessage;
import com.ai.ml.weka.fraud.domain.exception.InvalidRequestException;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
import com.ai.ml.weka.fraud.domain.model.user.NewUser;
import com.ai.ml.weka.fraud.domain.model.user.Username;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.ApplicationArguments;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
public class InitialAdminRunnerTest {
    private static final String NAME = "Initial Admin";
    private static final String USERNAME = "admin";
    private static final String EMAIL = "admin@example.com";
    private static final String PASSWORD = UUID.randomUUID().toString();

    @Mock
    private IInitialAdminRegistration initialAdminRegistration;
    @Mock
    private ApplicationArguments args;
    @Captor
    private ArgumentCaptor<NewUser> newUser;

    @Test
    void registersTheConfiguredAdministrator() {
        runWith(new InitialAdminProperties(NAME, USERNAME, PASSWORD, EMAIL));

        verify(this.initialAdminRegistration).registerInitialAdmin(this.newUser.capture());
        assertThat(this.newUser.getValue().username()).isEqualTo(new Username(USERNAME));
        assertThat(this.newUser.getValue().role()).isEqualTo(ERole.ADMIN);
    }

    @Test
    void registersNobodyWhenNotConfigured() {
        runWith(new InitialAdminProperties("", "", "", ""));

        verifyNoInteractions(this.initialAdminRegistration);
    }

    @Test
    void stopsTheStartupWhenTheConfigurationIsPartial() {
        InitialAdminProperties properties = new InitialAdminProperties(NAME, USERNAME, "", EMAIL);

        assertThatThrownBy(() -> runWith(properties))
            .isInstanceOf(InvalidRequestException.class)
            .hasMessage(EErrorMessage.INVALID_PASSWORD.message());
        verifyNoInteractions(this.initialAdminRegistration);
    }

    private void runWith(InitialAdminProperties properties) {
        new InitialAdminRunner(this.initialAdminRegistration, properties).run(this.args);
    }
}
