package com.dishly.config;

import java.time.Instant;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.socket.config.annotation.*;

@Configuration
@EnableScheduling
@EnableWebSocketMessageBroker
public class NotificationSocketConfig implements WebSocketMessageBrokerConfigurer, ChannelInterceptor {
	private final JwtDecoder decoder;
	private final JwtAuthenticationConverter converter;

	public NotificationSocketConfig(JwtDecoder decoder, JwtAuthenticationConverter converter) {
		this.decoder = decoder;
		this.converter = converter;
	}

	@Override
	public void registerStompEndpoints(StompEndpointRegistry registry) {
		registry.addEndpoint("/ws/notifications");
	}

	@Override
	public void configureMessageBroker(MessageBrokerRegistry registry) {
		registry.enableSimpleBroker("/queue");
	}

	@Override
	public void configureClientInboundChannel(ChannelRegistration registration) {
		registration.interceptors(this);
	}

	@Override
	public Message<?> preSend(Message<?> message, MessageChannel channel) {
		var headers = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
		if (headers == null) throw new AccessDeniedException("Missing STOMP headers");
		if (headers.getCommand() == null) return message;
		switch (headers.getCommand()) {
			case CONNECT, STOMP -> {
				String bearer = headers.getFirstNativeHeader("Authorization");
				if (bearer == null || !bearer.startsWith("Bearer ")) throw new AccessDeniedException("Missing token");
				var jwt = decoder.decode(bearer.substring(7));
				if (!"USER".equals(jwt.getClaimAsString("role")) && !"ADMIN".equals(jwt.getClaimAsString("role"))) {
					throw new AccessDeniedException("Invalid role");
				}
				headers.setUser(converter.convert(jwt));
				headers.removeNativeHeader("Authorization");
			}
			case SUBSCRIBE -> {
				if (!(headers.getUser() instanceof JwtAuthenticationToken user)
						|| user.getToken().getExpiresAt() == null || !user.getToken().getExpiresAt().isAfter(Instant.now())
						|| !"/user/queue/notifications".equals(headers.getDestination())) {
					throw new AccessDeniedException("Invalid subscription");
				}
			}
			case DISCONNECT, UNSUBSCRIBE -> {}
			default -> throw new AccessDeniedException("Read-only channel");
		}
		return message;
	}
}
