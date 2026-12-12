/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.bareobackend.testing.integration.filters;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;

import com.corusoft.bareo.bareobackend.application.service.authentication.AuthenticationService;
import com.corusoft.bareo.bareobackend.application.usecase.authentication.GoogleLoginUseCase;
import com.corusoft.bareo.bareobackend.application.usecase.authentication.result.GoogleLoginUseCaseResult;
import com.corusoft.bareo.bareobackend.domain.entity.user.User;
import com.corusoft.bareo.bareobackend.domain.entity.user.vo.UserId;
import com.corusoft.bareo.bareobackend.infrastructure.config.security.filters.FirebaseTokenAuthenticationRequestFilter;
import com.corusoft.bareo.bareobackend.infrastructure.thirdparty.firebase.FirebaseService;
import com.corusoft.bareo.bareobackend.infrastructure.thirdparty.firebase.security.FirebaseAuthenticatedUserDetails;
import com.corusoft.bareo.bareobackend.presentation.api.ApiResponse;
import com.corusoft.bareo.bareobackend.presentation.dto.auth.request.GoogleLoginRequest;
import com.corusoft.bareo.bareobackend.presentation.dto.auth.response.AuthenticatedUserResponse;
import com.corusoft.bareo.bareobackend.testing.config.annotation.integration.E2EIntegrationTest;
import com.corusoft.bareo.bareobackend.testing.dataset.generator.TestUserDatasetGenerator;
import com.corusoft.bareo.bareobackend.testing.dataset.mocking.firebase.FirebaseAuthMock;
import com.corusoft.bareo.bareobackend.testing.utils.client.TestRestClient;
import com.corusoft.bareo.bareobackend.testing.utils.client.TestRestClientBuilder;
import com.corusoft.bareo.bareobackend.testing.utils.client.TestRestClientResponseUtils;

import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import static com.corusoft.bareo.bareobackend.application.usecase.authentication.GoogleLoginUseCase.DEFAULT_NEW_USER_CLAIMS;
import static com.corusoft.bareo.bareobackend.infrastructure.config.security.SecurityConstants.PREFIX_BEARER_TOKEN;
import static com.corusoft.bareo.bareobackend.testing.dataset.generator.TestUserDatasetGenerator.RAW_JWT_TOKEN;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@E2EIntegrationTest
@Import({FirebaseTokenAuthenticationRequestFilter.class})
public class FirebaseTokenAuthenticationRequestFilterIntegrationTest {
    private static final String ENDPOINT = "/v1/auth/google";
    private final User testUser = TestUserDatasetGenerator.getTestUser();

    @Autowired
    private TestRestClientBuilder testRestClientBuilder;

    @MockitoBean
    private AuthenticationService authenticationService;

    @MockitoBean
    private FirebaseService firebaseService;

    @MockitoBean
    private GoogleLoginUseCase googleLoginUseCase;

    @ParameterizedTest
    @MethodSource("com.corusoft.bareo.bareobackend.testing.config.ControllerTestConfiguration#supportedLocales")
    void when_doFilter_then_filterIsApplied(Locale locale) throws FirebaseAuthException {
        // Arrange
        when(firebaseService.getClaimsForUser(any(UserId.class))).thenReturn(DEFAULT_NEW_USER_CLAIMS);
        FirebaseToken firebaseToken = FirebaseAuthMock.mockFirebaseToken(testUser);
        when(authenticationService.verifyToken(RAW_JWT_TOKEN)).thenReturn(firebaseToken);
        when(googleLoginUseCase.execute(any())).thenReturn(new GoogleLoginUseCaseResult(testUser));

        // Act
        TestRestClient testClient = testRestClientBuilder
                .withSpringSecurity()
                .withLocale(locale)
                .withHeader(HttpHeaders.AUTHORIZATION, PREFIX_BEARER_TOKEN + RAW_JWT_TOKEN)
                .build();
        GoogleLoginRequest requestBody = new GoogleLoginRequest(RAW_JWT_TOKEN);
        ResponseSpec controllerResponse = testClient.post(ENDPOINT, requestBody);

        // Assert
        String expectedLocationHeader =
                "http://localhost/api/v1/users/" + testUser.getId().value();
        TestRestClientResponseUtils.assertResponseIsCreated(
                controllerResponse,
                new ParameterizedTypeReference<ApiResponse<AuthenticatedUserResponse>>() {},
                expectedLocationHeader);
    }

    @ParameterizedTest
    @MethodSource("com.corusoft.bareo.bareobackend.testing.config.ControllerTestConfiguration#supportedLocales")
    void when_doFilter_then_securityContext_containsUserDetails(Locale locale) throws FirebaseAuthException {
        AtomicReference<Authentication> capturedAuthentication = new AtomicReference<>();

        // Arrange
        when(firebaseService.getClaimsForUser(any(UserId.class))).thenReturn(DEFAULT_NEW_USER_CLAIMS);
        FirebaseToken firebaseToken = FirebaseAuthMock.mockFirebaseToken(testUser);
        when(authenticationService.verifyToken(RAW_JWT_TOKEN)).thenReturn(firebaseToken);
        when(googleLoginUseCase.execute(any())).thenAnswer(_ -> {
            // Capture data from security context
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            capturedAuthentication.set(authentication);
            return new GoogleLoginUseCaseResult(testUser);
        });

        // Act
        TestRestClient testClient = testRestClientBuilder
                .withSpringSecurity()
                .withLocale(locale)
                .withHeader(HttpHeaders.AUTHORIZATION, PREFIX_BEARER_TOKEN + RAW_JWT_TOKEN)
                .build();
        GoogleLoginRequest requestBody = new GoogleLoginRequest(RAW_JWT_TOKEN);
        testClient.post(ENDPOINT, requestBody);

        // Assert
        Authentication authentication = capturedAuthentication.get();
        assertAll(
                "Check authentication is persisted in SecurityContextHolder",
                () -> assertNotNull(authentication, "Authentication should not be null"),
                () -> assertNotNull(
                        authentication.getPrincipal(), "Authentication Principal entity should not be null"),
                () -> assertInstanceOf(FirebaseAuthenticatedUserDetails.class, authentication.getPrincipal()));
        FirebaseAuthenticatedUserDetails userDetails = (FirebaseAuthenticatedUserDetails) authentication.getPrincipal();
        assertAll(
                "Check FirebaseAuthenticatedUserDetails properties stored in SecurityContextHolder",
                () -> assertEquals(testUser.getId().value(), userDetails.getUid()),
                () -> assertEquals(testUser.getEmail().value(), userDetails.getEmail()),
                () -> assertNull(userDetails.getPassword()),
                () -> assertTrue(userDetails.getAuthorities().isEmpty()));
    }
}
