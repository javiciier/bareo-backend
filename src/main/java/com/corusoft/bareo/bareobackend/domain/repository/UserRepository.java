/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.bareobackend.domain.repository;

import java.util.Optional;

import com.corusoft.bareo.bareobackend.domain.entity.user.User;
import com.corusoft.bareo.bareobackend.domain.entity.user.vo.UserId;

public interface UserRepository {

    User save(User user);

    Optional<User> findById(UserId id);

    void delete(UserId id) throws IllegalArgumentException;
}
