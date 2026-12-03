package com.chatapp.web.chatbot;

import com.chatapp.web.signup.UserInfo;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Service
public class ChatbotService {
    private final ChatbotRepository repository;
    private final GeminiClient gemini;
    private final EntityManager entityManager;

    public ChatbotService(ChatbotRepository repository, GeminiClient gemini, EntityManager entityManager) {
        this.repository = repository;
        this.gemini = gemini;
        this.entityManager = entityManager;
    }

    public record Message(Long id, UUID requestId, String role, String content, Instant timestamp) {
        static Message from(ChatbotMessage m) {
            return new Message(m.getId(), m.getRequestId(), m.getRole(), m.getContent(), m.getTimestamp());
        }
    }
    public record History(List<Message> messages, boolean hasMore, boolean configured) {}

    @Transactional(readOnly = true)
    public History history(Long userId, Long before) {
        var rows = new ArrayList<>(repository.history(userId, before == null ? Long.MAX_VALUE : before, PageRequest.of(0, 51)));
        boolean hasMore = rows.size() > 50;
        if (hasMore) rows.removeLast();
        Collections.reverse(rows);
        return new History(rows.stream().map(Message::from).toList(), hasMore, gemini.configured());
    }

    @Transactional(timeout = 65)
    public List<Message> send(Long userId, UUID requestId, String content) {
        if (requestId == null || content == null || content.isBlank() || content.length() > 4000)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a message between 1 and 4000 characters and a request ID.");
        // Transaction-scoped PostgreSQL lock: serialize this user's bot turns across tabs/servers.
        // A separate namespace leaves existing friend messaging and user rows untouched.
        boolean locked = Boolean.TRUE.equals(entityManager.createNativeQuery(
                "select pg_try_advisory_xact_lock(hashtextextended(concat('sphere-chatbot:', cast(:userId as text)), 0))")
                .setParameter("userId", userId).getSingleResult());
        if (!locked) throw new ResponseStatusException(HttpStatus.CONFLICT, "A reply is already being generated. Please wait.");
        var existing = repository.findByUserIdAndRequestIdOrderByIdAsc(userId, requestId);
        if (!existing.isEmpty()) {
            if (!existing.getFirst().getContent().equals(content.strip()))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "This request ID was already used for a different message.");
            return existing.stream().map(Message::from).toList();
        }
        var context = new ArrayList<>(repository.history(userId, Long.MAX_VALUE, PageRequest.of(0, 20)));
        if (!context.isEmpty() && context.getFirst().getTimestamp().isAfter(Instant.now().minusSeconds(2)))
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Please wait a moment before sending another message.");
        Collections.reverse(context);
        String answer = gemini.reply(context, content.strip());
        UserInfo user = entityManager.getReference(UserInfo.class, userId);
        // Commit both sides together; failed requests leave the user's draft available to retry.
        return repository.saveAllAndFlush(List.of(
                new ChatbotMessage(user, requestId, "user", content.strip()),
                new ChatbotMessage(user, requestId, "assistant", answer)))
                .stream().map(Message::from).toList();
    }
}
