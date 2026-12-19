package com.autoheal.robo.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LegadoProxyServiceTest {

    @Mock
    private HttpClient httpClient;

    @Mock
    private HttpResponse<String> httpResponse;

    @Test
    @SuppressWarnings("unchecked")
    void shouldProxyStatusQuebrarAndRestaurar() throws Exception {
        LegadoProxyService service = new LegadoProxyService(httpClient, new ObjectMapper(), "http://localhost:8081/");

        when(httpResponse.statusCode()).thenReturn(200);
        when(httpResponse.body()).thenReturn("{\"broken\": false}");
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(httpResponse);

        Map<String, Object> status = service.getStatus();
        assertThat(status.get("broken")).isEqualTo(false);
        assertThat(status.get("mode")).isEqualTo("NORMAL");

        when(httpResponse.body()).thenReturn("{\"broken\": true}");
        Map<String, Object> broken = service.quebrar();
        assertThat(broken.get("broken")).isEqualTo(true);
        assertThat(broken.get("mode")).isEqualTo("QUEBRADO");

        when(httpResponse.body()).thenReturn("{\"broken\": false}");
        Map<String, Object> restored = service.restaurar();
        assertThat(restored.get("broken")).isEqualTo(false);
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldThrowOnHttpError() throws Exception {
        LegadoProxyService service = new LegadoProxyService(httpClient, new ObjectMapper(), "http://localhost:8081");
        when(httpResponse.statusCode()).thenReturn(500);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(httpResponse);

        assertThatThrownBy(service::getStatus)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("500");
    }
}
