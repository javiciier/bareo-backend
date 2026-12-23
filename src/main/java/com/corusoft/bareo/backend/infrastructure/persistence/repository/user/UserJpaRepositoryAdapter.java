/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.backend.infrastructure.persistence.repository.user;

import com.corusoft.bareo.backend.infrastructure.persistence.AbstractJpaRepositoryAdapter;
import java.util.Optional;

import com.corusoft.bareo.backend.domain.entity.user.User;
import com.corusoft.bareo.backend.domain.entity.user.vo.UserId;
import com.corusoft.bareo.backend.domain.repository.UserRepository;
import com.corusoft.bareo.backend.infrastructure.persistence.entity.user.UserEntity;
import com.corusoft.bareo.backend.infrastructure.persistence.mapper.user.UserDatabaseEntityMapper;

import org.springframework.stereotype.Component;

@Component
public class UserJpaRepositoryAdapter extends AbstractJpaRepositoryAdapter<User, UserEntity, String, SpringDataUserRepository> implements UserRepository {

    public UserJpaRepositoryAdapter(SpringDataUserRepository jpaRepository, UserDatabaseEntityMapper mapper) {
        super(jpaRepository, mapper);
    }

    @Override
    public User save(User user) {
        return super.save(user);
    }

    @Override
    public Optional<User> findById(UserId id) {
        return super.findByPrimitiveId(id.value());
    }

    @Override
    public void delete(UserId id) throws IllegalArgumentException {
        super.delete(id.value());
    }
}
