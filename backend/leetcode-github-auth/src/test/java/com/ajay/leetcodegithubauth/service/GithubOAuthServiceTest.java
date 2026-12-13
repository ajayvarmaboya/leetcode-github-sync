
package com.ajay.leetcodegithubauth.service;

import com.ajay.leetcodegithubauth.config.GithubConfig;
import com.ajay.leetcodegithubauth.dto.GitHubTokenResponse;
import com.ajay.leetcodegithubauth.dto.TokenExchangeRequest;
import com.ajay.leetcodegithubauth.exception.InvalidRedirectUriException;
import com.ajay.leetcodegithubauth.exception.OAuthExchangeException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.net.SocketTimeoutException;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class GithubOAuthServiceTest {

    private GithubOAuthService githubOAuthService;
    private MockRestServiceServer mockServer;

    private static final String GITHUB_TOKEN_URL =
            "https://github.com/login/oauth/access_token";

    private static final String REDIRECT_URI =
            "https://test.chromiumapp.org/";

    @BeforeEach
    void setUp() {

        GithubConfig config = new GithubConfig();

        config.setClientId("test-client");
        config.setClientSecret("test-secret");
        config.setRedirectUri(REDIRECT_URI);

        RestClient.Builder builder = RestClient.builder();

        mockServer = MockRestServiceServer
                .bindTo(builder)
                .build();

        RestClient restClient = builder.build();

        githubOAuthService = new GithubOAuthService(
                config,
                restClient
        );
    }

    private TokenExchangeRequest createRequest() {

        return new TokenExchangeRequest(
                "test-code",
                "test-verifier",
                REDIRECT_URI
        );
    }


    // Test 1: Successful token exchange

    @Test
    void shouldExchangeAuthorizationCodeSuccessfully() {

        MultiValueMap<String, String> expectedForm =
                new LinkedMultiValueMap<>();

        expectedForm.add("client_id", "test-client");
        expectedForm.add("client_secret", "test-secret");
        expectedForm.add("code", "test-code");
        expectedForm.add("code_verifier", "test-verifier");
        expectedForm.add("redirect_uri", REDIRECT_URI);

        String responseBody = """
                {
                    "access_token": "test-access-token",
                    "expires_in": 3600,
                    "refresh_token": "test-refresh-token",
                    "refresh_token_expires_in": 86400,
                    "token_type": "bearer",
                    "scope": "repo"
                }
                """;

        mockServer.expect(requestTo(GITHUB_TOKEN_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(content().formData(expectedForm))
                .andRespond(withSuccess(
                        responseBody,
                        MediaType.APPLICATION_JSON
                ));

        GitHubTokenResponse response =
                githubOAuthService.exchangeCodeForToken(
                        createRequest()
                );

        assertNotNull(response);

        assertAll(
                () -> assertEquals(
                        "test-access-token",
                        response.accessToken()
                ),
                () -> assertEquals(
                        3600L,
                        response.expiresIn()
                ),
                () -> assertEquals(
                        "test-refresh-token",
                        response.refreshToken()
                ),
                () -> assertEquals(
                        86400L,
                        response.refreshTokenExpiresIn()
                ),
                () -> assertEquals(
                        "bearer",
                        response.tokenType()
                ),
                () -> assertEquals(
                        "repo",
                        response.scope()
                )
        );

        mockServer.verify();
    }


    // Test 2: GitHub returns HTTP 401

    @Test
    void shouldThrowExceptionForUnauthorizedResponse() {

        mockServer.expect(requestTo(GITHUB_TOKEN_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withUnauthorizedRequest());

        assertThrows(
                HttpClientErrorException.Unauthorized.class,
                () -> githubOAuthService
                        .exchangeCodeForToken(createRequest())
        );

        mockServer.verify();
    }


    // Test 3: GitHub returns HTTP 400

    @Test
    void shouldThrowExceptionForBadRequest() {

        mockServer.expect(requestTo(GITHUB_TOKEN_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withBadRequest());

        assertThrows(
                HttpClientErrorException.BadRequest.class,
                () -> githubOAuthService
                        .exchangeCodeForToken(createRequest())
        );

        mockServer.verify();
    }


    // Test 4: GitHub returns HTTP 500

    @Test
    void shouldThrowExceptionForUpstreamServerFailure() {

        mockServer.expect(requestTo(GITHUB_TOKEN_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withServerError());

        assertThrows(
                HttpServerErrorException.class,
                () -> githubOAuthService
                        .exchangeCodeForToken(createRequest())
        );

        mockServer.verify();
    }


    // Test 5: Simulate a network timeout

    @Test
    void shouldThrowExceptionForNetworkTimeout() {

        mockServer.expect(requestTo(GITHUB_TOKEN_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(request -> {
                    throw new SocketTimeoutException(
                            "Simulated timeout"
                    );
                });

        assertThrows(
                ResourceAccessException.class,
                () -> githubOAuthService
                        .exchangeCodeForToken(createRequest())
        );

        mockServer.verify();
    }

    // Test 6: Reject untrusted redirect URI

    @Test
    void shouldRejectUntrustedRedirectUri() {

        TokenExchangeRequest invalidRequest =
                new TokenExchangeRequest(
                        "test-code",
                        "test-verifier",
                        "https://untrusted.example.com/"
                );

        assertThrows(
                InvalidRedirectUriException.class,
                () -> githubOAuthService
                        .exchangeCodeForToken(invalidRequest)
        );

        mockServer.verify();
    }


    // Test 7: Reject response without access token

    @Test
    void shouldRejectMissingAccessToken() {

        String responseBody = """
                {
                    "token_type": "bearer"
                }
                """;

        mockServer.expect(requestTo(GITHUB_TOKEN_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(
                        responseBody,
                        MediaType.APPLICATION_JSON
                ));

        assertThrows(
                OAuthExchangeException.class,
                () -> githubOAuthService
                        .exchangeCodeForToken(createRequest())
        );

        mockServer.verify();
    }


    // Test 8: Reject blank access token

    @Test
    void shouldRejectBlankAccessToken() {

        String responseBody = """
                {
                    "access_token": "   ",
                    "token_type": "bearer"
                }
                """;

        mockServer.expect(requestTo(GITHUB_TOKEN_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(
                        responseBody,
                        MediaType.APPLICATION_JSON
                ));

        assertThrows(
                OAuthExchangeException.class,
                () -> githubOAuthService
                        .exchangeCodeForToken(createRequest())
        );

        mockServer.verify();
    }

}
