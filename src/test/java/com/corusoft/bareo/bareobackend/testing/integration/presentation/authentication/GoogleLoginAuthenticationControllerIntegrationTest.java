/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.bareobackend.testing.integration.presentation.authentication;

import com.corusoft.bareo.bareobackend.domain.entity.user.User;
import com.corusoft.bareo.bareobackend.infrastructure.thirdparty.firebase.FirebaseService;
import com.corusoft.bareo.bareobackend.presentation.api.ApiResponse;
import com.corusoft.bareo.bareobackend.presentation.dto.auth.request.GoogleLoginRequest;
import com.corusoft.bareo.bareobackend.presentation.dto.auth.response.AuthenticatedUserResponse;
import com.corusoft.bareo.bareobackend.presentation.dto.user.response.UserSummaryResponse;
import com.corusoft.bareo.bareobackend.testing.config.annotation.integration.E2EIntegrationTest;
import com.corusoft.bareo.bareobackend.testing.dataset.TestUserDataset;
import com.corusoft.bareo.bareobackend.testing.integration.util.client.TestRestClient;
import com.corusoft.bareo.bareobackend.testing.integration.util.client.TestRestClientBuilder;
import com.corusoft.bareo.bareobackend.testing.mocking.firebase.FirebaseAuthMock;

import com.google.firebase.auth.FirebaseToken;
import com.google.firebase.auth.UserRecord;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import static com.corusoft.bareo.bareobackend.testing.dataset.TestUserDataset.RAW_JWT_TOKEN;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@E2EIntegrationTest
public class GoogleLoginAuthenticationControllerIntegrationTest {
    private static final String ENDPOINT = "/v1/auth/google";
    private final User testUser = TestUserDataset.getTestUser();

    @Autowired
    private TestRestClientBuilder testRestClientBuilder;

    @MockitoBean
    private FirebaseService firebaseService;

    @Test
    void when_googleLogin_then_ok() {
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
                .expectBody(new ParameterizedTypeReference<ApiResponse<AuthenticatedUserResponse>>() {})
                .returnResult()
                .getResponseBody();

        // Assert
        assertAll(
                () -> assertNotNull(apiResponse),
                () -> assertTrue(apiResponse.success()),
                () -> assertNotNull(apiResponse.data()));
        AuthenticatedUserResponse authenticatedUser = apiResponse.data();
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
}
