/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.bareobackend.testing.integration.presentation.authentication;

import com.corusoft.bareo.bareobackend.domain.entity.user.User;
import com.corusoft.bareo.bareobackend.domain.exception.auth.ExpiredTokenException;
import com.corusoft.bareo.bareobackend.domain.exception.auth.InvalidTokenException;
import com.corusoft.bareo.bareobackend.domain.exception.user.UserNotFoundException;
import com.corusoft.bareo.bareobackend.infrastructure.thirdparty.firebase.FirebaseService;
import com.corusoft.bareo.bareobackend.presentation.MessageTranslator;
import com.corusoft.bareo.bareobackend.presentation.api.ApiResponse;
import com.corusoft.bareo.bareobackend.presentation.api.error.ApiErrorResponseBody;
import com.corusoft.bareo.bareobackend.presentation.dto.auth.request.GoogleLoginRequest;
import com.corusoft.bareo.bareobackend.presentation.dto.auth.response.AuthenticatedUserResponse;
import com.corusoft.bareo.bareobackend.presentation.dto.user.response.UserSummaryResponse;
import com.corusoft.bareo.bareobackend.testing.config.annotation.integration.E2EIntegrationTest;
import com.corusoft.bareo.bareobackend.testing.dataset.TestUserDataset;
import com.corusoft.bareo.bareobackend.testing.mocking.firebase.FirebaseAuthMock;
import com.corusoft.bareo.bareobackend.testing.utils.client.ApiResponseTestUtils;
import com.corusoft.bareo.bareobackend.testing.utils.client.TestRestClient;
import com.corusoft.bareo.bareobackend.testing.utils.client.TestRestClientBuilder;

import com.google.firebase.auth.FirebaseToken;
import com.google.firebase.auth.UserRecord;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import static com.corusoft.bareo.bareobackend.testing.dataset.TestUserDataset.RAW_JWT_TOKEN;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

@E2EIntegrationTest
public class GoogleLoginAuthenticationControllerIntegrationTest {
    private static final String ENDPOINT = "/v1/auth/google";
    private final User testUser = TestUserDataset.getTestUser();

    @Autowired
    private TestRestClientBuilder testRestClientBuilder;

    @Autowired
    private MessageTranslator messageTranslator;

    @MockitoBean
    private FirebaseService firebaseService;

    @Test
    void when_googleLogin_then_created() {
        // Arrange
        FirebaseToken firebaseToken = FirebaseAuthMock.mockFirebaseToken(testUser);
        UserRecord userRecord = FirebaseAuthMock.mockUserRecord(testUser);
        when(firebaseService.verifyToken(RAW_JWT_TOKEN)).thenReturn(firebaseToken);
        when(firebaseService.getUser(testUser.getId())).thenReturn(userRecord);

        // Act
        TestRestClient testClient = testRestClientBuilder.build();
        GoogleLoginRequest requestBody = new GoogleLoginRequest(RAW_JWT_TOKEN);
        ResponseSpec controllerResponse = testClient.post(ENDPOINT, requestBody);
        ApiResponse<AuthenticatedUserResponse> apiResponse = controllerResponse
                .expectStatus()
                .isCreated()
                .expectHeader()
                .location("http://localhost/api/v1/users/" + testUser.getId().value())
                .expectBody(new ParameterizedTypeReference<ApiResponse<AuthenticatedUserResponse>>() {})
                .returnResult()
                .getResponseBody();

        // Assert
        AuthenticatedUserResponse authenticatedUser = ApiResponseTestUtils.checkResponseHasData(apiResponse);
        UserSummaryResponse userSummary = authenticatedUser.userSummary();
        assertAll(
                () -> assertNotNull(authenticatedUser.token()),
                () -> assertEquals(authenticatedUser.token(), RAW_JWT_TOKEN),
                () -> assertNotNull(authenticatedUser.userSummary()),
                () -> assertEquals(userSummary.id(), testUser.getId().value()),
                () -> assertEquals(userSummary.avatarUrl(), testUser.getAvatar().toString()),
                () -> assertNull(userSummary.city()),
                () -> assertNull(userSummary.username()));
    }

