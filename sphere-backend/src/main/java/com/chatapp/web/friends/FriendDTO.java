package com.chatapp.web.friends;

import java.time.LocalDateTime;

import com.chatapp.web.message.MessageStatus;

public class FriendDTO {

    private Long id;
    private String firstname;
    private String lastname;
    private String bio;
    private String email;
    private String profilepicUrl;
    private String publicKey;
    private String lastMessage;
    private LocalDateTime lastMsgTime;
    private Long lastMessageSenderId;
    private MessageStatus status;

    
    public FriendDTO() {
        
    }

    public FriendDTO(Long id, String firstname, String lastname, String bio, String email, String profilepicUrl,
            String publicKey, String lastMessage, LocalDateTime lastMsgTime, Long lastMessageSenderId,
            MessageStatus status) {
        this.id = id;
        this.firstname = firstname;
        this.lastname = lastname;
        this.bio = bio;
        this.email = email;
        this.profilepicUrl = profilepicUrl;
        this.publicKey = publicKey;
        this.lastMessage = lastMessage;
        this.lastMsgTime = lastMsgTime;
        this.lastMessageSenderId = lastMessageSenderId;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFirstname() {
        return firstname;
    }

    public void setFirstname(String firstname) {
        this.firstname = firstname;
    }

    public String getLastname() {
        return lastname;
    }

    public void setLastname(String lastname) {
        this.lastname = lastname;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getProfilepicUrl() {
        return profilepicUrl;
    }

    public void setProfilepicUrl(String profilepicUrl) {
        this.profilepicUrl = profilepicUrl;
    }

    public String getPublicKey() {
        return publicKey;
    }

    public void setPublicKey(String publicKey) {
        this.publicKey = publicKey;
    }

    public String getLastMessage() {
        return lastMessage;
    }

    public void setLastMessage(String lastMessage) {
        this.lastMessage = lastMessage;
    }

    public LocalDateTime getLastMsgTime() {
        return lastMsgTime;
    }

    public void setLastMsgTime(LocalDateTime lastMsgTime) {
        this.lastMsgTime = lastMsgTime;
    }

    public Long getLastMessageSenderId() {
        return lastMessageSenderId;
    }

    public void setLastMessageSenderId(Long lastMessageSenderId) {
        this.lastMessageSenderId = lastMessageSenderId;
    }

    public MessageStatus getStatus() {
        return status;
    }

    public void setStatus(MessageStatus status) {
        this.status = status;
    }
}
