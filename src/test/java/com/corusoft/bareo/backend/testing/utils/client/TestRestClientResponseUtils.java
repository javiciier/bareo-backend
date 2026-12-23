/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.backend.testing.utils.client;

import java.util.Objects;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import com.corusoft.bareo.backend.presentation.api.ApiResponse;
import com.corusoft.bareo.backend.presentation.api.error.ApiErrorResponseBody;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.test.web.servlet.client.RestTestClient.BodyContentSpec;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class TestRestClientResponseUtils {
    private static final String NOT_NULL_RESPONSE_MESSAGE = "Response to assert must not be null";
    private static final String NOT_NULL_TYPE_MESSAGE = "Response type must not be null";
    private static final String NOT_NULL_API_RESPONSE_MESSAGE = "ApiResponse must not be null";
    private static final String NOT_NULL_API_RESPONSE_DATA_MESSAGE = "ApiResponse data must not be null";

    // region 2XX RESPONSES

    public static void assertResponseIsOk(ResponseSpec response) {
        BodyContentSpec bodyContent = assertApiResponseIsSuccess(response, HttpStatus.OK);

        bodyContent.jsonPath("$.data").doesNotExist();
    }

    public static <T> T assertResponseIsOk(ResponseSpec response, ParameterizedTypeReference<ApiResponse<T>> type) {
        assertApiResponseIsSuccess(response, HttpStatus.OK);

        return toApiResponse(response, type).data();
    }

    public static <T> T assertResponseIsCreated(
            ResponseSpec response, ParameterizedTypeReference<ApiResponse<T>> type, String locationHeader) {
        assertApiResponseIsSuccess(response, HttpStatus.CREATED);

        response.expectHeader().location(locationHeader);

        return toApiResponse(response, type).data();
    }

    // endregion 2XX RESPONSES

    // region 3XX RESPONSES
    // endregion 3XX RESPONSES

    // region 4XX RESPONSES

    public static ApiErrorResponseBody assertResponseIsBadRequest(ResponseSpec response, Exception expectedException) {
        return assertResponseIsBadRequest(response, expectedException, null);
    }

    public static ApiErrorResponseBody assertResponseIsBadRequest(
            ResponseSpec response, Exception expectedException, String expectedErrorMessage) {
        assertApiResponseIsError(response, HttpStatus.BAD_REQUEST);

        return toApiErrorResponseBody(response, HttpStatus.BAD_REQUEST, expectedException);
    }

    public static ApiErrorResponseBody assertResponseIsUnauthorized(
            ResponseSpec response, Exception expectedException) {
        return assertResponseIsUnauthorized(response, expectedException, null);
    }

    public static ApiErrorResponseBody assertResponseIsUnauthorized(
            ResponseSpec response, Exception expectedException, String expectedErrorMessage) {
        assertApiResponseIsError(response, HttpStatus.UNAUTHORIZED);

        return toApiErrorResponseBody(response, HttpStatus.UNAUTHORIZED, expectedException, expectedErrorMessage);
    }

    public static ApiErrorResponseBody assertResponseIsNotFound(ResponseSpec response, Exception expectedException) {
        return assertResponseIsNotFound(response, expectedException, null);
    }

    public static ApiErrorResponseBody assertResponseIsNotFound(
            ResponseSpec response, Exception expectedException, String expectedErrorMessage) {
        assertApiResponseIsError(response, HttpStatus.NOT_FOUND);

        return toApiErrorResponseBody(response, HttpStatus.NOT_FOUND, expectedException, expectedErrorMessage);
    }

    // endregion 4XX RESPONSES

    // region 5XX RESPONSES

    public static ApiErrorResponseBody assertResponseIsInternalServerError(
            ResponseSpec response, Exception expectedException) {
        return assertResponseIsInternalServerError(response, expectedException, null);
    }

    public static ApiErrorResponseBody assertResponseIsInternalServerError(
            ResponseSpec response, Exception expectedException, String expectedErrorMessage) {
        assertApiResponseIsError(response, HttpStatus.INTERNAL_SERVER_ERROR);

        return toApiErrorResponseBody(
                response, HttpStatus.INTERNAL_SERVER_ERROR, expectedException, expectedErrorMessage);
    }

    // endregion 5XX RESPONSES

    // region AUXILIAR METHODS

    private static BodyContentSpec assertApiResponse(
            ResponseSpec response, HttpStatusCode statusCode, boolean isSuccess) {
        Objects.requireNonNull(response, NOT_NULL_RESPONSE_MESSAGE);

        response.expectStatus().isEqualTo(statusCode);
        BodyContentSpec body = response.expectBody();
        body.jsonPath("$.success").isEqualTo(isSuccess).jsonPath("$.timestamp").isNotEmpty();

        return body;
    }

    private static BodyContentSpec assertApiResponseIsSuccess(ResponseSpec response, HttpStatusCode statusCode) {
        return assertApiResponse(response, statusCode, true);
    }

    private static BodyContentSpec assertApiResponseIsError(ResponseSpec response, HttpStatusCode statusCode) {
        return assertApiResponse(response, statusCode, false);
    }

    private static <T> ApiResponse<T> toApiResponse(
            ResponseSpec response, ParameterizedTypeReference<ApiResponse<T>> type) {
        Objects.requireNonNull(type, NOT_NULL_TYPE_MESSAGE);

        response.expectBody().jsonPath("$.data").exists();
        ApiResponse<T> apiResponse = response.expectBody(type).returnResult().getResponseBody();

        assertNotNull(apiResponse, NOT_NULL_API_RESPONSE_MESSAGE);
        assertNotNull(apiResponse.data(), NOT_NULL_API_RESPONSE_DATA_MESSAGE);

        return apiResponse;
    }

    private static ApiErrorResponseBody toApiErrorResponseBody(
            ResponseSpec response, HttpStatus expectedStatus, Exception expectedException) {
        return toApiErrorResponseBody(response, expectedStatus, expectedException, null);
    }

    private static ApiErrorResponseBody toApiErrorResponseBody(
            ResponseSpec response, HttpStatus expectedStatus, Exception expectedException, String expectedMessage) {
        // Extract error from response
        ApiResponse<ApiErrorResponseBody> apiResponse = toApiResponse(response, new ParameterizedTypeReference<>() {});
        ApiErrorResponseBody errorBody = apiResponse.data();

        // Assertions over error
        assertEquals(expectedStatus.getReasonPhrase(), errorBody.status(), "Error status does not match");
        assertEquals(expectedStatus.value(), errorBody.statusCode(), "Error status code does not match");
        assertEquals(
                expectedException.getClass().getCanonicalName(),
                errorBody.exception(),
                "Exception class does not match"
        );
        assertNotNull(errorBody.message(), "Error message is null");
        if (expectedMessage != null) {
            assertEquals(expectedMessage, errorBody.message(), "Error message does not match with expected error body message");
        } else {
            assertEquals(expectedException.getMessage(), errorBody.debugMessage(), "Error message does not match with expected exception message");
        }

        return errorBody;
    }

    // endregion AUXILIAR METHODS
}
