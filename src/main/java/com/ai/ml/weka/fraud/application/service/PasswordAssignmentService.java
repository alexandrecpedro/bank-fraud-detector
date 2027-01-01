package com.ai.ml.weka.fraud.application.service;

import com.ai.ml.weka.fraud.application.port.in.IPasswordAssignment;
import com.ai.ml.weka.fraud.application.port.out.IUserRepository;
import com.ai.ml.weka.fraud.application.service.credential.IPasswordReplacer;
import com.ai.ml.weka.fraud.domain.exception.RoleNotAllowedException;
import com.ai.ml.weka.fraud.domain.model.user.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class PasswordAssignmentService implements IPasswordAssignment {
    private static final Logger LOGGER = LoggerFactory.getLogger(PasswordAssignmentService.class);

    private final IUserRepository userRepository;
    private final IPasswordReplacer passwordReplacer;

    public PasswordAssignmentService(IUserRepository userRepository, IPasswordReplacer passwordReplacer) {
        this.userRepository = userRepository;
        this.passwordReplacer = passwordReplacer;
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

        this.passwordReplacer.replace(target, newPassword);
        LOGGER.info("Administrator {} set the password of user {}", admin.id(), target.id());
    }
}
