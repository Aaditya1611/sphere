package com.chatapp.web.signup;

public class SearchFriendDTO {
    
    private Long id;
    public Long getId() {
        return id;
    }
    public String getUsername() {
        return username;
    }
    public void setId(Long id) {
        this.id = id;
    }
    public void setUsername(String username) {
        this.username = username;
    }
    private String username;
    public SearchFriendDTO(Long id, String username) {
        this.id = id;
        this.username = username;
    }
}
