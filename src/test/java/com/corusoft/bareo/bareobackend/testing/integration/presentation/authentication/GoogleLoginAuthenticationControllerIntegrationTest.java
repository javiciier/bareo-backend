/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.bareobackend.testing.integration.presentation.authentication;

import java.util.Locale;

import com.corusoft.bareo.bareobackend.domain.entity.user.User;
import com.corusoft.bareo.bareobackend.domain.exception.auth.ExpiredTokenException;
import com.corusoft.bareo.bareobackend.domain.exception.auth.InvalidTokenException;
import com.corusoft.bareo.bareobackend.domain.exception.user.UserNotFoundException;
import com.corusoft.bareo.bareobackend.infrastructure.thirdparty.firebase.FirebaseService;
import com.corusoft.bareo.bareobackend.presentation.MessageTranslator;
import com.corusoft.bareo.bareobackend.presentation.dto.auth.request.GoogleLoginRequest;
import com.corusoft.bareo.bareobackend.presentation.dto.auth.response.AuthenticatedUserResponse;
import com.corusoft.bareo.bareobackend.presentation.dto.user.response.UserSummaryResponse;
import com.corusoft.bareo.bareobackend.testing.config.annotation.integration.E2EIntegrationTest;
import com.corusoft.bareo.bareobackend.testing.dataset.generator.TestUserDatasetGenerator;
import com.corusoft.bareo.bareobackend.testing.dataset.mocking.firebase.FirebaseAuthMock;
import com.corusoft.bareo.bareobackend.testing.utils.client.TestRestClient;
import com.corusoft.bareo.bareobackend.testing.utils.client.TestRestClientBuilder;
import com.corusoft.bareo.bareobackend.testing.utils.client.TestRestClientResponseUtils;

import com.google.firebase.auth.AuthErrorCode;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import com.google.firebase.auth.UserRecord;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import static com.corusoft.bareo.bareobackend.testing.dataset.generator.TestUserDatasetGenerator.RAW_JWT_TOKEN;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

@E2EIntegrationTest
public class GoogleLoginAuthenticationControllerIntegrationTest {
    private static final String ENDPOINT = "/v1/auth/google";
    private final User testUser = TestUserDatasetGenerator.getTestUser();

    @Autowired
    private TestRestClientBuilder testRestClientBuilder;

    @Autowired
    private MessageTranslator messageTranslator;

    @MockitoBean
    private FirebaseService firebaseService;

    @ParameterizedTest
    @MethodSource("com.corusoft.bareo.bareobackend.testing.config.ControllerTestConfiguration#supportedLocales")
    void when_googleLogin_then_created(Locale locale) throws FirebaseAuthException {
        // Arrange
        FirebaseToken firebaseToken = FirebaseAuthMock.mockFirebaseToken(testUser);
        UserRecord userRecord = FirebaseAuthMock.mockUserRecord(testUser);
        when(firebaseService.verifyToken(RAW_JWT_TOKEN)).thenReturn(firebaseToken);
        when(firebaseService.getUser(testUser.getId())).thenReturn(userRecord);

        // Act
        TestRestClient testClient = testRestClientBuilder.withLocale(locale).build();
        GoogleLoginRequest requestBody = new GoogleLoginRequest(RAW_JWT_TOKEN);
        ResponseSpec controllerResponse = testClient.post(ENDPOINT, requestBody);

        // Assert
        String expectedLocationHeader =
                "http://localhost/api/v1/users/" + testUser.getId().value();
        AuthenticatedUserResponse authenticatedUser = TestRestClientResponseUtils.assertResponseIsCreated(
                controllerResponse, new ParameterizedTypeReference<>() {}, expectedLocationHeader);
        assertAll(
                "Check authenticated user response",
                () -> assertNotNull(authenticatedUser.token(), "Token should not be null"),
                () -> assertEquals(RAW_JWT_TOKEN, authenticatedUser.token(), "Token should be the same"));
        UserSummaryResponse userSummary = authenticatedUser.userSummary();
        assertAll(
                "Check authenticated user summary",
                () -> assertNotNull(authenticatedUser.userSummary(), "User summary should not be null"),
                () -> assertEquals(userSummary.id(), testUser.getId().value(), "User id should be the same"),
                () -> assertEquals(
                        userSummary.avatarUrl(), testUser.getAvatar().toString(), "Avatar url should be the same"),
                () -> assertNull(userSummary.city(), "City should be null"),
                () -> assertNull(userSummary.username(), "Username should be null"));
    }

