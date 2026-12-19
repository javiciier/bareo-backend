/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.backend.application.usecase.authentication;

import com.corusoft.bareo.backend.application.usecase.authentication.command.GoogleLoginUseCaseCommand;
import com.corusoft.bareo.backend.application.usecase.authentication.result.GoogleLoginUseCaseResult;
import com.google.firebase.auth.FirebaseAuthException;

public interface GoogleLoginUseCase {

    GoogleLoginUseCaseResult execute(GoogleLoginUseCaseCommand command) throws FirebaseAuthException;
}
