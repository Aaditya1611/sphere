package com.chatapp.web.signup;

import com.chatapp.web.login.JWTService;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserInfoControllerTest {
    private final SendUserData registration = mock(SendUserData.class);
    private final UserInfoService users = mock(UserInfoService.class);
    private final JWTService tokens = mock(JWTService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new UserInfoController(registration, users, tokens))
            .build();

    @Test
    void registersTheUserAndReturnsPublicProfileAndToken() throws Exception {
        var user = new UserInfo();
        user.setId(3L);
        user.setUsername("ada");
        user.setEmail("ada@example.com");
        user.setPassword("stored-password");
        when(users.getUserDetailsByUsername("ada")).thenReturn(user);
        when(tokens.generateToken("ada")).thenReturn("signup-token");

        mvc.perform(post("/signup").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"ada","email":"ada@example.com","password":"signup-password"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.email").value("ada@example.com"))
                .andExpect(jsonPath("$.token").value("signup-token"))
                .andExpect(jsonPath("$.password").doesNotHaveJsonPath());

        verify(registration).saveUserInfo(argThat(input -> "ada".equals(input.getUsername())
                && "ada@example.com".equals(input.getEmail()) && "signup-password".equals(input.getPassword())));
    }

    @Test
    void returnsTheFriendSummaryOrNotFound() throws Exception {
        when(users.searchFriend("ada@example.com")).thenReturn(new SearchFriendDTO(3L, "ada"));

        mvc.perform(get("/searchFriend/{email}", "ada@example.com"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"id":3,"username":"ada"}
                        """, JsonCompareMode.STRICT));
        mvc.perform(get("/searchFriend/{email}", "missing@example.com")).andExpect(status().isNotFound());
    }

    @Test
    void addsAnInitialBioThenUpdatesIt() throws Exception {
        var user = new UserInfo();
        when(users.getUserDetailsById(3L)).thenReturn(Optional.of(user));

        mvc.perform(post("/savebio").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userId":3,"bio":"Initial bio"}
                                """))
                .andExpect(status().isOk()).andExpect(content().string("bio added"));
        verify(users).addBio(argThat(saved -> "Initial bio".equals(saved.getBio())));

        mvc.perform(post("/savebio").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userId":3,"bio":"Updated bio"}
                                """))
                .andExpect(status().isOk()).andExpect(content().string("bio updated"));
        verify(users).updateBio(argThat(saved -> "Updated bio".equals(saved.getBio())));
    }

    @Test
    void savesTheNameAndProfilePicture() throws Exception {
        when(users.getUserDetailsById(3L)).thenReturn(Optional.of(new UserInfo()));

        mvc.perform(post("/savename").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userId":3,"firstname":"Ada","lastname":"Lovelace"}
                                """))
                .andExpect(status().isOk()).andExpect(content().string("Name saved successfully"));
        mvc.perform(post("/updateProfilePicUrl").param("id", "3").param("url", "/uploadProfilePic/avatar.png"))
                .andExpect(status().isOk());

        verify(users).updateName(argThat(saved -> "Ada".equals(saved.getFirstname())
                && "Lovelace".equals(saved.getLastname())));
        verify(users).updateProfilePic(3L, "/uploadProfilePic/avatar.png");
    }

    @Test
    void marksRelatedRecordsBeforeMarkingTheUserDeleted() throws Exception {
        mvc.perform(delete("/deleteaccount/{id}", 3L))
                .andExpect(status().isOk()).andExpect(content().string("User deleted successfully"));

        var order = inOrder(users);
        order.verify(users).markRelationsForDelete(3L);
        order.verify(users).markChatsForDelete(3L);
        order.verify(users).markUserForDelete(3L);
    }
}
