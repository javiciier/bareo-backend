/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.backend.infrastructure.usecase.authentication;

import static com.corusoft.bareo.backend.infrastructure.config.security.TokenClaim.ROLE_CLAIM;

import com.corusoft.bareo.backend.application.service.authentication.AuthenticationService;
import com.corusoft.bareo.backend.application.service.thirdparty.FirebaseService;
import com.corusoft.bareo.backend.application.service.user.UserService;
import com.corusoft.bareo.backend.application.usecase.authentication.GoogleLoginUseCase;
import com.corusoft.bareo.backend.application.usecase.authentication.command.GoogleLoginUseCaseCommand;
import com.corusoft.bareo.backend.application.usecase.authentication.result.GoogleLoginUseCaseResult;
import com.corusoft.bareo.backend.domain.entity.user.User;
import com.corusoft.bareo.backend.domain.entity.user.vo.UserId;
import com.corusoft.bareo.backend.domain.exception.auth.ExpiredTokenException;
import com.corusoft.bareo.backend.domain.exception.auth.InvalidTokenException;
import com.corusoft.bareo.backend.domain.shared.enums.UserRole;
import com.google.firebase.auth.FirebaseAuthException;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class GoogleLoginUseCaseImpl implements GoogleLoginUseCase {

    public static final Map<String, Object> DEFAULT_NEW_USER_CLAIMS = Map.of(ROLE_CLAIM.getClaimName(), UserRole.getDefault().name());

    private final AuthenticationService authenticationService;
    private final UserService userService;
    private final FirebaseService firebaseService;

    public GoogleLoginUseCaseImpl(
        AuthenticationService authenticationService,
        UserService userService,
        FirebaseService firebaseService
    ) {
        this.authenticationService = authenticationService;
        this.userService = userService;
        this.firebaseService = firebaseService;
    }

    @Override
    public GoogleLoginUseCaseResult execute(GoogleLoginUseCaseCommand command) throws FirebaseAuthException {
        logger.trace("Executing {}", getClass().getSimpleName());

        User authenticatedUser = authenticateToken(command);
        UserId userId = authenticatedUser.getId();
        try {
            assignClaims(userId, DEFAULT_NEW_USER_CLAIMS);
            authenticatedUser = persistUser(authenticatedUser);
        } catch (Exception e) {
            userService.deleteUser(userId);
            firebaseService.removeUser(userId);
            throw e;
        }

        GoogleLoginUseCaseResult result = new GoogleLoginUseCaseResult(authenticatedUser);
        logger.trace("Executed {}", getClass().getSimpleName());

        return result;
    }

    private User authenticateToken(GoogleLoginUseCaseCommand command)
            throws IllegalArgumentException, ExpiredTokenException, InvalidTokenException, FirebaseAuthException {
        try {
            return authenticationService.authenticateUserWithToken(command.token());
        } catch (IllegalArgumentException | ExpiredTokenException | InvalidTokenException | FirebaseAuthException e) {
            logger.error("Cannot authenticate user with token", e);
            throw e;
        }
    }

    private void assignClaims(UserId userId, Map<String, Object> defaultClaims) {
        Map<String, Object> currentClaims = firebaseService.getClaimsForUser(userId);
        if (!currentClaims.containsValue(defaultClaims)) {
            firebaseService.assignClaimsToUser(userId, defaultClaims);
        }
    }

    private User persistUser(User authenticatedUser) {
        // If already exists, return it
        if (userService.existsById(authenticatedUser.getId())) {
            return userService.findById(authenticatedUser.getId());
        }

        return userService.saveUser(authenticatedUser);
    }
}
