package com.chatapp.web;

import com.chatapp.web.friends.Friends;
import com.chatapp.web.friends.FriendsRepository;
import com.chatapp.web.message.ChatInfo;
import com.chatapp.web.message.ChatRepository;
import com.chatapp.web.message.MessageStatus;
import com.chatapp.web.message.media.MediaType;
import com.chatapp.web.signup.SearchFriendDTO;
import com.chatapp.web.signup.UserInfo;
import com.chatapp.web.signup.UserInfoRepo;
import com.chatapp.web.signup.otp.OtpEntity;
import com.chatapp.web.signup.otp.OtpRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;

@DataJpaTest(showSql = false)
@ActiveProfiles("test")
class BackendRepositoriesTest {
    private static final LocalDateTime TIMESTAMP = LocalDateTime.of(2025, 1, 1, 12, 0);

    @Autowired
    private UserInfoRepo users;

    @Autowired
    private FriendsRepository friends;

    @Autowired
    private ChatRepository chats;

    @Autowired
    private OtpRepository codes;

    @Autowired
    private TestEntityManager entities;

    @Test
    void userLookupsAndProfileUpdatesPersistTheExpectedFields() {
        var user = new UserInfo();
        user.setUsername("ada");
        user.setEmail("ada@example.com");
        user.setPublicKey("public");
        user.setPrivateKey("encrypted");
        var id = users.saveAndFlush(user).getId();
        entities.clear();

        assertThat(users.findByUsername("ada").getId()).isEqualTo(id);
        assertThat(users.findByEmail("ada@example.com").getId()).isEqualTo(id);
        assertThat(users.findAllById(id)).extracting(UserInfo::getId).containsExactly(id);
        assertThat(users.findFriendSummaryByEmail("ada@example.com"))
                .extracting(SearchFriendDTO::getId, SearchFriendDTO::getUsername)
                .containsExactly(id, "ada");
        assertThat(users.findFriendSummaryByEmail("missing@example.com")).isNull();

        users.updateName(id, "Ada", "Lovelace");
        users.updateBio(id, "Profile bio");
        users.updateProfilePicUrl(id, "/avatar.png");
        users.markUserAsDeleted(id);
        entities.clear();

        var updated = users.findById(id).orElseThrow();
        assertThat(updated.getFirstname()).isEqualTo("Ada");
        assertThat(updated.getLastname()).isEqualTo("Lovelace");
        assertThat(updated.getBio()).isEqualTo("Profile bio");
        assertThat(updated.getProfilepicUrl()).isEqualTo("/avatar.png");
        assertThat(updated.getDeletedAt()).isNotNull();
        assertThat(updated.getPublicKey()).isEqualTo("public");
        assertThat(updated.getPrivateKey()).isEqualTo("encrypted");
    }

    @Test
    void friendshipQueriesAndUnblockingAreScopedToTheRequestedIds() {
        var friendship = relationship(1L, 2L, null);
        var block = relationship(1L, null, 3L);
        var otherBlock = relationship(4L, null, 3L);
        entities.clear();

        assertThat(friends.findByUserId(1L)).extracting(Friends::getId)
                .containsExactlyInAnyOrder(friendship.getId(), block.getId());
        assertThat(friends.findByUserIdAndFriend(1L, 2L)).get()
                .extracting(Friends::getId).isEqualTo(friendship.getId());
        assertThat(friends.findByFriend(2L)).extracting(Friends::getId).containsExactly(friendship.getId());
        assertThat(friends.findByBlockedUser(3L)).extracting(Friends::getId)
                .containsExactlyInAnyOrder(block.getId(), otherBlock.getId());
        assertThat(friends.findByFriendOrBlockedUser(2L, 99L)).get()
                .extracting(Friends::getId).isEqualTo(friendship.getId());
        assertThat(friends.existsByUserIdAndFriend(1L, 2L)).isTrue();
        assertThat(friends.existsByUserIdAndFriend(4L, 2L)).isFalse();
        assertThat(friends.findByUserIdAndBlockedUserNotNull(1L)).extracting(Friends::getId)
                .containsExactly(block.getId());

        friends.deleteByUserIdAndBlockedUser(1L, 3L);
        friends.flush();
        entities.clear();
        assertThat(friends.existsByUserIdAndBlockedUser(1L, 3L)).isFalse();
        assertThat(friends.existsByUserIdAndBlockedUser(4L, 3L)).isTrue();
    }

