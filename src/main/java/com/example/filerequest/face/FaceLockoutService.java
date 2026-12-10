package com.example.filerequest.face;
import com.example.filerequest.config.FaceProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Counts wrong passphrases per user and locks face login after too many (in memory, like the sessions). */
@Service
public class FaceLockoutService {
    private record State(int failures, Instant lockedUntil) {
    }

    private final FaceProperties props;
    private final Clock clock;
    private final Map<String, State> states = new ConcurrentHashMap<>();

    @Autowired
    public FaceLockoutService(FaceProperties props) {
        this(props, Clock.systemUTC());
    }

    FaceLockoutService(FaceProperties props, Clock clock) {
        this.props = props;
        this.clock = clock;
    }

    public boolean isLocked(String username) {
        State s = states.get(username);
        return s != null && s.lockedUntil() != null && clock.instant().isBefore(s.lockedUntil());
    }

    public void recordFailure(String username) {
        Instant now = clock.instant();
        states.compute(username, (u, s) -> {
            if (s != null && s.lockedUntil() != null && now.isBefore(s.lockedUntil())) return s;
            int failures = (s == null || s.lockedUntil() != null ? 0 : s.failures()) + 1;
            return failures >= props.maxFailures()
                    ? new State(0, now.plusSeconds(props.lockoutMinutes() * 60))
                    : new State(failures, null);
        });
    }

    public void reset(String username) {
        states.remove(username);
    }
}
