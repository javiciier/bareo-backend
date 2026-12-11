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

import org.junit.jupiter.api.Test;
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

    @Test
    void when_googleLogout_then_ok() {
        // Arrange
        doNothing().when(authServiceMock).revokeAuthentication(testUser.getId());

        // Act
        TestRestClient testClient =
                testRestClientBuilder.withUserIdAttribute(testUser.getId()).build();
        ResponseSpec controllerResponse = testClient.post(ENDPOINT);

        // Assert
        TestRestClientResponseUtils.assertResponseIsOk(controllerResponse);
    }

    @Test
    void when_googleLogout_invalidToken_then_BadRequest() {
        // Arrange
        InvalidTokenException expectedException = new InvalidTokenException();
        doThrow(expectedException).when(authServiceMock).revokeAuthentication(testUser.getId());

        // Act
        TestRestClient testClient = testRestClientBuilder
                .withUserIdAttribute(testUser.getId())
                .withLocale(Locale.of("es", "ES"))
                .build();
        ResponseSpec controllerResponse = testClient.post(ENDPOINT);

        // Assert
        String expectedErrorMessage = messageTranslator.generateMessage(expectedException);
        TestRestClientResponseUtils.assertResponseIsUnauthorized(
                controllerResponse, expectedException, expectedErrorMessage);
    }
}
