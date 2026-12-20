package com.praveen.social.config;

import com.praveen.social.security.JwtService;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.*;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.messaging.support.*;
import org.springframework.web.socket.config.annotation.*;

import java.security.Principal;

/**
 * STOMP over plain WebSocket at /ws.
 * - Client sends to /app/... (e.g. /app/chat.send)
 * - Server pushes to a specific user via /user/queue/... (private, per-user)
 * On CONNECT the client sends its JWT; we validate it and attach the username
 * as the Principal, which is how convertAndSendToUser finds the right session.
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {
    private final JwtService jwt;
    public WebSocketConfig(JwtService jwt) { this.jwt = jwt; }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws").setAllowedOriginPatterns("*");
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic", "/queue");
        registry.setApplicationDestinationPrefixes("/app");
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
                if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
                    String header = accessor.getFirstNativeHeader("Authorization");
                    String username = (header != null && header.startsWith("Bearer "))
                            ? jwt.validateAndGetUsername(header.substring(7)) : null;
                    if (username == null) throw new IllegalArgumentException("Invalid JWT on WebSocket CONNECT");
                    Principal principal = () -> username;
                    accessor.setUser(principal);
                }
                return message;
            }
        });
    }
}
