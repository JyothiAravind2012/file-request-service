package com.example.filerequest.face;
import com.example.filerequest.config.FaceProperties;
import com.example.filerequest.dto.FaceStatusResponse;
import com.example.filerequest.dto.LoginResponse;
import com.example.filerequest.exception.NotFoundException;
import com.example.filerequest.exception.UnauthorizedException;
import com.example.filerequest.repository.FaceDescriptorRepository;
import com.example.filerequest.service.AuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.LongConsumer;

/**
 * Face login: a face match only nominates a user and returns a pre-auth token.
 * The session is issued by {@link #verifyPassphrase} after the user's password is checked.
 * Every failure on the public endpoints is the same 401 so callers cannot tell which step failed.
 */
@Service
public class FaceLoginService {
    public static final int SAMPLES = 5;
    private static final String GENERIC = "Face login failed";
    private static final Logger log = LoggerFactory.getLogger(FaceLoginService.class);

    private final FaceProperties props;
    private final FaceDescriptorRepository repo;
    private final FaceTokenService tokens;
    private final FaceLockoutService lockout;
    private final FaceRateLimiter limiter;
    private final AuthService auth;
    private final LongConsumer sleeper;

    @Autowired
    public FaceLoginService(FaceProperties props, FaceDescriptorRepository repo, FaceTokenService tokens,
                            FaceLockoutService lockout, FaceRateLimiter limiter, AuthService auth) {
        this(props, repo, tokens, lockout, limiter, auth, FaceLoginService::sleep);
    }

    FaceLoginService(FaceProperties props, FaceDescriptorRepository repo, FaceTokenService tokens,
                     FaceLockoutService lockout, FaceRateLimiter limiter, AuthService auth, LongConsumer sleeper) {
        this.props = props;
        this.repo = repo;
        this.tokens = tokens;
        this.lockout = lockout;
        this.limiter = limiter;
        this.auth = auth;
        this.sleeper = sleeper;
    }

    /** Public. Returns a pre-auth token for the matched user, or fails with the generic 401. */
    public String identify(List<Double> descriptor, String ip) {
        requireEnabled();
        limiter.check("identify:" + ip);
        Optional<String> match = Optional.empty();
        try {
            List<FaceMatcher.Candidate> rows = repo.findNearest(FaceVector.toLiteral(descriptor), props.candidateLimit());
            match = FaceMatcher.decide(rows, props.maxDistance(), props.minMargin());
        } catch (IllegalArgumentException ignored) {
            // A malformed descriptor looks the same as a face that did not match.
        }
        if (match.isEmpty() || lockout.isLocked(match.get())) {
            throw fail("identify", ip);
        }
        log.info("face-login identify ip={} result=success", ip);
        return tokens.issue(match.get());
    }

    /** Public. Checks the passphrase (the account password) for the user named in the pre-auth token. */
    public LoginResponse verifyPassphrase(String preAuthToken, String passphrase, String ip) {
        requireEnabled();
        limiter.check("verify:" + ip);
        FaceTokenService.Claims claims;
        try {
            claims = tokens.parse(preAuthToken);
        } catch (UnauthorizedException e) {
            throw fail("verify", ip);
        }
        String user = claims.username();
        if (lockout.isLocked(user)) {
            throw fail("verify", ip);
        }
        if (!auth.verifyPassword(user, passphrase)) {
            lockout.recordFailure(user);
            throw fail("verify", ip);
        }
        if (!tokens.consume(claims)) {
            throw fail("verify", ip);
        }
        lockout.reset(user);
        log.info("face-login verify ip={} result=success", ip);
        return auth.createSession(user);
    }

    /** Authenticated. Replaces the user's descriptors with the new samples. */
    @Transactional
    public FaceStatusResponse enroll(String username, List<List<Double>> descriptors) {
        requireEnabled();
        if (descriptors == null || descriptors.size() != SAMPLES) {
            throw new IllegalArgumentException("Exactly " + SAMPLES + " face samples are required");
        }
        List<String> vectors = new ArrayList<>();
        for (List<Double> d : descriptors) {
            vectors.add(FaceVector.toLiteral(d));
        }
        for (String v : vectors) {
            Double other = repo.nearestOtherUserDistance(username, v);
            if (other != null && other <= props.enrollDuplicateDistance()) {
                // Deliberately vague: do not tell the caller that another account has a similar face.
                throw new IllegalArgumentException("Face enrollment could not be completed");
            }
        }
        repo.deleteByUsername(username);
        vectors.forEach(v -> repo.insert(username, v));
        log.info("face-login enroll result=success");
        return new FaceStatusResponse(true, vectors.size());
    }

    @Transactional
    public void remove(String username) {
        requireEnabled();
        repo.deleteByUsername(username);
        log.info("face-login remove result=success");
    }

    public FaceStatusResponse status(String username) {
        requireEnabled();
        int n = repo.count(username);
        return new FaceStatusResponse(n > 0, n);
    }

    private void requireEnabled() {
        if (!props.enabled()) {
            throw new NotFoundException("Not found");
        }
    }

    private UnauthorizedException fail(String step, String ip) {
        log.info("face-login {} ip={} result=fail", step, ip);
        sleeper.accept(ThreadLocalRandom.current().nextLong(100, 301));
        return new UnauthorizedException(GENERIC);
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
