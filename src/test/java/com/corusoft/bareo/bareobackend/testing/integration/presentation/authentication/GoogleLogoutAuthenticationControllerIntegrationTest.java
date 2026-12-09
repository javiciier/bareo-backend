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
import com.corusoft.bareo.bareobackend.presentation.api.ApiResponse;
import com.corusoft.bareo.bareobackend.presentation.api.error.ApiErrorResponseBody;
import com.corusoft.bareo.bareobackend.testing.config.annotation.integration.E2EIntegrationTest;
import com.corusoft.bareo.bareobackend.testing.dataset.TestUserDataset;
import com.corusoft.bareo.bareobackend.testing.utils.client.ApiResponseTestUtils;
import com.corusoft.bareo.bareobackend.testing.utils.client.TestRestClient;
import com.corusoft.bareo.bareobackend.testing.utils.client.TestRestClientBuilder;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;

@E2EIntegrationTest
public class GoogleLogoutAuthenticationControllerIntegrationTest {
    private static final String ENDPOINT = "/v1/auth/google/logout";
    private final User testUser = TestUserDataset.getTestUser();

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
        ApiResponse<Void> apiResponse = controllerResponse
                .expectStatus()
                .isOk()
                .expectBody(new ParameterizedTypeReference<ApiResponse<Void>>() {})
                .returnResult()
                .getResponseBody();

        ApiResponseTestUtils.checkResponseIsEmpty(apiResponse);
    }

    @Test
    void when_googleLogout_invalidToken_then_fail() {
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
        ApiResponse<ApiErrorResponseBody> apiResponse = controllerResponse
                .expectStatus()
                .isUnauthorized()
                .expectBody(new ParameterizedTypeReference<ApiResponse<ApiErrorResponseBody>>() {})
                .returnResult()
                .getResponseBody();
        String errorMessage = messageTranslator.generateMessage(expectedException);

        ApiErrorResponseBody errorResponse = ApiResponseTestUtils.checkResponseHasError(apiResponse);
        assertAll(
                () -> assertNotNull(errorResponse),
                () -> assertEquals(HttpStatus.UNAUTHORIZED.value(), errorResponse.statusCode()),
                () -> assertEquals(HttpStatus.UNAUTHORIZED.name(), errorResponse.status()),
                () -> assertEquals(errorMessage, errorResponse.message()),
                () -> assertEquals(expectedException.getClass().getName(), errorResponse.exception()));
    }
}
