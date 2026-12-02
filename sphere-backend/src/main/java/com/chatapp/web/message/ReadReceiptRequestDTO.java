package com.chatapp.web.message;

public class ReadReceiptRequestDTO {

    private Long senderId;
    private Long recipientId;

    public ReadReceiptRequestDTO(Long recipientId, Long senderId) {
        this.recipientId = recipientId;
        this.senderId = senderId;
    }

    public Long getSenderId() {
        return senderId;
    }

    public void setSenderId(Long senderId) {
        this.senderId = senderId;
    }

    public Long getRecipientId() {
        return recipientId;
    }

    public void setRecipientId(Long recipientId) {
        this.recipientId = recipientId;
    }
}
