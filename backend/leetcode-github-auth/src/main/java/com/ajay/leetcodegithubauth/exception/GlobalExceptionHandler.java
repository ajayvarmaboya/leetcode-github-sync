
package com.ajay.leetcodegithubauth.exception;

import com.ajay.leetcodegithubauth.dto.ApiErrorResponse;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.time.Instant;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(InvalidRedirectUriException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidRedirect(
            InvalidRedirectUriException exception,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "INVALID_REDIRECT_URI",
                exception.getMessage(),
                request
        );
    }

    @ExceptionHandler(OAuthExchangeException.class)
    public ResponseEntity<ApiErrorResponse> handleOAuthFailure(
            OAuthExchangeException exception,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "OAUTH_EXCHANGE_FAILED",
                exception.getMessage(),
                request
        );
    }

    @ExceptionHandler(HttpClientErrorException.class)
    public ResponseEntity<ApiErrorResponse> handleClientError(
            HttpClientErrorException exception,
            HttpServletRequest request) {

        if (exception.getStatusCode().value() == 400) {

            return buildResponse(
                    HttpStatus.BAD_REQUEST,
                    "OAUTH_REQUEST_REJECTED",
                    "GitHub rejected the token exchange request.",
                    request
            );
        }

        return buildResponse(
                HttpStatus.BAD_GATEWAY,
                "GITHUB_API_ERROR",
                "Unable to complete GitHub authentication.",
                request
        );
    }

    @ExceptionHandler(HttpServerErrorException.class)
    public ResponseEntity<ApiErrorResponse> handleServerError(
            HttpServerErrorException exception,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.BAD_GATEWAY,
                "GITHUB_SERVER_ERROR",
                "GitHub authentication service is unavailable.",
                request
        );
    }

    @ExceptionHandler(ResourceAccessException.class)
    public ResponseEntity<ApiErrorResponse> handleNetworkError(
            ResourceAccessException exception,
            HttpServletRequest request) {

        Throwable cause = exception.getCause();

        while (cause != null) {

            if (cause instanceof SocketTimeoutException
                    || cause instanceof HttpTimeoutException) {

                return buildResponse(
                        HttpStatus.GATEWAY_TIMEOUT,
                        "GITHUB_TIMEOUT",
                        "GitHub authentication request timed out.",
                        request
                );
            }

            cause = cause.getCause();
        }

        return buildResponse(
                HttpStatus.BAD_GATEWAY,
                "GITHUB_CONNECTION_ERROR",
                "Unable to connect to GitHub.",
                request
        );
    }

    private ResponseEntity<ApiErrorResponse> buildResponse(
            HttpStatus status,
            String error,
            String message,
            HttpServletRequest request) {

        ApiErrorResponse response = new ApiErrorResponse(
                Instant.now(),
                status.value(),
                error,
                message,
                request.getRequestURI()
        );

        return ResponseEntity
                .status(status)
                .body(response);
    }
}
