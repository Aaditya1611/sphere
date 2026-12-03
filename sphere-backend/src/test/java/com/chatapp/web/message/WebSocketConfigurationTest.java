package com.chatapp.web.message;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.StompWebSocketEndpointRegistration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WebSocketConfigurationTest {
    private final WebSocketConfiguration config = new WebSocketConfiguration();

    @Test
    void configuresTheSockJsHandshakeAndMessagingDestinations() {
        var endpoints = mock(StompEndpointRegistry.class);
        var endpoint = mock(StompWebSocketEndpointRegistration.class);
        var broker = mock(MessageBrokerRegistry.class);
        when(endpoints.addEndpoint("/ws")).thenReturn(endpoint);
        when(endpoint.setAllowedOrigins("http://localhost:5173")).thenReturn(endpoint);

        config.registerStompEndpoints(endpoints);
        config.configureMessageBroker(broker);

        verify(endpoint).setAllowedOrigins("http://localhost:5173");
        verify(endpoint).withSockJS();
        verify(broker).setApplicationDestinationPrefixes("/app");
        verify(broker).enableSimpleBroker("/topic", "/queue");
        verify(broker).setUserDestinationPrefix("/user");
    }

    @Test
    void connectMapsTheSessionAndLeavesOtherFramesAndMissingHeadersAlone() {
        var registration = mock(ChannelRegistration.class);
        var interceptor = ArgumentCaptor.forClass(ChannelInterceptor.class);
        config.configureClientInboundChannel(registration);
        verify(registration).interceptors(interceptor.capture());
        var channel = mock(MessageChannel.class);

        var connect = StompHeaderAccessor.create(StompCommand.CONNECT);
        connect.setNativeHeader("userId", "7");
        connect.setLeaveMutable(true);
        var frame = MessageBuilder.createMessage(new byte[0], connect.getMessageHeaders());

        assertThat(interceptor.getValue().preSend(frame, channel)).isSameAs(frame);
        assertThat(connect.getUser().getName()).isEqualTo("7");

        var connectWithoutUser = StompHeaderAccessor.create(StompCommand.CONNECT);
        interceptor.getValue().preSend(
                MessageBuilder.createMessage(new byte[0], connectWithoutUser.getMessageHeaders()), channel);
        assertThat(connectWithoutUser.getUser()).isNull();

        var send = StompHeaderAccessor.create(StompCommand.SEND);
        send.setUser(() -> "7");
        interceptor.getValue().preSend(MessageBuilder.createMessage(new byte[0], send.getMessageHeaders()), channel);
        assertThat(send.getUser().getName()).isEqualTo("7");
    }
}
