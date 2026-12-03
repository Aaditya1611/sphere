package com.chatapp.web.chatbot;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class GeminiClient {
    private final RestClient client;
    private final String apiKey;
    private final String model;

    @Autowired
    public GeminiClient(@Value("${chatbot.gemini.api-key:}") String apiKey,
                        @Value("${chatbot.gemini.model:gemini-3.5-flash-lite}") String model) {
        this.apiKey = apiKey;
        this.model = model;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10_000);
        factory.setReadTimeout(45_000);
        this.client = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com")
                .requestFactory(factory).build();
    }

    public boolean configured() { return !apiKey.isBlank(); }

    GeminiClient(RestClient client, String apiKey, String model) {
        this.client = client;
        this.apiKey = apiKey;
        this.model = model;
    }

    public String reply(List<ChatbotMessage> history, String prompt) {
        if (!configured()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Chatbot is not configured yet. Ask the administrator to set GEMINI_API_KEY.");
        List<Map<String, Object>> contents = new ArrayList<>();
        for (var message : history) {
            contents.add(content(message.getRole().equals("assistant") ? "model" : "user", message.getContent()));
        }
        contents.add(content("user", prompt));
        try {
            JsonNode response = client.post().uri("/v1beta/models/{model}:generateContent", model)
                    .header("x-goog-api-key", apiKey)
                    .body(Map.of("contents", contents,
                            "systemInstruction", Map.of("parts", List.of(Map.of("text",
                                    "You are Sphere Chatbot, a friendly, helpful AI assistant. Be clear and concise. "
                                    + "You cannot access private friend conversations or perform account actions."))),
                            "generationConfig", Map.of("maxOutputTokens", 2048)))
                    .retrieve().body(JsonNode.class);
            StringBuilder text = new StringBuilder();
            if (response != null) {
                for (JsonNode part : response.path("candidates").path(0).path("content").path("parts")) {
                    if (!part.path("thought").asBoolean(false)) text.append(part.path("text").asText(""));
                }
            }
            if (text.toString().isBlank()) throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "The AI could not answer that message. Try rephrasing it.");
            return text.toString().strip();
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 429) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "The AI free-tier quota is temporarily exhausted. Please try again later.");
            // Do not expose provider bodies or map provider authorization errors to user logout.
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "The AI provider is unavailable. Please try again later or contact the administrator.");
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT,
                    "The AI did not respond in time. Please try again.");
        }
    }

    private Map<String, Object> content(String role, String text) {
        return Map.of("role", role, "parts", List.of(Map.of("text", text)));
    }
}
