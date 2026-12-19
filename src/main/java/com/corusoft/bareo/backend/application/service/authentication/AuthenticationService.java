/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.backend.application.service.authentication;

import com.corusoft.bareo.backend.domain.entity.user.User;
import com.corusoft.bareo.backend.domain.entity.user.vo.UserId;
import com.corusoft.bareo.backend.domain.exception.auth.ExpiredTokenException;
import com.corusoft.bareo.backend.domain.exception.auth.InvalidTokenException;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;

public interface AuthenticationService {

  User authenticateUserWithToken(String token) throws IllegalArgumentException, ExpiredTokenException, InvalidTokenException, FirebaseAuthException;

  FirebaseToken verifyToken(String token) throws IllegalArgumentException, ExpiredTokenException, InvalidTokenException, FirebaseAuthException;

  void revokeAuthentication(UserId userId) throws InvalidTokenException;
}
