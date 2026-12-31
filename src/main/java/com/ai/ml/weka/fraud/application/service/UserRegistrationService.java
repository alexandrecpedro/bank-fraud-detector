package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.in.IUserRegistration;
import com.ai.ml.weka.fraud.application.port.out.IPasswordHasher;
import com.ai.ml.weka.fraud.application.port.out.IPiiHasher;
import com.ai.ml.weka.fraud.application.port.out.IUserRepository;
import com.ai.ml.weka.fraud.domain.exception.DuplicateUserException;
import com.ai.ml.weka.fraud.domain.exception.RoleNotAllowedException;
import com.ai.ml.weka.fraud.domain.model.user.ApiUser;
import com.ai.ml.weka.fraud.domain.model.user.NewUser;
import com.ai.ml.weka.fraud.domain.model.user.RegisteredUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.UUID;

@Service
public class UserRegistrationService implements IUserRegistration {
    private static final Logger LOGGER = LoggerFactory.getLogger(UserRegistrationService.class);

    private final IUserRepository userRepository;
    private final IPasswordHasher passwordHasher;
    private final IPiiHasher piiHasher;
    private final Clock clock;

    public UserRegistrationService(IUserRepository userRepository,
                                   IPasswordHasher passwordHasher,
                                   IPiiHasher piiHasher,
                                   Clock clock) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.piiHasher = piiHasher;
        this.clock = clock;
    }

    @Override
    public RegisteredUser register(UUID requesterId, NewUser newUser) {
        ApiUser requester = this.userRepository.findById(requesterId)
            .filter(user -> user.canCreate(newUser.role()))
            .orElseThrow(RoleNotAllowedException::new);

        String emailHash = this.piiHasher.hash(newUser.email());
        String cpfHash = this.piiHasher.hash(newUser.cpf());
        this.userRepository.findByEmailHash(emailHash)
            .or(() -> this.userRepository.findByCpfHash(cpfHash))
            .ifPresent(existing -> {
                throw new DuplicateUserException();
            });

        ApiUser user = this.userRepository.save(new ApiUser(
            UUID.randomUUID(),
            newUser.name(),
            emailHash,
            cpfHash,
            this.passwordHasher.hash(newUser.password().value()),
            newUser.role(),
            true,
            requester.id(),
            this.clock.instant()));

        LOGGER.info("User {} registered with role {} by {}", user.id(), user.role(), requester.id());
        return RegisteredUser.from(user);
    }
}
