package com.chatapp.web.chatbot;

import com.chatapp.web.login.UserDetailsImplementation;
import com.chatapp.web.signup.UserInfo;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ChatbotControllerTest {
    @Test
    void submitsTheRequestForTheAuthenticatedUserAndReturnsTheTurn() {
        var service = mock(ChatbotService.class);
        var controller = new ChatbotController(service);
        var user = new UserInfo();
        user.setId(7L);
        var request = UUID.randomUUID();
        var messages = List.of(new ChatbotService.Message(1L, request, "user", "Hi", Instant.EPOCH),
                new ChatbotService.Message(2L, request, "assistant", "Hello", Instant.EPOCH));
        when(service.send(7L, request, "Hi")).thenReturn(messages);

        assertThat(controller.send(new UserDetailsImplementation(user), new ChatbotController.SendRequest(request, "Hi")))
                .containsExactlyElementsOf(messages);
    }
}
