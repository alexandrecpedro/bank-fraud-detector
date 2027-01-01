package com.ai.ml.weka.fraud.application.service.credential;

import com.ai.ml.weka.fraud.application.port.out.ILoginAttemptsRepository;
import com.ai.ml.weka.fraud.application.port.out.IPasswordHasher;
import com.ai.ml.weka.fraud.application.port.out.ISessionTokenRepository;
import com.ai.ml.weka.fraud.application.port.out.IUserRepository;
import com.ai.ml.weka.fraud.domain.model.user.LoginAttempts;
import com.ai.ml.weka.fraud.domain.model.user.Password;
import com.ai.ml.weka.fraud.domain.model.user.User;
import org.springframework.stereotype.Component;

import java.time.Clock;

@Component
public class PasswordReplacer implements IPasswordReplacer {
    private final IUserRepository userRepository;
    private final IPasswordHasher passwordHasher;
    private final ILoginAttemptsRepository loginAttemptsRepository;
    private final ISessionTokenRepository sessionTokenRepository;
    private final Clock clock;

    public PasswordReplacer(
        IUserRepository userRepository,
        IPasswordHasher passwordHasher,
        ILoginAttemptsRepository loginAttemptsRepository,
        ISessionTokenRepository sessionTokenRepository,
        Clock clock
    ) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.loginAttemptsRepository = loginAttemptsRepository;
        this.sessionTokenRepository = sessionTokenRepository;
        this.clock = clock;
    }

    @Override
    public void replace(User user, Password newPassword) {
        this.userRepository.save(user.withPasswordHash(this.passwordHasher.hash(newPassword.value())));
        this.loginAttemptsRepository.update(user.id(), attempts -> LoginAttempts.none());
        this.sessionTokenRepository.revokeAllByUserId(user.id(), this.clock.instant());
    }
}
