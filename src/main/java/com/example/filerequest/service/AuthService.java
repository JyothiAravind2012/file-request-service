package com.example.filerequest.service;

import com.example.filerequest.config.AppUsersProperties;
import com.example.filerequest.dto.LoginRequest;
import com.example.filerequest.dto.LoginResponse;
import com.example.filerequest.exception.UnauthorizedException;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple authentication: users come from application.properties and sessions are
 * kept in memory (tokens are lost when the application restarts).
 */
@Service
public class AuthService {

    private record Session(String username, Instant expiresAt) {
    }

    private final AppUsersProperties props;
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    public AuthService(AppUsersProperties props) {
        this.props = props;
    }

    public LoginResponse login(LoginRequest request) {
        if (!verifyPassword(request.username(), request.password())) {
            throw new UnauthorizedException("Invalid username or password");
        }
        return createSession(request.username());
    }

    /** True if the username and password match a configured user. */
    public boolean verifyPassword(String username, String password) {
        return username != null && password != null && props.users().stream().anyMatch(u ->
                u.username() != null && u.username().equals(username)
                        && u.password() != null && safeEquals(u.password(), password));
    }

    /** Issues the session token returned by every kind of sign-in. */
    public LoginResponse createSession(String username) {
        String token = UUID.randomUUID().toString();
        sessions.put(token, new Session(username,
                Instant.now().plus(Duration.ofMinutes(props.tokenTtlMinutes()))));
        return new LoginResponse(true, username, token);
    }

    public void logout(String token) {
        sessions.remove(token);
    }

    /** Returns the username for a valid token, otherwise throws UnauthorizedException. */
    public String validateToken(String token) {
        Session s = sessions.get(token);
        if (s == null) {
            throw new UnauthorizedException("Invalid or expired token");
        }
        if (Instant.now().isAfter(s.expiresAt())) {
            sessions.remove(token);
            throw new UnauthorizedException("Token expired, please login again");
        }
        return s.username();
    }

    private boolean safeEquals(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
