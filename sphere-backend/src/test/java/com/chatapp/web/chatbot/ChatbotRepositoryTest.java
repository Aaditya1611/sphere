package com.chatapp.web.chatbot;

import com.chatapp.web.signup.UserInfo;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;

@DataJpaTest(showSql = false)
@ActiveProfiles("test")
class ChatbotRepositoryTest {
    @Autowired
    private ChatbotRepository repository;

    @Autowired
    private TestEntityManager entities;

    @Test
    void scopesRequestsAndPaginatedHistoryToTheUser() {
        var first = entities.persistAndFlush(new UserInfo());
        var second = entities.persistAndFlush(new UserInfo());
        var request = UUID.randomUUID();
        repository.saveAllAndFlush(List.of(
                new ChatbotMessage(first, request, "user", "Hello"),
                new ChatbotMessage(first, request, "assistant", "Hi"),
                new ChatbotMessage(second, request, "user", "Other conversation")));
        entities.clear();

        var messages = repository.findByUserIdAndRequestIdOrderByIdAsc(first.getId(), request);
        assertThat(messages).extracting(ChatbotMessage::getRole, ChatbotMessage::getContent)
                .containsExactly(tuple("user", "Hello"), tuple("assistant", "Hi"));
        assertThat(messages).allSatisfy(message -> {
            assertThat(message.getRequestId()).isEqualTo(request);
            assertThat(message.getTimestamp()).isNotNull();
        });

        var latest = repository.history(first.getId(), Long.MAX_VALUE, PageRequest.of(0, 1));
        assertThat(latest).extracting(ChatbotMessage::getId).containsExactly(messages.getLast().getId());
        assertThat(repository.history(first.getId(), latest.getFirst().getId(), PageRequest.of(0, 10)))
                .extracting(ChatbotMessage::getContent).containsExactly("Hello");
    }
}
