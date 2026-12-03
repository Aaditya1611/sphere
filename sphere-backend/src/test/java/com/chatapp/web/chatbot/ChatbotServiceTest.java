package com.chatapp.web.chatbot;

import com.chatapp.web.signup.UserInfo;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.stream.IntStream;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ChatbotServiceTest {
    ChatbotRepository repository;
    GeminiClient gemini;
    EntityManager manager;
    ChatbotService service;
    UUID request = UUID.randomUUID();

    @BeforeEach void setup() {
        repository = mock(ChatbotRepository.class);
        gemini = mock(GeminiClient.class);
        manager = mock(EntityManager.class);
        service = new ChatbotService(repository, gemini, manager);
    }
    void lock(boolean acquired) {
        Query query = mock(Query.class);
        when(manager.createNativeQuery(anyString())).thenReturn(query);
        when(query.setParameter(eq("userId"), eq(7L))).thenReturn(query);
        when(query.getSingleResult()).thenReturn(acquired);
    }
    @Test void historyIsScopedToUserAndChronological() {
        var user = new UserInfo();
        var older = new ChatbotMessage(user, request, "user", "Hi");
        var newer = new ChatbotMessage(user, request, "assistant", "Hello");
        when(repository.history(eq(7L), eq(Long.MAX_VALUE), any(Pageable.class))).thenReturn(List.of(newer, older));
        var history = service.history(7L, null);
        assertEquals(List.of("Hi", "Hello"), history.messages().stream().map(ChatbotService.Message::content).toList());
        assertFalse(history.hasMore());
        verify(repository).history(eq(7L), eq(Long.MAX_VALUE), any(Pageable.class));
    }
    @Test void successfulTurnSavesBothMessages() {
        lock(true);
        when(gemini.reply(anyList(), eq("Hi"))).thenReturn("Hello");
        when(manager.getReference(UserInfo.class, 7L)).thenReturn(new UserInfo());
        when(repository.saveAllAndFlush(anyList())).thenAnswer(invocation -> invocation.getArgument(0));
        var result = service.send(7L, request, " Hi ");
        assertEquals(List.of("user", "assistant"), result.stream().map(ChatbotService.Message::role).toList());
        assertEquals(List.of("Hi", "Hello"), result.stream().map(ChatbotService.Message::content).toList());
    }
    @Test void retriesReuseSavedTurnWithoutCallingProvider() {
        lock(true);
        when(repository.findByUserIdAndRequestIdOrderByIdAsc(7L, request)).thenReturn(List.of(
                new ChatbotMessage(new UserInfo(), request, "user", "Hi"),
                new ChatbotMessage(new UserInfo(), request, "assistant", "Hello")));
        assertEquals(2, service.send(7L, request, "Hi").size());
        verifyNoInteractions(gemini);
    }
    @Test void providerFailureDoesNotSavePartialConversation() {
        lock(true);
        when(gemini.reply(anyList(), anyString())).thenThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY));
        assertThrows(ResponseStatusException.class, () -> service.send(7L, request, "Hi"));
        verify(repository, never()).saveAllAndFlush(anyList());
    }
    @Test void rejectsConcurrentAndInvalidRequests() {
        assertThrows(ResponseStatusException.class, () -> service.send(7L, null, "Hi"));
        assertThrows(ResponseStatusException.class, () -> service.send(7L, request, null));
        assertThrows(ResponseStatusException.class, () -> service.send(7L, request, " "));
        assertThrows(ResponseStatusException.class, () -> service.send(7L, request, "x".repeat(4001)));
        verifyNoInteractions(repository, gemini, manager);
        lock(false);
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> service.send(7L, request, "Hi")).getStatusCode());
        verifyNoInteractions(gemini);
    }

    @Test
    void paginatedHistoryUsesAnExtraRowToIndicateMoreMessages() {
        var user = new UserInfo();
        var rows = IntStream.iterate(51, number -> number > 0, number -> number - 1)
                .mapToObj(number -> new ChatbotMessage(user, request, "user", "Message " + number))
                .toList();
        when(repository.history(7L, 100L, PageRequest.of(0, 51))).thenReturn(rows);
        when(gemini.configured()).thenReturn(true);

        var result = service.history(7L, 100L);

        assertTrue(result.hasMore());
        assertTrue(result.configured());
        assertEquals(50, result.messages().size());
        assertEquals("Message 2", result.messages().getFirst().content());
        assertEquals("Message 51", result.messages().getLast().content());
    }

    @Test
    void rejectsReuseOfARequestIdWithDifferentContent() {
        lock(true);
        when(repository.findByUserIdAndRequestIdOrderByIdAsc(7L, request)).thenReturn(List.of(
                new ChatbotMessage(new UserInfo(), request, "user", "Original message")));

        var failure = assertThrows(ResponseStatusException.class, () -> service.send(7L, request, "Changed message"));

        assertEquals(HttpStatus.CONFLICT, failure.getStatusCode());
        verifyNoInteractions(gemini);
    }

    @Test
    void rateLimitSkipsTheProviderForARecentTurn() {
        lock(true);
        when(repository.history(7L, Long.MAX_VALUE, PageRequest.of(0, 20))).thenAnswer(invocation -> List.of(
                new ChatbotMessage(new UserInfo(), UUID.randomUUID(), "assistant", "Recent answer")));

        var failure = assertThrows(ResponseStatusException.class, () -> service.send(7L, request, "Next message"));

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, failure.getStatusCode());
        verifyNoInteractions(gemini);
    }
}
