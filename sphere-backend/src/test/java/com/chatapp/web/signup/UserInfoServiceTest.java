package com.chatapp.web.signup;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserInfoServiceTest {
    private final UserInfoRepo repository = mock(UserInfoRepo.class);
    private final UserInfoService service = new UserInfoService(repository);

    @Test
    void looksUpUsersByIdUsernameEmailAndIds() {
        var user = new UserInfo();
        var ids = List.of(3L);
        when(repository.findById(3L)).thenReturn(Optional.of(user));
        when(repository.findByUsername("ada")).thenReturn(user);
        when(repository.findByEmail("ada@example.com")).thenReturn(user);
        when(repository.findAllById(ids)).thenReturn(List.of(user));

        assertThat(service.getUserDetailsById(3L)).containsSame(user);
        assertThat(service.getUserDetailsById(99L)).isEmpty();
        assertThat(service.getUserDetailsByUsername("ada")).isSameAs(user);
        assertThat(service.getUserDetailsByEmail("ada@example.com")).isSameAs(user);
        assertThat(service.getAllUserDetailsByIds(ids)).containsExactly(user);
    }

    @Test
    void searchReturnsOnlyTheFriendSummaryOrNull() {
        var summary = new SearchFriendDTO(3L, "ada");
        when(repository.findFriendSummaryByEmail("ada@example.com")).thenReturn(summary);

        assertThat(service.searchFriend("ada@example.com"))
                .isNotSameAs(summary)
                .extracting(SearchFriendDTO::getId, SearchFriendDTO::getUsername)
                .containsExactly(3L, "ada");
        assertThat(service.searchFriend("missing@example.com")).isNull();
    }

    @Test
    void savesNewValuesAndUsesTargetedUpdatesForExistingProfiles() {
        var user = new UserInfo();
        user.setId(3L);
        user.setBio("New bio");
        service.addBio(user);
        verify(repository).save(user);

        var namedUser = new UserInfo();
        namedUser.setId(4L);
        namedUser.setFirstname("Ada");
        namedUser.setLastname("Lovelace");
        service.addName(namedUser);
        verify(repository).save(namedUser);

        service.updateBio(user);
        service.updateName(namedUser);
        service.updateProfilePic(3L, "/uploadProfilePic/avatar.png");
        verify(repository).updateBio(3L, "New bio");
        verify(repository).updateName(4L, "Ada", "Lovelace");
        verify(repository).updateProfilePicUrl(3L, "/uploadProfilePic/avatar.png");
    }

    @Test
    void marksAccountDataForDeletion() {
        service.markRelationsForDelete(3L);
        service.markChatsForDelete(3L);
        service.markUserForDelete(3L);

        verify(repository).markRelationsAsDeleted(3L);
        verify(repository).markChatsAsDeleted(3L);
        verify(repository).markUserAsDeleted(3L);
    }
}
