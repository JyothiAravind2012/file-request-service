package com.example.filerequest.face;
import com.example.filerequest.config.FaceProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Fixed one-minute window per key (endpoint + client IP). */
@Component
public class FaceRateLimiter {
    private record Window(long startMs, int count) {
    }

    private final FaceProperties props;
    private final Clock clock;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    @Autowired
    public FaceRateLimiter(FaceProperties props) {
        this(props, Clock.systemUTC());
    }

    FaceRateLimiter(FaceProperties props, Clock clock) {
        this.props = props;
        this.clock = clock;
    }

    public void check(String key) {
        long now = clock.millis();
        windows.values().removeIf(w -> now - w.startMs() >= 60_000);
        Window w = windows.compute(key, (k, old) ->
                old == null || now - old.startMs() >= 60_000 ? new Window(now, 1) : new Window(old.startMs(), old.count() + 1));
        if (w.count() > props.rateLimitPerMinute()) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many attempts");
        }
    }
}
