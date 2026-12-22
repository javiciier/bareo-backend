/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.backend.infrastructure.config.security.filters;

import static com.corusoft.bareo.backend.infrastructure.config.security.SecurityConstants.PREFIX_BEARER_TOKEN;
import static com.corusoft.bareo.backend.infrastructure.config.security.SecurityConstants.USER_ID_REQUEST_ATTRIBUTE;
import static java.util.Objects.isNull;

import com.corusoft.bareo.backend.application.service.authentication.AuthenticationService;
import com.corusoft.bareo.backend.domain.entity.user.vo.UserId;
import com.corusoft.bareo.backend.infrastructure.thirdparty.firebase.security.FirebaseAuthenticatedUserDetails;
import com.google.firebase.auth.FirebaseToken;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

/** Filter to validate and authenticate requests using Firebase Authentication. */
@Slf4j
@Component
public class FirebaseTokenAuthenticationRequestFilter extends OncePerRequestFilter {

    private final AuthenticationService authenticationService;
    private final HandlerExceptionResolver handlerExceptionResolver;

    public FirebaseTokenAuthenticationRequestFilter(
        AuthenticationService authenticationService,
        @Qualifier("handlerExceptionResolver") HandlerExceptionResolver handlerExceptionResolver) {
        this.authenticationService = authenticationService;
        this.handlerExceptionResolver = handlerExceptionResolver;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) {
        try {
            String requestToken = extractTokenFromRequest(request);
            FirebaseToken firebaseToken = authenticationService.verifyToken(requestToken);
            UsernamePasswordAuthenticationToken authToken = buildAuthenticationToken(firebaseToken, request);

            SecurityContextHolder.getContext().setAuthentication(authToken);

            // Continue filtering requests
            filterChain.doFilter(request, response);
        } catch (Exception e) {
            logger.error("Error authenticating user with Firebase token: {}", e.getMessage());
            // Delegate expeptions to common controller advices
            handlerExceptionResolver.resolveException(request, response, null, e);
        }
    }

    private String extractTokenFromRequest(HttpServletRequest req) throws BadCredentialsException {
        // Check response contains Authorization header
        String authHeader = req.getHeader(HttpHeaders.AUTHORIZATION);
        if (isNull(authHeader)) {
            String message = "Missing request '%s' header".formatted(HttpHeaders.AUTHORIZATION);
            logger.error(message);
            throw new BadCredentialsException(message);
        }
        if (authHeader.strip().isBlank()) {
            String message = "Request header '%s' is blank or empty".formatted(HttpHeaders.AUTHORIZATION);
            logger.error(message);
            throw new BadCredentialsException(message);
        }
        if (!authHeader.startsWith(PREFIX_BEARER_TOKEN)) {
            String message = "Token must be prefixed with '%s'".formatted(PREFIX_BEARER_TOKEN);
            logger.error(message);
            throw new BadCredentialsException(message);
        }

        // Remove "Bearer " from header
        String token = authHeader.replace(PREFIX_BEARER_TOKEN, "").strip();
        if (token.strip().isBlank()) {
            String message = "Non existent or malformed token in request";
            logger.debug(message);
            throw new BadCredentialsException(message);
        }

        return token;
    }

    private UsernamePasswordAuthenticationToken buildAuthenticationToken(FirebaseToken token, HttpServletRequest req)
            throws BadCredentialsException {
        if (isNull(token)) {
            String message = "Non existent or malformed token in request";
            logger.debug(message);
            throw new BadCredentialsException(message);
        }

        req.setAttribute(USER_ID_REQUEST_ATTRIBUTE, new UserId(token.getUid()));
        FirebaseAuthenticatedUserDetails principalUserDetails = new FirebaseAuthenticatedUserDetails(token);

        return new UsernamePasswordAuthenticationToken(principalUserDetails, token);
    }
}
