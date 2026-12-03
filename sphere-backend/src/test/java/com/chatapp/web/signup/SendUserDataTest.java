package com.chatapp.web.signup;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class SendUserDataTest {
    @Test
    void hashesThePasswordBeforeSavingTheUser() {
        var encoder = new PasswordConfig().passwordEncoder();
        var repository = mock(UserInfoRepo.class);
        var service = new SendUserData(repository, encoder);
        var user = new UserInfo();
        user.setPassword("signup-password");
        doAnswer(invocation -> {
            var saved = invocation.getArgument(0, UserInfo.class);
            assertThat(saved.getPassword()).isNotEqualTo("signup-password");
            assertThat(encoder.matches("signup-password", saved.getPassword())).isTrue();
            return saved;
        }).when(repository).save(user);

        service.saveUserInfo(user);

        verify(repository).save(user);
    }
}
