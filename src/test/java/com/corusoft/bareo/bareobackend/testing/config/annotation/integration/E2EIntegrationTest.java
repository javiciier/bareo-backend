/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.bareobackend.testing.config.annotation.integration;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import com.corusoft.bareo.bareobackend.presentation.MessageTranslator;
import com.corusoft.bareo.bareobackend.testing.config.ControllerTestConfiguration;
import com.corusoft.bareo.bareobackend.testing.config.TestContainersConfiguration;
import com.corusoft.bareo.bareobackend.testing.config.annotation.BaseTestConfig;
import com.corusoft.bareo.bareobackend.testing.dataset.mocking.firebase.EnableFirebaseMocking;

import org.junit.jupiter.api.Tag;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@BaseTestConfig
@Tag("e2e")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@Transactional
@EnableFirebaseMocking
@Import({TestContainersConfiguration.class, ControllerTestConfiguration.class, MessageTranslator.class})
public @interface E2EIntegrationTest {}
