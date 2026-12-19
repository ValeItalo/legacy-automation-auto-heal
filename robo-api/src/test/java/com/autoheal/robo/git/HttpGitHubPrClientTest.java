package com.autoheal.robo.git;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HttpGitHubPrClientTest {

    @Mock
    private HttpClient httpClient;

    @Mock
    private HttpResponse<String> httpResponse;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @SuppressWarnings("unchecked")
    void shouldCreatePullRequestAndReturnHtmlUrl() throws Exception {
        when(httpResponse.statusCode()).thenReturn(201);
        when(httpResponse.body()).thenReturn("{\"html_url\": \"https://github.com/org/repo/pull/99\"}");
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(httpResponse);

        HttpGitHubPrClient client = new HttpGitHubPrClient(httpClient, objectMapper, "fake-token", "org/repo");

        String url = client.createPullRequest("autoheal/form-hostname-123", "dev", "fix(selector): ...", "body");

        assertThat(url).isEqualTo("https://github.com/org/repo/pull/99");
    }

    @Test
    void shouldRefuseProtectedBranchesOrMissingToken() {
        HttpGitHubPrClient client = new HttpGitHubPrClient(httpClient, objectMapper, "fake-token", "org/repo");
        assertThatThrownBy(() -> client.createPullRequest("main", "dev", "t", "b"))
                .isInstanceOf(IllegalArgumentException.class);

        HttpGitHubPrClient unconfigured = new HttpGitHubPrClient(httpClient, objectMapper, "", "");
        assertThatThrownBy(() -> unconfigured.createPullRequest("autoheal/x", "dev", "t", "b"))
                .isInstanceOf(IllegalStateException.class);
    }
}
