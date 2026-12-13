
package com.ajay.leetcodegithubauth.controller;

import com.ajay.leetcodegithubauth.dto.GitHubTokenResponse;
import com.ajay.leetcodegithubauth.dto.TokenExchangeRequest;
import com.ajay.leetcodegithubauth.service.GithubOAuthService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GitHubOAuthControllerTest {

    private GithubOAuthService githubOAuthService;
    private GitHubOAuthController controller;

    @BeforeEach
    void setUp() {

        githubOAuthService = mock(GithubOAuthService.class);

        controller = new GitHubOAuthController(
                githubOAuthService
        );
    }

    @Test
    void shouldExchangeCodeForTokenSuccessfully() {

        // Arrange
        TokenExchangeRequest request =
                new TokenExchangeRequest(
                        "test-code",
                        "test-verifier",
                        "https://test.chromiumapp.org/"
                );

        GitHubTokenResponse expectedResponse =
                new GitHubTokenResponse(
                        "test-access-token",
                        3600L,
                        "test-refresh-token",
                        86400L,
                        "bearer",
                        "repo"
                );

        when(githubOAuthService.exchangeCodeForToken(request))
                .thenReturn(expectedResponse);

        // Act
        ResponseEntity<GitHubTokenResponse> response =
                controller.exchangeCodeForToken(request);

        // Assert
        assertEquals(HttpStatus.OK, response.getStatusCode());

        assertNotNull(response.getBody());

        assertEquals(
                "test-access-token",
                response.getBody().accessToken()
        );

        assertEquals(expectedResponse, response.getBody());

        verify(githubOAuthService, times(1))
                .exchangeCodeForToken(request);
    }
    @Test
        void shouldDemonstrateCiFailureDetection() {
                assertEquals(10, 20);
        }

}
