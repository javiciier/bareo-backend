/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.backend.testing.integration.filters;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import com.corusoft.bareo.backend.application.service.authentication.AuthenticationService;
import com.corusoft.bareo.backend.application.usecase.authentication.GoogleLoginUseCase;
import com.corusoft.bareo.backend.application.usecase.authentication.result.GoogleLoginUseCaseResult;
import com.corusoft.bareo.backend.domain.entity.user.User;
import com.corusoft.bareo.backend.infrastructure.config.security.filters.FirebaseTokenAuthenticationRequestFilter;
import com.corusoft.bareo.backend.infrastructure.thirdparty.firebase.security.FirebaseAuthenticatedUserDetails;
import com.corusoft.bareo.backend.presentation.api.ApiResponse;
import com.corusoft.bareo.backend.presentation.dto.auth.request.GoogleLoginRequest;
import com.corusoft.bareo.backend.presentation.dto.auth.response.AuthenticatedUserResponse;
import com.corusoft.bareo.backend.testing.config.annotation.integration.E2EIntegrationTest;
import com.corusoft.bareo.backend.testing.dataset.generator.TestUserDatasetGenerator;
import com.corusoft.bareo.backend.testing.dataset.mocking.firebase.FirebaseAuthMock;
import com.corusoft.bareo.backend.testing.utils.client.TestRestClient;
import com.corusoft.bareo.backend.testing.utils.client.TestRestClientBuilder;
import com.corusoft.bareo.backend.testing.utils.client.TestRestClientResponseUtils;

