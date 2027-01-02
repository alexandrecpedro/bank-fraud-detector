package com.ai.ml.weka.fraud.support;

import com.ai.ml.weka.fraud.application.port.in.IAuthentication;
import com.ai.ml.weka.fraud.application.port.in.IInitialAdminRegistration;
import com.ai.ml.weka.fraud.application.port.in.IUserRegistration;
import com.ai.ml.weka.fraud.application.port.out.IUserRepository;
import com.ai.ml.weka.fraud.domain.model.user.*;
import org.springframework.boot.test.context.TestComponent;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

/** Registers one user per role and logs each one in only once, to stay within the login limits. */
@TestComponent
public class TestUsers {
    private static final String BEARER_PREFIX = "Bearer ";

    private static final Map<ERole, String> USERNAMES = Map.of(
        ERole.ADMIN, "e2e-admin",
        ERole.CLIENT, "e2e-client");

    private final IInitialAdminRegistration initialAdminRegistration;
    private final IUserRegistration userRegistration;
    private final IAuthentication authentication;
    private final IUserRepository userRepository;

    // Generated on each run, so no password is written in the code
    private final Map<ERole, String> passwords = Map.of(
        ERole.ADMIN, UUID.randomUUID().toString(),
        ERole.CLIENT, UUID.randomUUID().toString());

    private final Map<ERole, String> authorizations = new EnumMap<>(ERole.class);

    public TestUsers(
        IInitialAdminRegistration initialAdminRegistration,
        IUserRegistration userRegistration,
        IAuthentication authentication,
        IUserRepository userRepository
    ) {
        this.initialAdminRegistration = initialAdminRegistration;
        this.userRegistration = userRegistration;
        this.authentication = authentication;
        this.userRepository = userRepository;
    }

    /** Value of the {@code Authorization} header of a user with the role. */
    public synchronized String authorization(ERole role) {
        registerUsers();
        return authorizations.computeIfAbsent(role, this::logIn);
    }

    /** Body of a login request of a user with the role. */
    public synchronized Map<String, String> loginBody(ERole role) {
        registerUsers();
        return Map.of("username", USERNAMES.get(role), "password", passwords.get(role));
    }

    private String logIn(ERole role) {
        Credentials credentials = new Credentials(USERNAMES.get(role), passwords.get(role));
        return BEARER_PREFIX + this.authentication.login(credentials).accessToken();
    }

    private void registerUsers() {
        if (this.userRepository.findByUsername(USERNAMES.get(ERole.CLIENT)).isPresent()) {
            return;
        }
        this.initialAdminRegistration.registerInitialAdmin(newUser(ERole.ADMIN));
        UUID adminId = this.userRepository.findByUsername(USERNAMES.get(ERole.ADMIN)).orElseThrow().id();
        this.userRegistration.register(adminId, newUser(ERole.CLIENT));
    }

    private NewUser newUser(ERole role) {
        String username = USERNAMES.get(role);
        return new NewUser(
            new PersonName("End to End User"),
            new Username(username),
            new Email(username + "@example.com"),
            null,
            new Password(passwords.get(role)),
            role
        );
    }
}
