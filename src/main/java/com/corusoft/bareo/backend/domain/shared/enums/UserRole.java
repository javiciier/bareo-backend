/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.backend.domain.shared.enums;

public enum UserRole {
    ROLE_BASIC,
    ;

    public static UserRole getDefault() {
        return ROLE_BASIC;
    }
}
