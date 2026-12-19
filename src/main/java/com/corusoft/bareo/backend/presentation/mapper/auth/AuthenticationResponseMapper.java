/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.backend.presentation.mapper.auth;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import com.corusoft.bareo.backend.domain.entity.user.User;
import com.corusoft.bareo.backend.presentation.dto.auth.response.AuthenticatedUserResponse;
import com.corusoft.bareo.backend.presentation.dto.user.response.UserSummaryResponse;
import com.corusoft.bareo.backend.presentation.mapper.user.UserResponseMapper;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class AuthenticationResponseMapper {

    public static AuthenticatedUserResponse toAuthenticatedUserResponse(String token, User user) {
        UserSummaryResponse userSummary = UserResponseMapper.toUserSummaryResponse(user);

        return new AuthenticatedUserResponse(token, userSummary);
    }
}