    @Test
    void when_googleLogin_expiredToken_then_unauthorized() {
        // Arrange
        ExpiredTokenException expectedException = new ExpiredTokenException();
        when(firebaseService.verifyToken(RAW_JWT_TOKEN)).thenThrow(expectedException);

        // Act
        TestRestClient testClient = testRestClientBuilder.build();
        GoogleLoginRequest requestBody = new GoogleLoginRequest(RAW_JWT_TOKEN);
        ResponseSpec controllerResponse = testClient.post(ENDPOINT, requestBody);
        ApiResponse<ApiErrorResponseBody> apiResponse = controllerResponse
                .expectStatus()
                .isUnauthorized()
                .expectBody(new ParameterizedTypeReference<ApiResponse<ApiErrorResponseBody>>() {})
                .returnResult()
                .getResponseBody();
        String errorMessage = messageTranslator.generateMessage(expectedException);
        // Assert

        ApiErrorResponseBody errorResponse = ApiResponseTestUtils.checkResponseHasError(apiResponse);
        assertAll(
                () -> assertNotNull(errorResponse),
                () -> assertEquals(HttpStatus.UNAUTHORIZED.value(), errorResponse.statusCode()),
                () -> assertEquals(HttpStatus.UNAUTHORIZED.name(), errorResponse.status()),
                () -> assertEquals(errorMessage, errorResponse.message()),
                () -> assertEquals(expectedException.getClass().getName(), errorResponse.exception()));
    }

    @Test
    void when_googleLogin_invalidToken_then_unauthorized() {
        // Arrange
        InvalidTokenException expectedException = new InvalidTokenException();
        when(firebaseService.verifyToken(RAW_JWT_TOKEN)).thenThrow(expectedException);

        // Act
        TestRestClient testClient = testRestClientBuilder.build();
        GoogleLoginRequest requestBody = new GoogleLoginRequest(RAW_JWT_TOKEN);
        ResponseSpec controllerResponse = testClient.post(ENDPOINT, requestBody);
        ApiResponse<ApiErrorResponseBody> apiResponse = controllerResponse
                .expectStatus()
                .isUnauthorized()
                .expectBody(new ParameterizedTypeReference<ApiResponse<ApiErrorResponseBody>>() {})
                .returnResult()
                .getResponseBody();
        String errorMessage = messageTranslator.generateMessage(expectedException);
        // Assert

        ApiErrorResponseBody errorResponse = ApiResponseTestUtils.checkResponseHasError(apiResponse);
        assertAll(
                () -> assertNotNull(errorResponse),
                () -> assertEquals(HttpStatus.UNAUTHORIZED.value(), errorResponse.statusCode()),
                () -> assertEquals(HttpStatus.UNAUTHORIZED.name(), errorResponse.status()),
                () -> assertEquals(errorMessage, errorResponse.message()),
                () -> assertEquals(expectedException.getClass().getName(), errorResponse.exception()));
    }

    @Test
    void when_googleLogin_nonExistentUser_then_notFound() {
        // Arrange
        UserNotFoundException expectedException = new UserNotFoundException(testUser.getId());
        FirebaseToken firebaseToken = FirebaseAuthMock.mockFirebaseToken(testUser);
        when(firebaseService.verifyToken(RAW_JWT_TOKEN)).thenReturn(firebaseToken);
        when(firebaseService.getUser(testUser.getId())).thenThrow(expectedException);

        // Act
        TestRestClient testClient = testRestClientBuilder.build();
        GoogleLoginRequest requestBody = new GoogleLoginRequest(RAW_JWT_TOKEN);
        ResponseSpec controllerResponse = testClient.post(ENDPOINT, requestBody);
        ApiResponse<ApiErrorResponseBody> apiResponse = controllerResponse
                .expectStatus()
                .isNotFound()
                .expectBody(new ParameterizedTypeReference<ApiResponse<ApiErrorResponseBody>>() {})
                .returnResult()
                .getResponseBody();
        String errorMessage = messageTranslator.generateMessage(expectedException);
        // Assert

        ApiErrorResponseBody errorResponse = ApiResponseTestUtils.checkResponseHasError(apiResponse);
        assertAll(
                () -> assertNotNull(errorResponse),
                () -> assertEquals(HttpStatus.NOT_FOUND.value(), errorResponse.statusCode()),
                () -> assertEquals(HttpStatus.NOT_FOUND.name(), errorResponse.status()),
                () -> assertEquals(errorMessage, errorResponse.message()),
                () -> assertEquals(expectedException.getClass().getName(), errorResponse.exception()));
    }
}
