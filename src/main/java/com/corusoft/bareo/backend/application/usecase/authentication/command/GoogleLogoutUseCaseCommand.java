/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.backend.application.usecase.authentication.command;

import com.corusoft.bareo.backend.domain.entity.user.vo.UserId;

public record GoogleLogoutUseCaseCommand(UserId userId) {}
