package com.chatapp.web.login;

import com.chatapp.web.friends.FriendService;
import com.chatapp.web.friends.Friends;
import com.chatapp.web.message.ChatInfo;
import com.chatapp.web.message.ChatService;
import com.chatapp.web.message.MessageStatus;
import com.chatapp.web.message.media.MediaType;
import com.chatapp.web.signup.UserInfo;
import com.chatapp.web.signup.UserInfoService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LoginControllerTest {
    private static final String CREDENTIALS = "{\"username\":\"ada\",\"password\":\"login-password\"}";
    private final AuthenticationManager authentication = mock(AuthenticationManager.class);
    private final ChatService chats = mock(ChatService.class);
    private final UserInfoService users = mock(UserInfoService.class);
    private final FriendService friends = mock(FriendService.class);
    private final JWTService tokens = mock(JWTService.class);
    private final LoginController controller = new LoginController(authentication, chats, users, friends, tokens);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(controller).build();

    @Test
    void returnsAProfileAndTokenForValidCredentials() throws Exception {
        var user = user(7L);
        user.setPrivateKey("encrypted-key");
        authenticateAs(user);
        when(tokens.generateToken("ada")).thenReturn("login-token");

        mvc.perform(post("/login").contentType("application/json").content(CREDENTIALS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.username").value("ada"))
                .andExpect(jsonPath("$.token").value("login-token"))
                .andExpect(jsonPath("$.publicKey").value("public-key"))
                .andExpect(jsonPath("$.encryptedPrivateKey").value("encrypted-key"))
                .andExpect(jsonPath("$.password").doesNotHaveJsonPath());

        verify(authentication).authenticate(argThat(input -> "ada".equals(input.getPrincipal())
                && "login-password".equals(input.getCredentials())));
    }

    @Test
    void rejectsInvalidCredentials() throws Exception {
        when(authentication.authenticate(any())).thenThrow(new BadCredentialsException("Authentication failed"));

        mvc.perform(post("/login").contentType("application/json").content(CREDENTIALS))
                .andExpect(status().isUnauthorized()).andExpect(content().string("Invalid username or password"));
        verify(tokens, never()).generateToken(any());
    }

    @Test
    void rejectsADeletedAccountWithoutIssuingAToken() throws Exception {
        var user = user(7L);
        user.setDeletedAt(LocalDateTime.of(2025, 1, 1, 12, 0));
        authenticateAs(user);

        mvc.perform(post("/login").contentType("application/json").content(CREDENTIALS))
                .andExpect(status().isForbidden()).andExpect(content().string("Account disabled/deleted"));
        verify(tokens, never()).generateToken(any());
    }

    @Test
    void returnsTheProfileAndReportsMissingUsers() throws Exception {
        when(users.getUserDetailsById(7L)).thenReturn(Optional.of(user(7L)));

        mvc.perform(get("/profile/{id}", 7L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.firstname").value("Ada"))
                .andExpect(jsonPath("$.lastname").value("Lovelace"))
                .andExpect(jsonPath("$.email").value("ada@example.com"))
                .andExpect(jsonPath("$.bio").value("Profile bio"))
                .andExpect(jsonPath("$.profilepicUrl").value("/avatar.png"));
        assertThatThrownBy(() -> controller.getLoggedInUserData(99L)).hasMessage("user not found");
    }

    @Test
    void summarizesTextImageAndVideoMessagesAndHandlesEmptyHistory() throws Exception {
        when(friends.getAllFriendsByUserId(1L)).thenReturn(List.of(
                friend(2L), friend(3L), friend(4L), friend(5L), new Friends()));
        when(users.getAllUserDetailsByIds(List.of(2L, 3L, 4L, 5L)))
                .thenReturn(List.of(user(2L), user(3L), user(4L), user(5L)));
        when(chats.findLastMessageHistory(1L, 2L)).thenReturn(List.of(chat(MediaType.TEXT, "Hello")));
        when(chats.findLastMessageHistory(1L, 3L)).thenReturn(List.of(chat(MediaType.IMAGE, "image data")));
        when(chats.findLastMessageHistory(1L, 4L)).thenReturn(List.of(chat(MediaType.VIDEO, "video data")));

        mvc.perform(get("/userFriends/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].lastMessage").value("Hello"))
                .andExpect(jsonPath("$[0].lastMessageSenderId").value(1))
                .andExpect(jsonPath("$[0].status").value("READ"))
                .andExpect(jsonPath("$[0].lastMsgTime").exists())
                .andExpect(jsonPath("$[0].publicKey").value("public-key"))
                .andExpect(jsonPath("$[1].lastMessage").value("Photo"))
                .andExpect(jsonPath("$[2].lastMessage").value("Video"))
                .andExpect(jsonPath("$[3].lastMessage").isEmpty());
    }

    @Test
    void returnsBlockedProfiles() throws Exception {
        var block = new Friends();
        block.setBlockedUser(7L);
        when(friends.getAllFriendsByUserId(1L)).thenReturn(List.of(block, new Friends()));
        when(users.getAllUserDetailsByIds(List.of(7L))).thenReturn(List.of(user(7L)));

        mvc.perform(get("/userBlockedFriends/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].email").value("ada@example.com"));
    }

    @Test
    void passesTheRequestedPageAndDefaultsToPageZero() throws Exception {
        when(chats.getUserChats(1L, 2L, 3)).thenReturn(List.of(chat(MediaType.TEXT, "Paged message")));

        mvc.perform(get("/userChats/{userId}/{friendId}", 1L, 2L).param("page", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].content").value("Paged message"));
        mvc.perform(get("/userChats/{userId}/{friendId}", 1L, 2L))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        verify(chats).getUserChats(1L, 2L, 0);
    }

    private void authenticateAs(UserInfo user) {
        var principal = new UserDetailsImplementation(user);
        when(authentication.authenticate(any())).thenReturn(
                UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()));
    }

    private UserInfo user(long id) {
        var user = new UserInfo();
        user.setId(id);
        user.setUsername("ada");
        user.setFirstname("Ada");
        user.setLastname("Lovelace");
        user.setEmail("ada@example.com");
        user.setBio("Profile bio");
        user.setProfilepicUrl("/avatar.png");
        user.setPublicKey("public-key");
        return user;
    }

    private Friends friend(long id) {
        var relationship = new Friends();
        relationship.setFriend(id);
        return relationship;
    }

    private ChatInfo chat(MediaType type, String content) {
        var chat = new ChatInfo();
        chat.setType(type);
        chat.setContent(content);
        chat.setSenderId(1L);
        chat.setTimestamp(LocalDateTime.of(2025, 1, 1, 12, 0));
        chat.setStatus(MessageStatus.READ);
        return chat;
    }
}
