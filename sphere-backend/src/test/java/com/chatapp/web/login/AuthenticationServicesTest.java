package com.chatapp.web.login;

import com.chatapp.web.signup.UserInfo;
import com.chatapp.web.signup.UserInfoRepo;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthenticationServicesTest {
    @Test
    void loadsTheSecurityPrincipalFromAUserRecord() {
        var repository = mock(UserInfoRepo.class);
        var service = new MyUserDetailsService(repository);
        var user = new UserInfo();
        user.setId(7L);
        user.setUsername("ada");
        user.setPassword("stored-password");
        when(repository.findByUsername("ada")).thenReturn(user);

        var principal = (UserDetailsImplementation) service.loadUserByUsername("ada");

        assertThat(principal.getId()).isEqualTo(7L);
        assertThat(principal.getUser()).isSameAs(user);
        assertThat(principal.getUsername()).isEqualTo("ada");
        assertThat(principal.getPassword()).isEqualTo("stored-password");
        assertThat(principal.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("USER");
        assertThatThrownBy(() -> service.loadUserByUsername("missing")).isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    void issuedTokensRoundTripAndMatchOnlyTheirSubject() {
        var service = new JWTService();
        var token = service.generateToken("ada");
        var matching = User.withUsername("ada").password("unused").authorities("USER").build();
        var different = User.withUsername("grace").password("unused").authorities("USER").build();

        assertThat(service.extractUsername(token)).isEqualTo("ada");
        assertThat(service.validateToken(token, matching)).isTrue();
        assertThat(service.validateToken(token, different)).isFalse();
        assertThatThrownBy(() -> service.extractUsername("malformed-token")).isInstanceOf(JwtException.class);
    }
}
