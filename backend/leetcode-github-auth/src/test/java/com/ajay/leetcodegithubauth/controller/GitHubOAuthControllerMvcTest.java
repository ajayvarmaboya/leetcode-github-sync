
package com.ajay.leetcodegithubauth.controller;

import com.ajay.leetcodegithubauth.dto.GitHubTokenResponse;
import com.ajay.leetcodegithubauth.dto.TokenExchangeRequest;
import com.ajay.leetcodegithubauth.service.GithubOAuthService;
import com.ajay.leetcodegithubauth.exception.InvalidRedirectUriException;
import com.ajay.leetcodegithubauth.exception.OAuthExchangeException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.http.HttpStatus;
import java.net.SocketTimeoutException;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
    controllers = GitHubOAuthController.class,
    properties = {
        "github.client-id=test-client",
        "github.client-secret=test-secret",
        "github.redirect-uri=https://test.chromiumapp.org/"
    }
)
class GitHubOAuthControllerMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GithubOAuthService githubOAuthService;

    private static final String ENDPOINT =
            "/api/auth/github/exchange";


    // Test 1: Successful token exchange

    @Test
    void shouldReturnTokenForValidRequest() throws Exception {

        TokenExchangeRequest request =
                new TokenExchangeRequest(
                        "test-code",
                        "test-verifier",
                        "https://test.chromiumapp.org/"
                );

        GitHubTokenResponse tokenResponse =
                new GitHubTokenResponse(
                        "test-access-token",
                        3600L,
                        "test-refresh-token",
                        86400L,
                        "bearer",
                        "repo"
                );

        when(githubOAuthService.exchangeCodeForToken(request))
                .thenReturn(tokenResponse);

        String requestBody = """
                {
                    "code": "test-code",
                    "codeVerifier": "test-verifier",
                    "redirectUri": "https://test.chromiumapp.org/"
                }
                """;

        mockMvc.perform(
                post(ENDPOINT)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody)
        )
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(
                MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.access_token")
                .value("test-access-token"))
        .andExpect(jsonPath("$.token_type")
                .value("bearer"))
        .andExpect(jsonPath("$.expires_in")
                .value(3600))
        .andExpect(jsonPath("$.scope")
                .value("repo"));

        verify(githubOAuthService, times(1))
                .exchangeCodeForToken(request);
    }


    // Test 2: Missing authorization code

    @Test
    void shouldRejectMissingCode() throws Exception {

        String requestBody = """
                {
                    "codeVerifier": "test-verifier",
                    "redirectUri": "https://test.chromiumapp.org/"
                }
                """;

        mockMvc.perform(
                post(ENDPOINT)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody)
        )
        .andExpect(status().isBadRequest());

        verifyNoInteractions(githubOAuthService);
    }


    // Test 3: Blank authorization code

    @Test
    void shouldRejectBlankCode() throws Exception {

        String requestBody = """
                {
                    "code": "   ",
                    "codeVerifier": "test-verifier",
                    "redirectUri": "https://test.chromiumapp.org/"
                }
                """;

        mockMvc.perform(
                post(ENDPOINT)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody)
        )
        .andExpect(status().isBadRequest());

        verifyNoInteractions(githubOAuthService);
    }


    // Test 4: Missing PKCE verifier

    @Test
    void shouldRejectMissingCodeVerifier() throws Exception {

        String requestBody = """
                {
                    "code": "test-code",
                    "redirectUri": "https://test.chromiumapp.org/"
                }
                """;

        mockMvc.perform(
                post(ENDPOINT)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody)
        )
        .andExpect(status().isBadRequest());

        verifyNoInteractions(githubOAuthService);
    }


    // Test 5: Missing redirect URI

    @Test
    void shouldRejectMissingRedirectUri() throws Exception {

        String requestBody = """
                {
                    "code": "test-code",
                    "codeVerifier": "test-verifier"
                }
                """;

        mockMvc.perform(
                post(ENDPOINT)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody)
        )
        .andExpect(status().isBadRequest());

        verifyNoInteractions(githubOAuthService);
    }


    // Test 6: Malformed JSON

    @Test
    void shouldRejectMalformedJson() throws Exception {

        String requestBody = """
                {
                    "code": "test-code",
                """;

        mockMvc.perform(
                post(ENDPOINT)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody)
        )
        .andExpect(status().isBadRequest());

        verifyNoInteractions(githubOAuthService);
    }

        private String validRequestBody() {

        return """
                {
                        "code": "test-code",
                        "codeVerifier": "test-verifier",
                        "redirectUri": "https://test.chromiumapp.org/"
                }
                """;
        }


        // Test 7: Invalid redirect URI

        @Test
        void shouldReturn400ForInvalidRedirectUri() throws Exception {

        when(githubOAuthService.exchangeCodeForToken(
                any(TokenExchangeRequest.class)
        )).thenThrow(new InvalidRedirectUriException(
                "The supplied redirect URI is not allowed."
        ));

        mockMvc.perform(
                post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestBody())
        )
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error")
                .value("INVALID_REDIRECT_URI"))
        .andExpect(jsonPath("$.status").value(400));
        }


        // Test 8: OAuth exchange failure

        @Test
        void shouldReturn400ForOAuthFailure() throws Exception {

        when(githubOAuthService.exchangeCodeForToken(
                any(TokenExchangeRequest.class)
        )).thenThrow(new OAuthExchangeException(
                "GitHub rejected the authorization code."
        ));

        mockMvc.perform(
                post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestBody())
        )
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error")
                .value("OAUTH_EXCHANGE_FAILED"));
        }


        // Test 9: GitHub server failure

        @Test
        void shouldReturn502ForGitHubServerFailure() throws Exception {

        when(githubOAuthService.exchangeCodeForToken(
                any(TokenExchangeRequest.class)
        )).thenThrow(new HttpServerErrorException(
                HttpStatus.INTERNAL_SERVER_ERROR
        ));

        mockMvc.perform(
                post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestBody())
        )
        .andExpect(status().isBadGateway())
        .andExpect(jsonPath("$.error")
                .value("GITHUB_SERVER_ERROR"));
        }


        // Test 10: Network timeout

        @Test
        void shouldReturn504ForNetworkTimeout() throws Exception {

        when(githubOAuthService.exchangeCodeForToken(
                any(TokenExchangeRequest.class)
        )).thenThrow(new ResourceAccessException(
                "Simulated timeout",
                new SocketTimeoutException("Read timed out")
        ));

        mockMvc.perform(
                post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestBody())
        )
        .andExpect(status().isGatewayTimeout())
        .andExpect(jsonPath("$.error")
                .value("GITHUB_TIMEOUT"));
        }

}

