/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.bareobackend.testing.utils.client;

import com.corusoft.bareo.bareobackend.presentation.api.ApiResponse;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ApiResponseTestUtils {

    public static <T> void checkResponseIsEmpty(ApiResponse<T> apiResponse) {
        assertAll(
                () -> assertNotNull(apiResponse),
                () -> assertTrue(apiResponse.success()),
                () -> assertNull(apiResponse.data()));
    }

    public static <T> T checkResponseHasData(ApiResponse<T> apiResponse) {
        assertAll(
                () -> assertNotNull(apiResponse),
                () -> assertTrue(apiResponse.success()),
                () -> assertNotNull(apiResponse.data()));

        return apiResponse.data();
    }

    public static <T> T checkResponseHasError(ApiResponse<T> apiResponse) {
        assertAll(
                () -> assertNotNull(apiResponse),
                () -> assertFalse(apiResponse.success()),
                () -> assertNotNull(apiResponse.data()));

        return apiResponse.data();
    }
}
