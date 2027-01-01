package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.in.IInitialAdminRegistration;
import com.ai.ml.weka.fraud.application.port.in.IUserRegistration;
import com.ai.ml.weka.fraud.application.port.out.IPasswordHasher;
import com.ai.ml.weka.fraud.application.port.out.IPiiHasher;
import com.ai.ml.weka.fraud.application.port.out.IUserRepository;
import com.ai.ml.weka.fraud.domain.exception.DuplicateUserException;
import com.ai.ml.weka.fraud.domain.exception.RoleNotAllowedException;
import com.ai.ml.weka.fraud.domain.model.user.ERole;
import com.ai.ml.weka.fraud.domain.model.user.User;
import com.ai.ml.weka.fraud.domain.model.user.NewUser;
import com.ai.ml.weka.fraud.domain.model.user.RegisteredUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;

@Service
public class UserRegistrationService implements IUserRegistration, IInitialAdminRegistration {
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
        User requester = this.userRepository.findById(requesterId)
            .filter(user -> user.canCreate(newUser.role()))
            .orElseThrow(RoleNotAllowedException::new);

        User user = create(newUser, requester.id());

        LOGGER.info("User {} registered with role {} by {}", user.id(), user.role(), requester.id());
        return RegisteredUser.from(user);
    }

    @Override
    public void registerInitialAdmin(NewUser newUser) {
        if (newUser.role() != ERole.ADMIN) {
            throw new RoleNotAllowedException();
        }
        if (this.userRepository.existsActiveByRole(ERole.ADMIN)) {
            return;
        }

        User admin = create(newUser, null);

        LOGGER.info("Initial administrator {} registered", admin.id());
    }

    private User create(NewUser newUser, UUID createdBy) {
        String username = newUser.username().value();
        String emailHash = Optional.ofNullable(newUser.email())
            .map(email -> this.piiHasher.hash(email))
            .orElse(null);
        String mobileHash = Optional.ofNullable(newUser.mobile())
            .map(mobile -> this.piiHasher.hash(mobile))
            .orElse(null);
        rejectDuplicate(username, emailHash, mobileHash);

        return this.userRepository.save(new User(
            UUID.randomUUID(),
            newUser.name().value(),
            username,
            emailHash,
            mobileHash,
            this.passwordHasher.hash(newUser.password().value()),
            newUser.role(),
            true,
            createdBy,
            this.clock.instant()));
    }

    private void rejectDuplicate(String username, String emailHash, String mobileHash) {
        this.userRepository.findByUsername(username)
            .or(() -> Optional.ofNullable(emailHash).flatMap(this.userRepository::findByEmailHash))
            .or(() -> Optional.ofNullable(mobileHash).flatMap(this.userRepository::findByMobileHash))
            .ifPresent(existing -> {
                throw new DuplicateUserException();
            });
    }
}
