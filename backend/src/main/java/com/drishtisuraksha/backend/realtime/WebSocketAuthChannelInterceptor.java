package com.drishtisuraksha.backend.realtime;

import com.drishtisuraksha.backend.security.CustomUserDetails;
import com.drishtisuraksha.backend.security.CustomUserDetailsService;
import com.drishtisuraksha.backend.security.JwtService;
import com.drishtisuraksha.backend.security.TokenRevocationService;
import io.jsonwebtoken.Claims;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Authenticates STOMP CONNECT frames using the JWT Bearer token.
 */
@Component
public class WebSocketAuthChannelInterceptor implements ChannelInterceptor {

    private final JwtService jwtService;
    private final TokenRevocationService revocationService;
    private final CustomUserDetailsService userDetailsService;

    public WebSocketAuthChannelInterceptor(
            JwtService jwtService,
            TokenRevocationService revocationService,
            CustomUserDetailsService userDetailsService
    ) {
        this.jwtService = jwtService;
        this.revocationService = revocationService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            String authHeader = accessor.getFirstNativeHeader("Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                throw new AccessDeniedException("WebSocket connection requires a valid JWT Bearer token.");
            }
            String token = authHeader.substring(7).trim();
            Claims claims = jwtService.parseAndValidateClaims(token);
            if (revocationService.isRevoked(jwtService.extractTokenId(claims))) {
                throw new AccessDeniedException("JWT token has been revoked.");
            }
            CustomUserDetails userDetails = (CustomUserDetails) userDetailsService.loadUserByUsername(
                    jwtService.extractEmail(claims)
            );
            if (!userDetails.isEnabled() || !userDetails.isAccountNonLocked()) {
                throw new AccessDeniedException("User account is inactive or blocked.");
            }
            accessor.setUser(new UsernamePasswordAuthenticationToken(
                    userDetails, null, userDetails.getAuthorities()
            ));
        }
        return message;
    }
}
