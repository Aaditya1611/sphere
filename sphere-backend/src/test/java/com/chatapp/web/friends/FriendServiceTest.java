package com.chatapp.web.friends;

import com.chatapp.web.signup.UserInfo;
import com.chatapp.web.signup.UserInfoRepo;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FriendServiceTest {
    private final UserInfoRepo users = mock(UserInfoRepo.class);
    private final FriendsRepository repository = mock(FriendsRepository.class);
    private final FriendService service = new FriendService(users, repository);

    @Test
    void listsFriendshipsAndMapsBlockedUserDetailsSeparately() {
        var friendship = new Friends();
        friendship.setFriend(2L);
        var blocked = new Friends();
        blocked.setBlockedUser(3L);
        var blockedUser = new UserInfo();
        blockedUser.setId(3L);
        blockedUser.setFirstname("Ada");
        blockedUser.setLastname("Lovelace");
        blockedUser.setEmail("ada@example.com");
        when(repository.findByUserId(1L)).thenReturn(List.of(friendship, blocked));
        when(repository.findByUserIdAndBlockedUserNotNull(1L)).thenReturn(List.of(blocked));
        when(users.findAllById(List.of(3L))).thenReturn(List.of(blockedUser));

        assertThat(service.getAllFriendsByUserId(1L)).containsExactly(friendship);
        assertThat(service.getAllBlockedUsers(1L)).singleElement()
                .extracting(BlockedFriendDTO::getId, BlockedFriendDTO::getFirstname,
                        BlockedFriendDTO::getLastname, BlockedFriendDTO::getEmail)
                .containsExactly(3L, "Ada", "Lovelace", "ada@example.com");
    }

    @Test
    void createsANewFriendship() {
        assertThat(service.addFriend(1L, 2L)).isTrue();

        verify(repository).save(argThat(row -> Long.valueOf(1).equals(row.getUserId())
                && Long.valueOf(2).equals(row.getFriend()) && row.getBlockedUser() == null));
    }

    @Test
    void rejectsDuplicateFriendshipsAndBlockedUsers() {
        when(repository.existsByUserIdAndFriend(1L, 2L)).thenReturn(true);
        when(repository.existsByUserIdAndBlockedUser(1L, 3L)).thenReturn(true);

        assertThat(service.addFriend(1L, 2L)).isFalse();
        assertThat(service.addFriend(1L, 3L)).isFalse();
        verify(repository, never()).save(any());
    }

    @Test
    void blockingAnExistingFriendReusesTheRelationship() {
        var friendship = new Friends();
        friendship.setId(10L);
        friendship.setFriend(2L);
        when(repository.findByUserIdAndFriend(1L, 2L)).thenReturn(Optional.of(friendship));

        assertThat(service.blockUser(1L, 2L)).isTrue();

        verify(repository).saveAndFlush(friendship);
        assertThat(friendship.getId()).isEqualTo(10L);
        assertThat(friendship.getFriend()).isNull();
        assertThat(friendship.getBlockedUser()).isEqualTo(2L);
    }

    @Test
    void createsANewBlockAndRejectsAnExistingOne() {
        when(repository.existsByUserIdAndBlockedUser(1L, 3L)).thenReturn(true);

        assertThat(service.blockUser(1L, 2L)).isTrue();
        assertThat(service.blockUser(1L, 3L)).isFalse();

        verify(repository).save(argThat(row -> Long.valueOf(1).equals(row.getUserId())
                && row.getFriend() == null && Long.valueOf(2).equals(row.getBlockedUser())));
        verify(repository, never()).findByUserIdAndFriend(1L, 3L);
    }

    @Test
    void unblockingRemovesTheSpecificRelationship() {
        service.unBlockUser(1L, 2L);

        verify(repository).deleteByUserIdAndBlockedUser(1L, 2L);
    }
}