    @Test
    void retrievesBothDirectionsInOrderAndExcludesOtherConversations() {
        var first = chat(1L, 2L, "Hello", TIMESTAMP);
        var second = chat(2L, 1L, "Reply", TIMESTAMP.plusSeconds(1));
        chat(1L, 3L, "Unrelated", TIMESTAMP.plusSeconds(2));
        entities.clear();
        var page = PageRequest.of(0, 1, Sort.by("timestamp").descending());

        var results = chats.findConversationHistory(1L, 2L, page);

        assertThat(results.getTotalElements()).isEqualTo(2);
        assertThat(results.getContent()).extracting(ChatInfo::getId).containsExactly(second.getId());
        assertThat(chats.findConversationHistory(1L, 2L, page.next()).getContent())
                .extracting(ChatInfo::getId).containsExactly(first.getId());
        var stored = chats.findById(first.getId()).orElseThrow();
        assertThat(stored.getSenderName()).isEqualTo("Sender");
        assertThat(stored.getRecipientName()).isEqualTo("Recipient");
        assertThat(stored.getMediaUrl()).isEqualTo("/uploadMediaFiles/file.png");
        assertThat(stored.getType()).isEqualTo(MediaType.IMAGE);
    }

    @Test
    void marksOneDirectionReadAndDeletesOnlyTheRequestedConversation() {
        var sent = chat(1L, 2L, "Hello", TIMESTAMP);
        var reply = chat(2L, 1L, "Reply", TIMESTAMP.plusSeconds(1));
        var other = chat(1L, 3L, "Unrelated", TIMESTAMP.plusSeconds(2));
        entities.clear();

        chats.updateMessageStatusToRead(1L, 2L);
        entities.clear();
        assertThat(chats.findAllById(List.of(sent.getId(), reply.getId(), other.getId())))
                .extracting(ChatInfo::getId, ChatInfo::getStatus)
                .containsExactlyInAnyOrder(tuple(sent.getId(), MessageStatus.READ), tuple(reply.getId(), MessageStatus.SENT),
                        tuple(other.getId(), MessageStatus.SENT));

        chats.deleteChatsBothSides(1L, 2L);
        entities.clear();
        assertThat(chats.findAll()).extracting(ChatInfo::getId).containsExactly(other.getId());
    }

    @Test
    void otpLookupRoundTripsThePersistedCodeAndCanDeleteIt() {
        var code = new OtpEntity();
        code.setEmail("ada@example.com");
        code.setOtp("123456");
        code.setExpiryTime(TIMESTAMP);
        code.setAttempts(2);
        codes.saveAndFlush(code);
        entities.clear();

        var stored = codes.findByEmail("ada@example.com").orElseThrow();
        assertThat(stored.getId()).isPositive();
        assertThat(stored.getOtp()).isEqualTo("123456");
        assertThat(stored.getExpiryTime()).isEqualTo(TIMESTAMP);
        assertThat(stored.getAttempts()).isEqualTo(2);
        assertThat(codes.findByEmail("missing@example.com")).isEmpty();

        codes.delete(stored);
        assertThat(codes.findByEmail("ada@example.com")).isEmpty();
    }

    private Friends relationship(Long userId, Long friendId, Long blockedId) {
        var relationship = new Friends();
        relationship.setUserId(userId);
        relationship.setFriend(friendId);
        relationship.setBlockedUser(blockedId);
        return friends.saveAndFlush(relationship);
    }

    private ChatInfo chat(long senderId, long recipientId, String content, LocalDateTime timestamp) {
        var chat = new ChatInfo();
        chat.setSenderId(senderId);
        chat.setSenderName("Sender");
        chat.setRecipientId(recipientId);
        chat.setRecipientName("Recipient");
        chat.setContent(content);
        chat.setTimestamp(timestamp);
        chat.setMediaUrl("/uploadMediaFiles/file.png");
        chat.setType(MediaType.IMAGE);
        return chats.saveAndFlush(chat);
    }
}
