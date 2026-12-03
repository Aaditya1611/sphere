package com.chatapp.web.chatbot;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class GeminiClientTest {
    @Test void sendsPromptAndParsesOnlyVisibleReply() {
        var builder = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com");
        var server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/test-model:generateContent"))
                .andExpect(header("x-goog-api-key", "test-key"))
                .andExpect(jsonPath("$.contents[0].parts[0].text").value("Hello"))
                .andRespond(withSuccess("""
                    {"candidates":[{"content":{"parts":[{"thought":true,"text":"hidden"},{"text":"Hi!"}]}}]}
                    """, MediaType.APPLICATION_JSON));
        assertEquals("Hi!", new GeminiClient(builder.build(), "test-key", "test-model").reply(List.of(), "Hello"));
        server.verify();
    }

    @Test void providerAuthenticationFailureDoesNotLogUserOut() {
        var builder = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com");
        var server = MockRestServiceServer.bindTo(builder).build();
        server.expect(anything()).andRespond(withStatus(HttpStatus.FORBIDDEN).body("secret provider error"));
        var failure = assertThrows(ResponseStatusException.class,
                () -> new GeminiClient(builder.build(), "test-key", "model").reply(List.of(), "Hi"));
        assertEquals(HttpStatus.BAD_GATEWAY, failure.getStatusCode());
        assertFalse(failure.getReason().contains("secret"));
    }

    @Test void missingKeyIsOptionalUntilSending() {
        var client = new GeminiClient("", "model");
        assertFalse(client.configured());
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE,
                assertThrows(ResponseStatusException.class, () -> client.reply(List.of(), "Hi")).getStatusCode());
    }

    @Test void quotaAndEmptyResponsesHaveUsefulErrors() {
        for (var status : List.of(HttpStatus.TOO_MANY_REQUESTS, HttpStatus.OK)) {
            var builder = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com");
            var server = MockRestServiceServer.bindTo(builder).build();
            server.expect(anything()).andRespond(withStatus(status).contentType(MediaType.APPLICATION_JSON).body("{}"));
            var error = assertThrows(ResponseStatusException.class,
                    () -> new GeminiClient(builder.build(), "key", "model").reply(List.of(), "Hi"));
            assertEquals(status == HttpStatus.OK ? HttpStatus.BAD_GATEWAY : status, error.getStatusCode());
        }
    }
}
