/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.backend.application.service.thirdparty;

import com.corusoft.bareo.backend.domain.entity.user.vo.UserId;
import com.corusoft.bareo.backend.domain.exception.auth.ExpiredTokenException;
import com.corusoft.bareo.backend.domain.exception.auth.InvalidTokenException;
import com.corusoft.bareo.backend.domain.exception.auth.TokenCustomizationException;
import com.corusoft.bareo.backend.domain.exception.user.UserNotFoundException;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import com.google.firebase.auth.UserRecord;
import java.util.Map;

public interface FirebaseService {

  UserRecord getUser(UserId userId) throws UserNotFoundException;

  FirebaseToken verifyToken(String token)
      throws IllegalArgumentException, ExpiredTokenException, InvalidTokenException, FirebaseAuthException;

  void revokeToken(UserId userId) throws InvalidTokenException;

  void removeUser(UserId userId) throws UserNotFoundException;

  Map<String, Object> getClaimsForUser(UserId userId) throws UserNotFoundException;

  void assignClaimsToUser(UserId userId, Map<String, Object> claims)
      throws UserNotFoundException, TokenCustomizationException;
}
