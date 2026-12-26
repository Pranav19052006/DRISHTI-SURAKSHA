package com.drishtisuraksha.backend.security;

import com.drishtisuraksha.backend.entity.User;
import com.drishtisuraksha.backend.enums.AccountStatus;
import com.drishtisuraksha.backend.enums.UserRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class JwtAndSecurityUnitTest {

    private static final String TEST_SECRET = "DrishtiSurakshaTestSecretKeyAtLeast32BytesLong!";

    @Test
    void jwtTokenGenerationAndValidationWorks() {
        JwtService jwtService = new JwtService(TEST_SECRET, 900);
        User user = new User();
        user.setId(1L);
        user.setFullName("Demo Operator");
        user.setEmail("operator@drishtisuraksha.local");
        user.setPasswordHash("$2a$10$dummy");
        user.setRole(UserRole.OPERATOR);
        user.setAccountStatus(AccountStatus.ACTIVE);

        CustomUserDetails details = new CustomUserDetails(user);
        String token = jwtService.generateToken(details);

        assertNotNull(token);
        Claims claims = jwtService.parseAndValidateClaims(token);
        assertEquals("operator@drishtisuraksha.local", jwtService.extractEmail(claims));
        assertNotNull(jwtService.extractTokenId(claims));
        assertTrue(jwtService.extractExpiration(claims).isAfter(Instant.now()));
    }

    @Test
    void malformedOrTamperedTokenIsRejected() {
        JwtService jwtService = new JwtService(TEST_SECRET, 900);
        assertThrows(JwtException.class, () -> jwtService.parseAndValidateClaims("invalid.jwt.token"));
    }

    @Test
    void tokenRevocationMarksTokenAsRevokedUntilExpiry() {
        TokenRevocationService revocationService = new TokenRevocationService();
        String jti = "test-jti-123";
        revocationService.revokeToken(jti, Instant.now().plusSeconds(300));
        assertTrue(revocationService.isRevoked(jti));
        assertFalse(revocationService.isRevoked("other-jti"));
    }

    @Test
    void bcryptPasswordHashingMatchesRawPassword() {
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String hash = encoder.encode("StrongPass123");
        assertNotEquals("StrongPass123", hash);
        assertTrue(encoder.matches("StrongPass123", hash));
        assertFalse(encoder.matches("WrongPass123", hash));
    }

    @Test
    void loginRateLimiterBlocksAfterFiveFailuresAndResets() {
        LoginRateLimiter limiter = new LoginRateLimiter();
        String email = "test@demo.local";
        for (int i = 0; i < 5; i++) {
            assertFalse(limiter.isBlocked(email));
            limiter.recordFailure(email);
        }
        assertTrue(limiter.isBlocked(email));
        limiter.reset(email);
        assertFalse(limiter.isBlocked(email));
    }
}
