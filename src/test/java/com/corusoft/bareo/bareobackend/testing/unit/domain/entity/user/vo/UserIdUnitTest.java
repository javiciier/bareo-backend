/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.bareobackend.testing.unit.domain.entity.user.vo;

import com.corusoft.bareo.bareobackend.domain.entity.user.vo.UserId;
import com.corusoft.bareo.bareobackend.testing.config.annotation.unit.DomainUnitTest;

import org.junit.jupiter.api.Test;

import static com.corusoft.bareo.bareobackend.testing.dataset.generator.TestUserDatasetGenerator.RAW_DEFAULT_USER_ID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DomainUnitTest
public class UserIdUnitTest {

    @Test
    void when_isNull_then_fail() {
        NullPointerException exception = assertThrows(NullPointerException.class, () -> new UserId(null));
        assertEquals("User ID cannot be null", exception.getMessage(), "User ID cannot be null");
    }

    @Test
    void when_isEmpty_then_fail() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> new UserId(""));
        assertEquals("User ID cannot be blank", exception.getMessage(), "User ID cannot be blank");
    }

    @Test
    void when_isBlankString_then_fail() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> new UserId("  "));
        assertEquals("User ID cannot be blank", exception.getMessage(), "User ID cannot be blank");
    }

    @Test
    void when_toString_then_ok() {
        assertEquals(RAW_DEFAULT_USER_ID, new UserId(RAW_DEFAULT_USER_ID).toString(), "User ID should be equal");
    }

    @Test
    void when_equals_then_ok() {
        assertEquals(new UserId(RAW_DEFAULT_USER_ID), new UserId(RAW_DEFAULT_USER_ID), "User IDs should be equal");
    }

    @Test
    void when_notEquals_then_fail() {
        assertNotEquals(new UserId("0000"), new UserId("1111"), "User IDs should not be equal");
    }
}
