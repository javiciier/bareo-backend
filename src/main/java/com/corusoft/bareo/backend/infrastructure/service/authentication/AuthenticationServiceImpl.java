/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.backend.infrastructure.service.authentication;

import com.corusoft.bareo.backend.application.service.authentication.AuthenticationService;
import com.corusoft.bareo.backend.application.service.thirdparty.FirebaseService;
import com.corusoft.bareo.backend.infrastructure.thirdparty.firebase.FirebaseServiceImpl;
import lombok.extern.slf4j.Slf4j;

import com.corusoft.bareo.backend.domain.entity.user.User;
import com.corusoft.bareo.backend.domain.entity.user.vo.UserId;
import com.corusoft.bareo.backend.domain.exception.auth.ExpiredTokenException;
import com.corusoft.bareo.backend.domain.exception.auth.InvalidTokenException;
import com.corusoft.bareo.backend.infrastructure.thirdparty.firebase.adapter.FirebaseAdapter;

import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import com.google.firebase.auth.UserRecord;

import org.springframework.stereotype.Service;

@Slf4j
@Service
public class AuthenticationServiceImpl implements AuthenticationService {

    private final FirebaseService firebaseService;

    public AuthenticationServiceImpl(FirebaseService firebaseService) {
        this.firebaseService = firebaseService;
    }

    @Override
    public User authenticateUserWithToken(String token)
            throws IllegalArgumentException, ExpiredTokenException, InvalidTokenException, FirebaseAuthException {
        UserId userId;

        // Validate token
        try {
            FirebaseToken firebaseToken = verifyToken(token);
            userId = new UserId(firebaseToken.getUid());
        } catch (IllegalArgumentException | ExpiredTokenException | InvalidTokenException | FirebaseAuthException e) {
            logger.error("Could not authenticate user using token", e);
            throw e;
        }

        UserRecord userRecord = firebaseService.getUser(userId);
        return FirebaseAdapter.toDomainUser(userRecord);
    }

    @Override
    public FirebaseToken verifyToken(String token)
            throws IllegalArgumentException, ExpiredTokenException, InvalidTokenException, FirebaseAuthException {
        return firebaseService.verifyToken(token);
    }

    @Override
    public void revokeAuthentication(UserId userId) throws InvalidTokenException {
        firebaseService.revokeToken(userId);
    }
}
