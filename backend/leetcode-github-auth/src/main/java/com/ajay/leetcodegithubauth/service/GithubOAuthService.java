
package com.ajay.leetcodegithubauth.service;

import com.ajay.leetcodegithubauth.config.GithubConfig;
import com.ajay.leetcodegithubauth.dto.GitHubTokenResponse;
import com.ajay.leetcodegithubauth.dto.TokenExchangeRequest;
import com.ajay.leetcodegithubauth.exception.InvalidRedirectUriException;
import com.ajay.leetcodegithubauth.exception.OAuthExchangeException;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.net.URI;

@Service
public class GithubOAuthService {

    private static final String GITHUB_TOKEN_URL =
            "https://github.com/login/oauth/access_token";

    private final GithubConfig gitHubConfig;
    private final RestClient restClient;

    public GithubOAuthService(
            GithubConfig gitHubConfig,
            RestClient restClient) {

        this.gitHubConfig = gitHubConfig;
        this.restClient = restClient;
    }

    public GitHubTokenResponse exchangeCodeForToken(
            TokenExchangeRequest request) {

        // Step 1: Validate the supplied redirect URI
        validateRedirectUri(request.redirectUri());

        // Step 2: Construct the OAuth request
        MultiValueMap<String, String> formData =
                new LinkedMultiValueMap<>();

        formData.add(
                "client_id",
                gitHubConfig.getClientId()
        );

        formData.add(
                "client_secret",
                gitHubConfig.getClientSecret()
        );

        formData.add("code", request.code());

        formData.add(
                "redirect_uri",
                gitHubConfig.getRedirectUri()
        );

        formData.add(
                "code_verifier",
                request.codeVerifier()
        );

        // Step 3: Execute the GitHub HTTP request
        GitHubTokenResponse response = restClient.post()
                .uri(URI.create(GITHUB_TOKEN_URL))
                .contentType(
                        MediaType.APPLICATION_FORM_URLENCODED
                )
                .accept(MediaType.APPLICATION_JSON)
                .body(formData)
                .retrieve()
                .body(GitHubTokenResponse.class);

        // Step 4: Validate GitHub's response
        validateTokenResponse(response);

        // Step 5: Return the verified token response
        return response;
    }

    private void validateRedirectUri(String redirectUri) {

        String trustedRedirectUri =
                gitHubConfig.getRedirectUri();

        if (trustedRedirectUri == null
                || trustedRedirectUri.isBlank()) {

            throw new IllegalStateException(
                    "GitHub redirect URI is not configured."
            );
        }

        if (!trustedRedirectUri.equals(redirectUri)) {

            throw new InvalidRedirectUriException(
                    "The supplied redirect URI is not allowed."
            );
        }
    }

    private void validateTokenResponse(
            GitHubTokenResponse response) {

        if (response == null
                || response.accessToken() == null
                || response.accessToken().isBlank()) {

            throw new OAuthExchangeException(
                    "GitHub rejected the authorization code "
                    + "or returned an invalid token response."
            );
        }
    }
}
