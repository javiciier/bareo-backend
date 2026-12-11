/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.bareobackend.presentation.mapper.user;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import com.corusoft.bareo.bareobackend.domain.entity.user.User;
import com.corusoft.bareo.bareobackend.domain.entity.user.vo.UserAvatarVO;
import com.corusoft.bareo.bareobackend.domain.entity.user.vo.UsernameVO;
import com.corusoft.bareo.bareobackend.presentation.dto.user.response.UserSummaryResponse;

import static com.corusoft.bareo.bareobackend.shared.utils.mapper.ResponseMapperUtils.nullable;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class UserResponseMapper {

    public static UserSummaryResponse toUserSummaryResponse(User entity) {
        return UserSummaryResponse.builder()
                .id(entity.getId().toString())
                .username(nullable(entity.getUsername(), UsernameVO::toString))
                .city(entity.getCity())
                .avatarUrl(nullable(entity.getAvatar(), UserAvatarVO::toString))
                .build();
    }
}
