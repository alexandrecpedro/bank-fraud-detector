package com.ai.ml.weka.fraud.application.service.credential;

import com.ai.ml.weka.fraud.application.port.out.ILoginAttemptsRepository;
import com.ai.ml.weka.fraud.application.port.out.IPasswordHasher;
import com.ai.ml.weka.fraud.application.port.out.IUserRepository;
import com.ai.ml.weka.fraud.domain.exception.InvalidCredentialsException;
import com.ai.ml.weka.fraud.domain.model.user.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Component
public class CurrentPasswordVerifier implements ICurrentPasswordVerifier {
    private static final Logger LOGGER = LoggerFactory.getLogger(CurrentPasswordVerifier.class);

    private final IUserRepository userRepository;
    private final IPasswordHasher passwordHasher;
    private final ILoginAttemptsRepository loginAttemptsRepository;
    private final Clock clock;

    public CurrentPasswordVerifier(
        IUserRepository userRepository,
        IPasswordHasher passwordHasher,
        ILoginAttemptsRepository loginAttemptsRepository,
        Clock clock
    ) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.loginAttemptsRepository = loginAttemptsRepository;
        this.clock = clock;
    }

    @Override
    public User verify(UUID userId, String currentPassword) {
        Instant now = this.clock.instant();
        User user = this.userRepository.findById(userId)
            .filter(User::active)
            .filter(candidate -> !this.loginAttemptsRepository.findByUserId(candidate.id()).isLocked(now))
            .orElseThrow(InvalidCredentialsException::new);

        if (!this.passwordHasher.matches(currentPassword, user.passwordHash())) {
            this.loginAttemptsRepository.update(user.id(), attempts -> attempts.registerFailure(now));
            LOGGER.warn("Failed password confirmation of user {}", user.id());
            throw new InvalidCredentialsException();
        }
        return user;
    }
}
