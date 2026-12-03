package com.chatapp.web.message;

import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ChatControllerTest {
    private final ChatService service = mock(ChatService.class);
    private final SimpMessageSendingOperations broker = mock(SimpMessageSendingOperations.class);
    private final ChatController controller = new ChatController(broker, service);

    @Test
    void savesAndPublishesAPrivateMessageToItsRecipient() {
        var message = new ChatInfo();
        message.setSenderId(1L);
        message.setRecipientId(2L);
        message.setContent("Hello");

        assertThat(controller.sendPrivateMessage(message)).isSameAs(message);

        var order = inOrder(service, broker);
        order.verify(service).saveChats(message);
        order.verify(broker).convertAndSendToUser("2", "/queue/PrivateMessage", message);
    }

    @Test
    void updatesTheReadStatusAndPublishesTheReceipt() {
        var receipt = new ReadReceiptRequestDTO(2L, 1L);

        controller.markMessagesAsRead(receipt);

        var order = inOrder(service, broker);
        order.verify(service).markMessagesAsRead(2L, 1L);
        order.verify(broker).convertAndSendToUser("2", "/queue/MessageStatus", receipt);
    }

    @Test
    void deletesHistoryForTheTwoParticipantsInTheRequest() throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new ChatHistoryController(service)).build();

        mvc.perform(post("/user/chats/delete").contentType("application/json")
                        .content("""
                                {"senderId":1,"recipientId":2}
                                """))
                .andExpect(status().isOk())
                .andExpect(content().string("Chats deleted successfully"));

        verify(service).deleteUserChats(1L, 2L);
    }
}
