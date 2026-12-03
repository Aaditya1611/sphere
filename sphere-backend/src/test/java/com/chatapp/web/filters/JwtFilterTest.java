package com.chatapp.web.filters;

import com.chatapp.web.login.JWTService;
import com.chatapp.web.login.MyUserDetailsService;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.context.ApplicationContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class JwtFilterTest {
    private final ApplicationContext context = mock(ApplicationContext.class);
    private final JWTService tokens = mock(JWTService.class);
    private final MyUserDetailsService users = mock(MyUserDetailsService.class);
    private final FilterChain chain = mock(FilterChain.class);
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final JwtFilter filter = new JwtFilter(context, tokens);
    private final UserDetails principal = User.withUsername("ada").password("unused").authorities("USER").build();

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @ParameterizedTest
    @CsvSource({"/profile/7,Bearer token,", "/socket,,websocket", "/ws/info,,"})
    void authenticatesSupportedTokenLocations(String path, String authorization, String upgrade) throws Exception {
        var request = new MockHttpServletRequest("GET", path);
        if (authorization != null) {
            request.addHeader("Authorization", authorization);
        } else {
            request.addParameter("token", "token");
        }
        if (upgrade != null) {
            request.addHeader("Upgrade", upgrade);
        }
        stubUser();
        when(tokens.validateToken("token", principal)).thenReturn(true);

        filter.doFilter(request, response, chain);

        var authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication.isAuthenticated()).isTrue();
        assertThat(authentication.getPrincipal()).isSameAs(principal);
        assertThat(authentication.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("USER");
        verify(chain).doFilter(request, response);
    }

    @Test
    void continuesWithoutAuthenticatingWhenARequestHasNoBearerToken() throws Exception {
        var request = new MockHttpServletRequest("GET", "/profile/7");
        request.addHeader("Authorization", "Basic example");

        filter.doFilter(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(tokens, users, context);
        verify(chain).doFilter(request, response);
    }

    @Test
    void continuesWithoutAuthenticatingWhenTheTokenCannotBeParsed() throws Exception {
        var request = bearerRequest();
        when(tokens.extractUsername("token")).thenThrow(new IllegalArgumentException("Invalid token"));

        filter.doFilter(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(users, context);
        verify(chain).doFilter(request, response);
    }

    @Test
    void leavesTheContextEmptyWhenTokenValidationFails() throws Exception {
        var request = bearerRequest();
        stubUser();

        filter.doFilter(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(tokens).validateToken("token", principal);
        verify(chain).doFilter(request, response);
    }

    @Test
    void preservesPriorAuthentication() throws Exception {
        var request = bearerRequest();
        var previous = UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(previous);
        when(tokens.extractUsername("token")).thenReturn("ada");

        filter.doFilter(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isSameAs(previous);
        verifyNoInteractions(users, context);
        verify(chain).doFilter(request, response);
    }

    private MockHttpServletRequest bearerRequest() {
        var request = new MockHttpServletRequest("GET", "/profile/7");
        request.addHeader("Authorization", "Bearer token");
        return request;
    }

    private void stubUser() {
        when(tokens.extractUsername("token")).thenReturn("ada");
        when(context.getBean(MyUserDetailsService.class)).thenReturn(users);
        when(users.loadUserByUsername("ada")).thenReturn(principal);
    }
}
