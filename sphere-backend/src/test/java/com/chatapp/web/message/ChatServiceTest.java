package com.chatapp.web.message;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ChatServiceTest {
    private final ChatRepository repository = mock(ChatRepository.class);
    private final ChatService service = new ChatService(repository);

    @Test
    void suppliesAMissingTimestampAndPreservesAnExistingTimestamp() {
        var newChat = new ChatInfo();
        var earliest = LocalDateTime.now();
        service.saveChats(newChat);
        assertThat(newChat.getTimestamp()).isBetween(earliest, LocalDateTime.now());
        verify(repository).save(newChat);

        var existing = new ChatInfo();
        var timestamp = LocalDateTime.of(2025, 1, 1, 12, 0);
        existing.setTimestamp(timestamp);
        service.saveChats(existing);
        assertThat(existing.getTimestamp()).isEqualTo(timestamp);
        verify(repository).save(existing);
    }

    @Test
    void loadsTheRequestedHistoryPageInDescendingTimestampOrder() {
        var page = PageRequest.of(2, 50, Sort.by("timestamp").descending());
        var chat = new ChatInfo();
        when(repository.findConversationHistory(1L, 2L, page)).thenReturn(new PageImpl<>(List.of(chat)));

        assertThat(service.getUserChats(1L, 2L, 2)).containsExactly(chat);
    }

    @Test
    void requestsOnlyTheMostRecentMessageForAPreview() {
        var page = PageRequest.of(0, 1, Sort.by("timestamp").descending());
        var chat = new ChatInfo();
        when(repository.findConversationHistory(1L, 2L, page)).thenReturn(new PageImpl<>(List.of(chat)));

        assertThat(service.findLastMessageHistory(1L, 2L)).containsExactly(chat);
    }

    @Test
    void delegatesDeletionAndReadUpdatesWithTheRequestedParticipants() {
        service.deleteUserChats(1L, 2L);
        service.markMessagesAsRead(2L, 1L);

        verify(repository).deleteChatsBothSides(1L, 2L);
        verify(repository).updateMessageStatusToRead(2L, 1L);
    }
}
