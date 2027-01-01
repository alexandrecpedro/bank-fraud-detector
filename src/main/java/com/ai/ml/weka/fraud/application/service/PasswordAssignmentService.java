package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.in.IPasswordAssignment;
import com.ai.ml.weka.fraud.application.port.out.ILoginAttemptsRepository;
import com.ai.ml.weka.fraud.application.port.out.IPasswordHasher;
import com.ai.ml.weka.fraud.application.port.out.ISessionTokenRepository;
import com.ai.ml.weka.fraud.application.port.out.IUserRepository;
import com.ai.ml.weka.fraud.domain.exception.RoleNotAllowedException;
import com.ai.ml.weka.fraud.domain.model.user.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.UUID;

@Service
public class PasswordAssignmentService implements IPasswordAssignment {
    private static final Logger LOGGER = LoggerFactory.getLogger(PasswordAssignmentService.class);

    private final IUserRepository userRepository;
    private final IPasswordHasher passwordHasher;
    private final ILoginAttemptsRepository loginAttemptsRepository;
    private final ISessionTokenRepository sessionTokenRepository;
    private final Clock clock;

    public PasswordAssignmentService(IUserRepository userRepository,
                                     IPasswordHasher passwordHasher,
                                     ILoginAttemptsRepository loginAttemptsRepository,
                                     ISessionTokenRepository sessionTokenRepository,
                                     Clock clock) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.loginAttemptsRepository = loginAttemptsRepository;
        this.sessionTokenRepository = sessionTokenRepository;
        this.clock = clock;
    }

    @Override
    public void assignPassword(UUID adminId, String username, Password newPassword) {
        User admin = this.userRepository.findById(adminId)
            .filter(User::active)
            .filter(candidate -> candidate.role() == ERole.ADMIN)
            .orElseThrow(RoleNotAllowedException::new);

        User target = this.userRepository.findByUsername(new Username(username).value())
            .filter(User::active)
            .filter(candidate -> candidate.emailHash() == null)
            .filter(candidate -> !candidate.id().equals(admin.id()))
            .orElseThrow(RoleNotAllowedException::new);

        this.userRepository.save(target.withPasswordHash(this.passwordHasher.hash(newPassword.value())));
        this.loginAttemptsRepository.update(target.id(), attempts -> LoginAttempts.none());
        this.sessionTokenRepository.revokeAllByUserId(target.id(), this.clock.instant());
        LOGGER.info("Administrator {} set the password of user {}", admin.id(), target.id());
    }
}
