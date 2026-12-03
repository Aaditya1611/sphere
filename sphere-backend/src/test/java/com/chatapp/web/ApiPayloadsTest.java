package com.chatapp.web;

import com.chatapp.web.friends.BlockedFriendDTO;
import com.chatapp.web.friends.FriendDTO;
import com.chatapp.web.login.LoggedinUserDetails;
import com.chatapp.web.message.ChatInfo;
import com.chatapp.web.message.MessageStatus;
import com.chatapp.web.message.ReadReceiptRequestDTO;
import com.chatapp.web.message.media.MediaType;
import com.chatapp.web.signup.UserInfoDTO;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ApiPayloadsTest {
    private final JsonMapper json = JsonMapper.builder().findAndAddModules()
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS).build();

    @Test
    void friendPayloadKeepsThePreviewAndProfileFields() throws Exception {
        assertJsonRoundTrip(FriendDTO.class, """
                {"id":2,"firstname":"Ada","lastname":"Lovelace","bio":"Hello","email":"ada@example.com",
                 "profilepicUrl":"/avatar.png","publicKey":"public-key","lastMessage":"Photo",
                 "lastMsgTime":"2025-01-01T12:00:00","lastMessageSenderId":1,"status":"READ"}
                """);
    }

    @Test
    void blockedFriendPayloadKeepsItsSummaryFields() throws Exception {
        assertJsonRoundTrip(BlockedFriendDTO.class, """
                {"id":2,"firstname":"Ada","lastname":"Lovelace","email":"ada@example.com"}
                """);
    }

    @Test
    void loggedInProfilePayloadKeepsItsPublicFields() throws Exception {
        assertJsonRoundTrip(LoggedinUserDetails.class, """
                {"id":2,"username":"ada","firstname":"Ada","lastname":"Lovelace","email":"ada@example.com",
                 "bio":"Hello","profilepicUrl":"/avatar.png"}
                """);
    }

    @Test
    void userUpdatePayloadKeepsTheUserIdAndPublicKey() throws Exception {
        assertJsonRoundTrip(UserInfoDTO.class, """
                {"userId":2,"bio":"Hello","firstname":"Ada","lastname":"Lovelace","publicKey":"public-key"}
                """);
    }

    @Test
    void chatPayloadDefaultsToSentTextAndAcceptsExplicitMediaAndStatus() throws Exception {
        var defaults = json.readValue("{\"content\":\"Hello\"}", ChatInfo.class);
        assertThat(defaults.getType()).isEqualTo(MediaType.TEXT);
        assertThat(defaults.getStatus()).isEqualTo(MessageStatus.SENT);

        assertJsonRoundTrip(ChatInfo.class, """
                {"id":7,"senderId":1,"recipientId":2,"senderName":"Sender","recipientName":"Recipient",
                 "timestamp":"2025-01-01T12:00:00","content":null,"mediaUrl":"/clip.mp4","type":"VIDEO","status":"READ"}
                """);
    }

    @Test
    void readReceiptSerializesSenderAndRecipientSeparately() throws Exception {
        var receipt = new ReadReceiptRequestDTO(2L, 1L);
        receipt.setSenderId(3L);
        receipt.setRecipientId(4L);

        assertThat(json.readTree(json.writeValueAsString(receipt)))
                .isEqualTo(json.readTree("{\"senderId\":3,\"recipientId\":4}"));
    }

    private void assertJsonRoundTrip(Class<?> type, String payload) throws Exception {
        var parsed = json.readValue(payload, type);
        assertThat(json.readTree(json.writeValueAsString(parsed))).isEqualTo(json.readTree(payload));
    }
}
