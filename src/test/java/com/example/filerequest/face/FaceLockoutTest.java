package com.example.filerequest.face;
import com.example.filerequest.config.AppUsersProperties;
import com.example.filerequest.config.FaceProperties;
import com.example.filerequest.dto.LoginResponse;
import com.example.filerequest.exception.UnauthorizedException;
import com.example.filerequest.repository.FaceDescriptorRepository;
import com.example.filerequest.service.AuthService;
import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class FaceLockoutTest {
    private static class MutableClock extends Clock {
        Instant now = Instant.parse("2025-01-01T10:00:00Z");
        public java.time.ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(java.time.ZoneId z) { return this; }
        public Instant instant() { return now; }
    }

    private final MutableClock clock = new MutableClock();
    private final FaceProperties props = new FaceProperties(true, null, null, null, null, 5, 15L, 1000, null, "");
    private final FaceLockoutService lockout = new FaceLockoutService(props, clock);
    private final FaceTokenService tokens = new FaceTokenService(props, clock);
    private final AuthService auth = new AuthService(new AppUsersProperties(
            List.of(new AppUsersProperties.User("admin", "secret")), 60L));
    private final FaceLoginService service = new FaceLoginService(props, mock(FaceDescriptorRepository.class), tokens,
            lockout, new FaceRateLimiter(props, clock), auth, ms -> { });

    private void wrongPassphrase(String token) {
        assertThrows(UnauthorizedException.class, () -> service.verifyPassphrase(token, "wrong", "1.1.1.1"));
    }

    @Test
    void locksAfterFiveFailuresNotBefore() {
        for (int i = 0; i < 4; i++) lockout.recordFailure("admin");
        assertFalse(lockout.isLocked("admin"));
        lockout.recordFailure("admin");
        assertTrue(lockout.isLocked("admin"));
    }

    @Test
    void unlocksAfterFifteenMinutes() {
        for (int i = 0; i < 5; i++) lockout.recordFailure("admin");
        clock.now = clock.now.plus(Duration.ofMinutes(14));
        assertTrue(lockout.isLocked("admin"));
        clock.now = clock.now.plus(Duration.ofMinutes(1));
        assertFalse(lockout.isLocked("admin"));
    }

    @Test
    void lockoutIsPerUser() {
        for (int i = 0; i < 5; i++) lockout.recordFailure("admin");
        assertFalse(lockout.isLocked("user"));
    }

    @Test
    void wrongPassphraseFiveTimesLocksEvenTheCorrectPassphrase() {
        String token = tokens.issue("admin");
        for (int i = 0; i < 5; i++) wrongPassphrase(token);
        assertTrue(lockout.isLocked("admin"));
        assertThrows(UnauthorizedException.class, () -> service.verifyPassphrase(token, "secret", "1.1.1.1"));
    }

    @Test
    void correctPassphraseIssuesSessionAndResetsCounter() {
        for (int i = 0; i < 4; i++) wrongPassphrase(tokens.issue("admin"));
        LoginResponse r = service.verifyPassphrase(tokens.issue("admin"), "secret", "1.1.1.1");
        assertTrue(r.success());
        assertEquals("admin", r.username());
        assertEquals("admin", auth.validateToken(r.token()));
        // The counter was reset, so four more failures do not lock.
        for (int i = 0; i < 4; i++) wrongPassphrase(tokens.issue("admin"));
        assertFalse(lockout.isLocked("admin"));
    }

    @Test
    void preAuthTokenWorksOnlyOnce() {
        String token = tokens.issue("admin");
        service.verifyPassphrase(token, "secret", "1.1.1.1");
        assertThrows(UnauthorizedException.class, () -> service.verifyPassphrase(token, "secret", "1.1.1.1"));
    }

    @Test
    void preAuthTokenIsNotASessionToken() {
        assertThrows(UnauthorizedException.class, () -> auth.validateToken(tokens.issue("admin")));
    }

    @Test
    void garbageTokenGivesTheSameGenericError() {
        UnauthorizedException e = assertThrows(UnauthorizedException.class,
                () -> service.verifyPassphrase("junk", "secret", "1.1.1.1"));
        assertEquals("Face login failed", e.getMessage());
    }
}
