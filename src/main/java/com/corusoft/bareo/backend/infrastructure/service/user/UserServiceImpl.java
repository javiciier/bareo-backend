/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.backend.infrastructure.service.user;

import com.corusoft.bareo.backend.application.service.user.UserService;
import lombok.extern.slf4j.Slf4j;

import com.corusoft.bareo.backend.domain.entity.user.User;
import com.corusoft.bareo.backend.domain.entity.user.vo.UserId;
import com.corusoft.bareo.backend.domain.exception.user.UserNotFoundException;
import com.corusoft.bareo.backend.domain.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;

    public UserServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true) @Override public User findById(UserId userId) throws UserNotFoundException {
        logger.trace("Finding user with id '{}'", userId.value());
        return userRepository.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
    }

    @Transactional(readOnly = true) @Override public boolean existsById(UserId userId) {
        try {
            findById(userId);
        } catch (UserNotFoundException e) {
            return false;
        }

        return true;
    }

    @Transactional() @Override public User saveUser(User user) {
        logger.trace("Saving user with id '{}'", user.getId());
        return userRepository.save(user);
    }

    @Transactional() @Override public void deleteUser(UserId userId) throws IllegalArgumentException {
        if (!existsById(userId)) {
            throw new UserNotFoundException(userId);
        }

        logger.trace("Deleting user with id '{}'", userId);
        userRepository.delete(userId);
    }
}
