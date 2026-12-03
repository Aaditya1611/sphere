package com.chatapp.web.chatbot;

import com.chatapp.web.login.UserDetailsImplementation;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/chatbot")
public class ChatbotController {
    private final ChatbotService service;
    public ChatbotController(ChatbotService service) { this.service = service; }
    public record SendRequest(UUID requestId, String content) {}

    @GetMapping("/messages")
    public ChatbotService.History history(@AuthenticationPrincipal UserDetailsImplementation user,
                                         @RequestParam(required = false) Long before) {
        return service.history(user.getId(), before);
    }

    @PostMapping("/messages")
    public List<ChatbotService.Message> send(@AuthenticationPrincipal UserDetailsImplementation user,
                                            @RequestBody SendRequest request) {
        return service.send(user.getId(), request.requestId(), request.content());
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> handle(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode()).body(Map.of("message", exception.getReason()));
    }
}
