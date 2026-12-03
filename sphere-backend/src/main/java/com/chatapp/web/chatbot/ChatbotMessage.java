package com.chatapp.web.chatbot;

import com.chatapp.web.signup.UserInfo;
import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "chatbot_messages", indexes = @Index(name = "idx_chatbot_user_id", columnList = "user_id,id"),
        uniqueConstraints = @UniqueConstraint(name = "uq_chatbot_request_role", columnNames = {"user_id", "request_id", "role"}))
public class ChatbotMessage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private UserInfo user;
    @Column(name = "request_id", nullable = false)
    private UUID requestId;
    @Column(nullable = false, length = 16)
    private String role;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;
    @Column(nullable = false)
    private Instant timestamp;

    protected ChatbotMessage() {}
    ChatbotMessage(UserInfo user, UUID requestId, String role, String content) {
        this.user = user;
        this.requestId = requestId;
        this.role = role;
        this.content = content;
        this.timestamp = Instant.now();
    }
    public Long getId() { return id; }
    public UUID getRequestId() { return requestId; }
    public String getRole() { return role; }
    public String getContent() { return content; }
    public Instant getTimestamp() { return timestamp; }
}
