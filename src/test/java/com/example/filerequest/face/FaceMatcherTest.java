package com.example.filerequest.face;
import com.example.filerequest.face.FaceMatcher.Candidate;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;

class FaceMatcherTest {
    private static Optional<String> decide(Candidate... rows) {
        return FaceMatcher.decide(List.of(rows), 0.45, 0.07);
    }

    @Test
    void acceptsSingleCloseUser() {
        assertEquals(Optional.of("a"), decide(new Candidate("a", 0.30)));
    }

    @Test
    void acceptsAtExactMaxDistance() {
        assertEquals(Optional.of("a"), decide(new Candidate("a", 0.45)));
    }

    @Test
    void rejectsWhenBestIsTooFar() {
        assertEquals(Optional.empty(), decide(new Candidate("a", 0.46)));
    }

    @Test
    void rejectsEmpty() {
        assertEquals(Optional.empty(), decide());
    }

    @Test
    void rejectsWhenSecondUserIsTooClose() {
        assertEquals(Optional.empty(), decide(new Candidate("a", 0.30), new Candidate("b", 0.36)));
    }

    @Test
    void acceptsWhenMarginIsEnough() {
        assertEquals(Optional.of("a"), decide(new Candidate("a", 0.30), new Candidate("b", 0.38)));
    }

    @Test
    void acceptsAtExactMargin() {
        assertEquals(Optional.of("a"), decide(new Candidate("a", 0.25), new Candidate("b", 0.32)));
    }

    @Test
    void ignoresOtherRowsOfTheSameUser() {
        // Several samples of the same user must not count as a competing user.
        assertEquals(Optional.of("a"), decide(new Candidate("a", 0.30), new Candidate("a", 0.31), new Candidate("a", 0.33)));
    }

    @Test
    void usesMinimumDistancePerUserRegardlessOfRowOrder() {
        assertEquals(Optional.of("a"),
                decide(new Candidate("b", 0.50), new Candidate("a", 0.40), new Candidate("a", 0.20)));
    }
}
