/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.backend.presentation.controller.advice;

import com.corusoft.bareo.backend.presentation.api.error.ServiceException;
import java.util.Locale;

import lombok.ToString;
import lombok.extern.slf4j.Slf4j;

import com.corusoft.bareo.backend.domain.exception.auth.ExpiredTokenException;
import com.corusoft.bareo.backend.domain.exception.auth.InvalidTokenException;
import com.corusoft.bareo.backend.domain.exception.auth.UnauthorizedActionException;
import com.corusoft.bareo.backend.domain.exception.user.UserNotFoundException;
import com.corusoft.bareo.backend.shared.MessageTranslator;
import com.corusoft.bareo.backend.presentation.api.ApiResponse;
import com.corusoft.bareo.backend.presentation.api.error.ApiErrorResponseBody;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;

import static com.corusoft.bareo.backend.presentation.api.ApiResponseBuilder.error;

@ToString
@ControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
@Slf4j
public class DomainControllerAdvice {

    private final MessageTranslator translator;

    public DomainControllerAdvice(MessageTranslator translator) {
        this.translator = translator;
    }

    private void logError(Exception ex) {
        logger.error("A {} exception was thrown", ex.getClass().getSimpleName());
    }

    @ResponseBody
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    @ExceptionHandler({ServiceException.class})
    public ApiResponse<ApiErrorResponseBody> handleServiceException(ServiceException ex, Locale locale) {
        logError(ex);
        String errorMessage = translator.generateMessage(ex, locale);

        return error(HttpStatus.INTERNAL_SERVER_ERROR, errorMessage, ex);
    }

    @ResponseBody
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    @ExceptionHandler({UnauthorizedActionException.class})
    public ApiResponse<ApiErrorResponseBody> handleUnauthorizedActionException(
            UnauthorizedActionException ex, Locale locale) {
        logError(ex);
        String errorMessage = translator.generateMessage(ex, locale);

        return error(HttpStatus.UNAUTHORIZED, errorMessage, ex);
    }

    @ResponseBody
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    @ExceptionHandler({InvalidTokenException.class})
    public ApiResponse<ApiErrorResponseBody> handleInvalidTokenException(InvalidTokenException ex, Locale locale) {
        logError(ex);
        String errorMessage = translator.generateMessage(ex, locale);

        return error(HttpStatus.UNAUTHORIZED, errorMessage, ex);
    }

    @ResponseBody
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    @ExceptionHandler({ExpiredTokenException.class})
    public ApiResponse<ApiErrorResponseBody> handleExpiredTokenException(ExpiredTokenException ex, Locale locale) {
        logError(ex);
        String errorMessage = translator.generateMessage(ex, locale);

        return error(HttpStatus.UNAUTHORIZED, errorMessage, ex);
    }

    @ResponseBody
    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ExceptionHandler({UserNotFoundException.class})
    public ApiResponse<ApiErrorResponseBody> handleUserNotFoundException(UserNotFoundException ex, Locale locale) {
        logError(ex);
        String errorMessage = translator.generateMessage(ex, locale);

        return error(HttpStatus.NOT_FOUND, errorMessage, ex);
    }
}
