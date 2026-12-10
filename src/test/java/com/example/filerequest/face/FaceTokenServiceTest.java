package com.example.filerequest.face;
import com.example.filerequest.config.FaceProperties;
import com.example.filerequest.exception.UnauthorizedException;
import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import static org.junit.jupiter.api.Assertions.*;

class FaceTokenServiceTest {
    private static class MutableClock extends Clock {
        Instant now = Instant.parse("2025-01-01T10:00:00Z");
        public java.time.ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(java.time.ZoneId z) { return this; }
        public Instant instant() { return now; }
    }

    private final MutableClock clock = new MutableClock();
    private final FaceProperties props = new FaceProperties(true, null, null, null, 120L, null, null, null, null, "");
    private final FaceTokenService service = new FaceTokenService(props, clock);

    @Test
    void issuedTokenParsesToItsUser() {
        FaceTokenService.Claims c = service.parse(service.issue("admin"));
        assertEquals("admin", c.username());
    }

    @Test
    void tokenCanBeConsumedOnlyOnce() {
        FaceTokenService.Claims c = service.parse(service.issue("admin"));
        assertTrue(service.consume(c));
        assertFalse(service.consume(c));
    }

    @Test
    void consumedTokenIsRejectedAfterwards() {
        String token = service.issue("admin");
        service.consume(service.parse(token));
        assertThrows(UnauthorizedException.class, () -> service.parse(token));
    }

    @Test
    void expiredTokenIsRejected() {
        String token = service.issue("admin");
        clock.now = clock.now.plus(Duration.ofSeconds(120));
        assertThrows(UnauthorizedException.class, () -> service.parse(token));
    }

    @Test
    void tokenIsValidJustBeforeExpiry() {
        String token = service.issue("admin");
        clock.now = clock.now.plus(Duration.ofSeconds(119));
        assertEquals("admin", service.parse(token).username());
    }

    @Test
    void eachTokenHasAUniqueJti() {
        assertNotEquals(service.parse(service.issue("admin")).jti(), service.parse(service.issue("admin")).jti());
    }

    @Test
    void tamperedPayloadIsRejected() {
        String[] p = service.issue("user").split("\\.");
        String forged = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(
                "{\"type\":\"face_preauth\",\"sub\":\"admin\",\"jti\":\"x\",\"exp\":9999999999}".getBytes());
        assertThrows(UnauthorizedException.class, () -> service.parse(p[0] + "." + forged + "." + p[2]));
    }

    @Test
    void tokenFromAnotherInstanceIsRejected() {
        FaceTokenService other = new FaceTokenService(props, clock);
        assertThrows(UnauthorizedException.class, () -> service.parse(other.issue("admin")));
    }

    @Test
    void garbageIsRejected() {
        assertThrows(UnauthorizedException.class, () -> service.parse("not-a-token"));
        assertThrows(UnauthorizedException.class, () -> service.parse("a.b.c"));
    }

    @Test
    void shortConfiguredSecretIsRefused() {
        FaceProperties weak = new FaceProperties(true, null, null, null, null, null, null, null, null, "short");
        assertThrows(IllegalStateException.class, () -> new FaceTokenService(weak, clock));
    }
}
