package com.chatapp.web.friends;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class FriendControllerTest {
    private static final String FRIEND = "{\"userId\":1,\"friend\":2}";
    private static final String BLOCKED = "{\"userId\":1,\"blockedUser\":2}";
    private final FriendService service = mock(FriendService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new FriendController(service)).build();

    @Test
    void listsBlockedUsers() throws Exception {
        when(service.getAllBlockedUsers(1L)).thenReturn(List.of(
                new BlockedFriendDTO(2L, "Ada", "Lovelace", "ada@example.com")));

        mvc.perform(get("/getBlockedUsers/{userId}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(2))
                .andExpect(jsonPath("$[0].email").value("ada@example.com"));
    }

    @Test
    void addsAFriendAndReportsAConflictOnRejection() throws Exception {
        when(service.addFriend(1L, 2L)).thenReturn(true, false);

        mvc.perform(post("/addFriend").contentType(MediaType.APPLICATION_JSON).content(FRIEND))
                .andExpect(status().isOk()).andExpect(content().string("Friend added successfully"));
        mvc.perform(post("/addFriend").contentType(MediaType.APPLICATION_JSON).content(FRIEND))
                .andExpect(status().isConflict()).andExpect(content().string("Friend already added or blocked"));
    }

    @Test
    void blocksAndUnblocksAUserAndReportsAConflictOnRejection() throws Exception {
        when(service.blockUser(1L, 2L)).thenReturn(true, false);

        mvc.perform(post("/blockUser").contentType(MediaType.APPLICATION_JSON).content(BLOCKED))
                .andExpect(status().isOk()).andExpect(content().string("User Blocked"));
        mvc.perform(post("/blockUser").contentType(MediaType.APPLICATION_JSON).content(BLOCKED))
                .andExpect(status().isConflict());
        mvc.perform(post("/unblockUser").contentType(MediaType.APPLICATION_JSON).content(BLOCKED))
                .andExpect(status().isOk()).andExpect(content().string("User removed from blocklist"));

        verify(service).unBlockUser(1L, 2L);
    }
}