    @ParameterizedTest
    @MethodSource("com.corusoft.bareo.bareobackend.testing.config.ControllerTestConfiguration#supportedLocales")
    void when_googleLogin_expiredToken_then_unauthorized(Locale locale) throws FirebaseAuthException {
        // Arrange
        ExpiredTokenException expectedException = new ExpiredTokenException();
        when(firebaseService.verifyToken(RAW_JWT_TOKEN)).thenThrow(expectedException);

        // Act
        TestRestClient testClient = testRestClientBuilder.withLocale(locale).build();
        GoogleLoginRequest requestBody = new GoogleLoginRequest(RAW_JWT_TOKEN);
        ResponseSpec controllerResponse = testClient.post(ENDPOINT, requestBody);

        // Assert
        String expectedErrorMessage = messageTranslator.generateMessage(expectedException, locale);
        TestRestClientResponseUtils.assertResponseIsUnauthorized(
                controllerResponse, expectedException, expectedErrorMessage);
    }

    @ParameterizedTest
    @MethodSource("com.corusoft.bareo.bareobackend.testing.config.ControllerTestConfiguration#supportedLocales")
    void when_googleLogin_invalidToken_then_unauthorized(Locale locale) throws FirebaseAuthException {
        // Arrange
        InvalidTokenException expectedException = new InvalidTokenException();
        when(firebaseService.verifyToken(RAW_JWT_TOKEN)).thenThrow(expectedException);

        // Act
        TestRestClient testClient = testRestClientBuilder.withLocale(locale).build();
        GoogleLoginRequest requestBody = new GoogleLoginRequest(RAW_JWT_TOKEN);
        ResponseSpec controllerResponse = testClient.post(ENDPOINT, requestBody);

        // Assert
        String expectedErrorMessage = messageTranslator.generateMessage(expectedException, locale);
        TestRestClientResponseUtils.assertResponseIsUnauthorized(
                controllerResponse, expectedException, expectedErrorMessage);
    }

    @ParameterizedTest
    @MethodSource("com.corusoft.bareo.bareobackend.testing.config.ControllerTestConfiguration#supportedLocales")
    void when_googleLogin_nonExistentUser_then_notFound(Locale locale) throws FirebaseAuthException {
        // Arrange
        UserNotFoundException expectedException = new UserNotFoundException(testUser.getId());
        FirebaseToken firebaseToken = FirebaseAuthMock.mockFirebaseToken(testUser);
        when(firebaseService.verifyToken(RAW_JWT_TOKEN)).thenReturn(firebaseToken);
        when(firebaseService.getUser(testUser.getId())).thenThrow(expectedException);

        // Act
        TestRestClient testClient = testRestClientBuilder.withLocale(locale).build();
        GoogleLoginRequest requestBody = new GoogleLoginRequest(RAW_JWT_TOKEN);
        ResponseSpec controllerResponse = testClient.post(ENDPOINT, requestBody);

        // Assert
        String expectedErrorMessage = messageTranslator.generateMessage(expectedException, locale);
        TestRestClientResponseUtils.assertResponseIsNotFound(
                controllerResponse, expectedException, expectedErrorMessage);
    }

    @ParameterizedTest
    @MethodSource("com.corusoft.bareo.bareobackend.testing.config.ControllerTestConfiguration#supportedLocales")
    void when_googleLogin_unexpectedFirebaseException_then_internalServerError(Locale locale)
            throws FirebaseAuthException {
        // Arrange
        FirebaseAuthException firebaseException =
                FirebaseAuthMock.mockFirebaseAuthException(AuthErrorCode.REVOKED_ID_TOKEN);
        doThrow(firebaseException).when(firebaseService).verifyToken(RAW_JWT_TOKEN);

        // Act
        TestRestClient testClient = testRestClientBuilder.withLocale(locale).build();
        GoogleLoginRequest requestBody = new GoogleLoginRequest(RAW_JWT_TOKEN);
        ResponseSpec controllerResponse = testClient.post(ENDPOINT, requestBody);

        // Assert
        String expectedErrorMessage = messageTranslator.generateMessage(firebaseException, locale);
        TestRestClientResponseUtils.assertResponseIsInternalServerError(
                controllerResponse, firebaseException, expectedErrorMessage);
    }
}
