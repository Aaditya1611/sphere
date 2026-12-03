package com.chatapp.web.chatbot;

import com.chatapp.web.signup.UserInfo;
import java.net.SocketTimeoutException;
import java.util.UUID;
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

    @Test
    void mapsUserAndAssistantHistoryToProviderRolesInOrder() {
        var builder = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com");
        var server = MockRestServiceServer.bindTo(builder).build();
        server.expect(anything())
                .andExpect(jsonPath("$.contents[0].role").value("user"))
                .andExpect(jsonPath("$.contents[0].parts[0].text").value("Earlier question"))
                .andExpect(jsonPath("$.contents[1].role").value("model"))
                .andExpect(jsonPath("$.contents[1].parts[0].text").value("Earlier reply"))
                .andExpect(jsonPath("$.contents[2].parts[0].text").value("Next question"))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":" First "},{"text":"second. "}]}}]}
                        """, MediaType.APPLICATION_JSON));
        var user = new UserInfo();
        var request = UUID.randomUUID();
        var history = List.of(new ChatbotMessage(user, request, "user", "Earlier question"),
                new ChatbotMessage(user, request, "assistant", "Earlier reply"));

        assertEquals("First second.", new GeminiClient(builder.build(), "test-key", "model")
                .reply(history, "Next question"));
        server.verify();
    }

    @Test
    void mapsAnUnavailableConnectionToGatewayTimeout() {
        var builder = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com");
        var server = MockRestServiceServer.bindTo(builder).build();
        server.expect(anything()).andRespond(withException(new SocketTimeoutException("Test timeout")));

        var failure = assertThrows(ResponseStatusException.class,
                () -> new GeminiClient(builder.build(), "test-key", "model").reply(List.of(), "Hi"));
        assertEquals(HttpStatus.GATEWAY_TIMEOUT, failure.getStatusCode());
        server.verify();
    }
}
