package com.example.filerequest.face;
import com.example.filerequest.config.FaceProperties;
import com.example.filerequest.exception.UnauthorizedException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Short-lived, single-use HS256 token that proves a face matched a user. It is not a session token:
 * the normal AuthInterceptor only knows session tokens, so no other endpoint accepts it.
 * Used jti values are kept in memory until the token would have expired anyway.
 */
@Service
public class FaceTokenService {
    public static final String TYPE = "face_preauth";
    private static final Base64.Encoder B64 = Base64.getUrlEncoder().withoutPadding();
    private static final String HEADER = B64.encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));

    public record Claims(String username, String jti, Instant expiresAt) {
    }

    private final ObjectMapper mapper = new ObjectMapper();
    private final FaceProperties props;
    private final Clock clock;
    private final byte[] key;
    private final Map<String, Instant> usedJti = new ConcurrentHashMap<>();

    @Autowired
    public FaceTokenService(FaceProperties props) {
        this(props, Clock.systemUTC());
    }

    FaceTokenService(FaceProperties props, Clock clock) {
        this.props = props;
        this.clock = clock;
        if (props.tokenSecret().isEmpty()) {
            // No secret configured: use a random one. Tokens then do not survive a restart, which is fine for 2 minutes.
            this.key = new byte[32];
            new SecureRandom().nextBytes(this.key);
        } else if (props.tokenSecret().length() < 32) {
            throw new IllegalStateException("app.face.token-secret must be at least 32 characters");
        } else {
            this.key = props.tokenSecret().getBytes(StandardCharsets.UTF_8);
        }
    }

    public String issue(String username) {
        Instant now = clock.instant();
        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("type", TYPE);
        claims.put("sub", username);
        claims.put("jti", UUID.randomUUID().toString());
        claims.put("iat", now.getEpochSecond());
        claims.put("exp", now.plusSeconds(props.preAuthTtlSeconds()).getEpochSecond());
        try {
            String body = HEADER + "." + B64.encodeToString(mapper.writeValueAsBytes(claims));
            return body + "." + B64.encodeToString(sign(body));
        } catch (Exception e) {
            throw new IllegalStateException("Cannot create token", e);
        }
    }

    /** Checks signature, type, expiry and that the jti is unused. Does not consume it. */
    public Claims parse(String token) {
        try {
            String[] parts = token.split("\\.", -1);
            if (parts.length != 3 || !HEADER.equals(parts[0])) throw new UnauthorizedException("Invalid token");
            byte[] given = Base64.getUrlDecoder().decode(parts[2]);
            if (!MessageDigest.isEqual(sign(parts[0] + "." + parts[1]), given)) throw new UnauthorizedException("Invalid token");
            Map<String, Object> c = mapper.readValue(Base64.getUrlDecoder().decode(parts[1]), new TypeReference<>() { });
            Object sub = c.get("sub");
            Object jti = c.get("jti");
            Object exp = c.get("exp");
            if (!TYPE.equals(c.get("type")) || !(sub instanceof String s) || !(jti instanceof String j)
                    || !(exp instanceof Number e)) {
                throw new UnauthorizedException("Invalid token");
            }
            Instant expiresAt = Instant.ofEpochSecond(e.longValue());
            Instant now = clock.instant();
            if (!now.isBefore(expiresAt)) throw new UnauthorizedException("Invalid token");
            purge(now);
            if (usedJti.containsKey(j)) throw new UnauthorizedException("Invalid token");
            return new Claims(s, j, expiresAt);
        } catch (UnauthorizedException e) {
            throw e;
        } catch (Exception e) {
            throw new UnauthorizedException("Invalid token");
        }
    }

    /** Marks the token as used. Returns false if it was already used, so only one caller can win. */
    public boolean consume(Claims claims) {
        return usedJti.putIfAbsent(claims.jti(), claims.expiresAt()) == null;
    }

    private void purge(Instant now) {
        usedJti.values().removeIf(exp -> !now.isBefore(exp));
    }

    private byte[] sign(String data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key, "HmacSHA256"));
        return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
    }
}