import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import static com.corusoft.bareo.backend.infrastructure.config.security.SecurityConstants.PREFIX_BEARER_TOKEN;
import static com.corusoft.bareo.backend.infrastructure.config.security.TokenClaim.ROLE_CLAIM;
import static com.corusoft.bareo.backend.testing.dataset.generator.TestUserDatasetGenerator.RAW_JWT_TOKEN;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
    private GoogleLoginUseCase googleLoginUseCase;

    @ParameterizedTest
    @MethodSource("com.corusoft.bareo.backend.testing.config.ControllerTestConfiguration#supportedLocales")
    void when_doFilter_then_filterIsApplied(Locale locale) throws FirebaseAuthException {
        // Arrange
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
        String expectedLocationHeader = "http://localhost/api/v1/users/" + testUser.getId().value();
        TestRestClientResponseUtils.assertResponseIsCreated(
                controllerResponse,
                new ParameterizedTypeReference<ApiResponse<AuthenticatedUserResponse>>() {},
                expectedLocationHeader
        );
    }

    @ParameterizedTest
    @MethodSource("com.corusoft.bareo.backend.testing.config.ControllerTestConfiguration#supportedLocales")
    void when_doFilter_then_securityContext_containsUserDetails(Locale locale) throws FirebaseAuthException {
        AtomicReference<Authentication> capturedAuthentication = new AtomicReference<>();

        // Arrange
        Map<String, Object> customClaims = Map.of(ROLE_CLAIM.getClaimName(), "ROLE_USER");
        FirebaseToken firebaseToken = FirebaseAuthMock.mockFirebaseToken(testUser, customClaims);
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
                () -> assertNotNull(authentication.getPrincipal(), "Authentication Principal entity should not be null"),
                () -> assertInstanceOf(FirebaseAuthenticatedUserDetails.class, authentication.getPrincipal()));
        FirebaseAuthenticatedUserDetails userDetails = (FirebaseAuthenticatedUserDetails) authentication.getPrincipal();
        assertAll(
                "Check FirebaseAuthenticatedUserDetails properties stored in SecurityContextHolder",
                () -> assertEquals(testUser.getId().value(), userDetails.getUid()),
                () -> assertEquals(testUser.getEmail().value(), userDetails.getEmail()),
                () -> assertEquals(testUser.getEmail().value(), userDetails.getUsername()),
                () -> assertNull(userDetails.getPassword()),
                () -> assertFalse(userDetails.getAuthorities().isEmpty(), "Principal should contain granted authorities"),
                () -> assertEquals(1, userDetails.getAuthorities().size(), "Principal should contain at most 1 granted authority")

        );
    }

    @Test
    void when_doFilter_nullClaimsInToken_then_ok() throws FirebaseAuthException {
        AtomicReference<Authentication> capturedAuthentication = new AtomicReference<>();

        // Arrange
        Map<String, Object> customClaims = new HashMap<>();
        customClaims.put(ROLE_CLAIM.getClaimName(), null);
        FirebaseToken firebaseToken = FirebaseAuthMock.mockFirebaseToken(testUser, customClaims);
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
            .withHeader(HttpHeaders.AUTHORIZATION, PREFIX_BEARER_TOKEN + RAW_JWT_TOKEN)
            .build();
        GoogleLoginRequest requestBody = new GoogleLoginRequest(RAW_JWT_TOKEN);
        testClient.post(ENDPOINT, requestBody);

        // Assert
        Authentication authentication = capturedAuthentication.get();
        assertAll(
            "Check authentication is persisted in SecurityContextHolder",
            () -> assertNotNull(authentication, "Authentication should not be null"),
            () -> assertNotNull(authentication.getPrincipal(), "Authentication Principal entity should not be null"),
            () -> assertInstanceOf(FirebaseAuthenticatedUserDetails.class, authentication.getPrincipal()));
        FirebaseAuthenticatedUserDetails userDetails = (FirebaseAuthenticatedUserDetails) authentication.getPrincipal();
        assertAll(
            "Check FirebaseAuthenticatedUserDetails properties stored in SecurityContextHolder",
            () -> assertEquals(testUser.getId().value(), userDetails.getUid()),
            () -> assertEquals(testUser.getEmail().value(), userDetails.getEmail()),
            () -> assertEquals(testUser.getEmail().value(), userDetails.getUsername()),
            () -> assertNull(userDetails.getPassword()),
            () -> assertTrue(userDetails.getAuthorities().isEmpty(), "Principal should not contain any granted authorities")
        );
    }

    @Test
    void when_doFilter_nullFirebaseToken_then_Unauthorized() throws FirebaseAuthException {
        // Arrange
        BadCredentialsException expectedException = new BadCredentialsException("Non existent or malformed token in request");
        when(authenticationService.verifyToken(RAW_JWT_TOKEN)).thenReturn(null);

        // Act
        TestRestClient testClient = testRestClientBuilder
            .withSpringSecurity()
            .withHeader(HttpHeaders.AUTHORIZATION, PREFIX_BEARER_TOKEN + RAW_JWT_TOKEN)
            .build();
        GoogleLoginRequest requestBody = new GoogleLoginRequest(RAW_JWT_TOKEN);
        ResponseSpec controllerResponse = testClient.post(ENDPOINT, requestBody);

        // Assert
        TestRestClientResponseUtils.assertResponseIsUnauthorized(
            controllerResponse,
            expectedException
        );
    }

    @Test
    void when_doFilter_missingBearerToken_then_Unauthorized() throws FirebaseAuthException {
        // Arrange
        BadCredentialsException expectedException = new BadCredentialsException("Missing request 'Authorization' header");
        FirebaseToken firebaseToken = FirebaseAuthMock.mockFirebaseToken(testUser);
        when(authenticationService.verifyToken(RAW_JWT_TOKEN)).thenReturn(firebaseToken);

        // Act
        TestRestClient testClient = testRestClientBuilder
            .withSpringSecurity()
            .build();
        GoogleLoginRequest requestBody = new GoogleLoginRequest(RAW_JWT_TOKEN);
        ResponseSpec controllerResponse = testClient.post(ENDPOINT, requestBody);

        // Assert
        TestRestClientResponseUtils.assertResponseIsUnauthorized(controllerResponse, expectedException);
    }

    @Test
    void when_doFilter_emptyBearerToken_then_Unauthorized() throws FirebaseAuthException {
        // Arrange
        BadCredentialsException expectedException = new BadCredentialsException("Request header 'Authorization' is blank or empty");
        FirebaseToken firebaseToken = FirebaseAuthMock.mockFirebaseToken(testUser);
        when(authenticationService.verifyToken(RAW_JWT_TOKEN)).thenReturn(firebaseToken);

        // Act
        TestRestClient testClient = testRestClientBuilder
            .withSpringSecurity()
            .withHeader(HttpHeaders.AUTHORIZATION, "")
            .build();
        GoogleLoginRequest requestBody = new GoogleLoginRequest(RAW_JWT_TOKEN);
        ResponseSpec controllerResponse = testClient.post(ENDPOINT, requestBody);

        // Assert
        TestRestClientResponseUtils.assertResponseIsUnauthorized(controllerResponse, expectedException);
    }

    @Test
    void when_doFilter_blankBearerToken_then_Unauthorized() throws FirebaseAuthException {
        // Arrange
        BadCredentialsException expectedException = new BadCredentialsException("Request header 'Authorization' is blank or empty");
        FirebaseToken firebaseToken = FirebaseAuthMock.mockFirebaseToken(testUser);
        when(authenticationService.verifyToken(RAW_JWT_TOKEN)).thenReturn(firebaseToken);

        // Act
        TestRestClient testClient = testRestClientBuilder
            .withSpringSecurity()
            .withHeader(HttpHeaders.AUTHORIZATION, " ")
            .build();
        GoogleLoginRequest requestBody = new GoogleLoginRequest(RAW_JWT_TOKEN);
        ResponseSpec controllerResponse = testClient.post(ENDPOINT, requestBody);

        // Assert
        TestRestClientResponseUtils.assertResponseIsUnauthorized(controllerResponse, expectedException);
    }

    @Test
    void when_doFilter_tokenWithoutBearerPrefix_then_Unauthorized() throws FirebaseAuthException {
        // Arrange
        BadCredentialsException expectedException = new BadCredentialsException("Token must be prefixed with '%s'".formatted(PREFIX_BEARER_TOKEN));
        FirebaseToken firebaseToken = FirebaseAuthMock.mockFirebaseToken(testUser);
        when(authenticationService.verifyToken(RAW_JWT_TOKEN)).thenReturn(firebaseToken);

        // Act
        TestRestClient testClient = testRestClientBuilder
            .withSpringSecurity()
            .withHeader(HttpHeaders.AUTHORIZATION, RAW_JWT_TOKEN)
            .build();
        GoogleLoginRequest requestBody = new GoogleLoginRequest(RAW_JWT_TOKEN);
        ResponseSpec controllerResponse = testClient.post(ENDPOINT, requestBody);

        // Assert
        TestRestClientResponseUtils.assertResponseIsUnauthorized(controllerResponse, expectedException);
    }

    @Test
    void when_doFilter_invalidBearerToken_then_Unauthorized() throws FirebaseAuthException {
        // Arrange
        BadCredentialsException expectedException = new BadCredentialsException("Non existent or malformed token in request");
        FirebaseToken firebaseToken = FirebaseAuthMock.mockFirebaseToken(testUser);
        when(authenticationService.verifyToken(RAW_JWT_TOKEN)).thenReturn(firebaseToken);

        // Act
        TestRestClient testClient = testRestClientBuilder
            .withSpringSecurity()
            .withHeader(HttpHeaders.AUTHORIZATION, PREFIX_BEARER_TOKEN + " ")
            .build();
        GoogleLoginRequest requestBody = new GoogleLoginRequest(RAW_JWT_TOKEN);
        ResponseSpec controllerResponse = testClient.post(ENDPOINT, requestBody);

        // Assert
        TestRestClientResponseUtils.assertResponseIsUnauthorized(controllerResponse, expectedException);
    }
}
