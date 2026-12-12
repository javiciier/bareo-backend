/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.bareobackend.testing.integration.presentation.authentication;

import java.util.Locale;

import com.corusoft.bareo.bareobackend.application.service.authentication.AuthenticationService;
import com.corusoft.bareo.bareobackend.domain.entity.user.User;
import com.corusoft.bareo.bareobackend.domain.exception.auth.InvalidTokenException;
import com.corusoft.bareo.bareobackend.presentation.MessageTranslator;
import com.corusoft.bareo.bareobackend.testing.config.annotation.integration.E2EIntegrationTest;
import com.corusoft.bareo.bareobackend.testing.dataset.generator.TestUserDatasetGenerator;
import com.corusoft.bareo.bareobackend.testing.utils.client.TestRestClient;
import com.corusoft.bareo.bareobackend.testing.utils.client.TestRestClientBuilder;
import com.corusoft.bareo.bareobackend.testing.utils.client.TestRestClientResponseUtils;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;

@E2EIntegrationTest
public class GoogleLogoutAuthenticationControllerIntegrationTest {
    private static final String ENDPOINT = "/v1/auth/google/logout";
    private final User testUser = TestUserDatasetGenerator.getTestUser();

    @Autowired
    private TestRestClientBuilder testRestClientBuilder;

    @Autowired
    private MessageTranslator messageTranslator;

    @MockitoBean
    private AuthenticationService authServiceMock;

    @ParameterizedTest
    @MethodSource("com.corusoft.bareo.bareobackend.testing.config.ControllerTestConfiguration#supportedLocales")
    void when_googleLogout_then_ok(Locale locale) {
        // Arrange
        doNothing().when(authServiceMock).revokeAuthentication(testUser.getId());

        // Act
        TestRestClient testClient = testRestClientBuilder
                .withUserIdAttribute(testUser.getId())
                .withLocale(locale)
                .build();
        ResponseSpec controllerResponse = testClient.post(ENDPOINT);

        // Assert
        TestRestClientResponseUtils.assertResponseIsOk(controllerResponse);
    }

    @ParameterizedTest
    @MethodSource("com.corusoft.bareo.bareobackend.testing.config.ControllerTestConfiguration#supportedLocales")
    void when_googleLogout_invalidToken_then_BadRequest(Locale locale) {
        // Arrange
        InvalidTokenException expectedException = new InvalidTokenException();
        doThrow(expectedException).when(authServiceMock).revokeAuthentication(testUser.getId());

        // Act
        TestRestClient testClient = testRestClientBuilder
                .withUserIdAttribute(testUser.getId())
                .withLocale(locale)
                .build();
        ResponseSpec controllerResponse = testClient.post(ENDPOINT);

        // Assert
        String expectedErrorMessage = messageTranslator.generateMessage(expectedException, locale);
        TestRestClientResponseUtils.assertResponseIsUnauthorized(
                controllerResponse, expectedException, expectedErrorMessage);
    }
}
