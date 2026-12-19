/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.backend.application.service.user;

import com.corusoft.bareo.backend.domain.entity.user.User;
import com.corusoft.bareo.backend.domain.entity.user.vo.UserId;
import com.corusoft.bareo.backend.domain.exception.user.UserNotFoundException;
import org.springframework.transaction.annotation.Transactional;

public interface UserService {

    @Transactional(readOnly = true)
    User findById(UserId userId) throws UserNotFoundException;

    @Transactional(readOnly = true)
    boolean existsById(UserId userId);

    @Transactional()
    User saveUser(User user);

    @Transactional()
    void deleteUser(UserId userId) throws IllegalArgumentException;
}
