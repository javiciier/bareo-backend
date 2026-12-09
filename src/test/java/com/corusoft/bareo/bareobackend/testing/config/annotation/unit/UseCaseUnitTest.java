/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.bareobackend.testing.config.annotation.unit;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import com.corusoft.bareo.bareobackend.testing.config.annotation.BaseTestConfig;

import org.junit.jupiter.api.Tag;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@BaseTestConfig
@Tag("usecase")
// @SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
// @Import({TestContainersConfiguration.class})
// @Transactional
public @interface UseCaseUnitTest {}
