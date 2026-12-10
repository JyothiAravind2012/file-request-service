package com.example.filerequest.face;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
/** Decides which user, if any, a set of nearest descriptor rows points to. */
public final class FaceMatcher {
    public record Candidate(String username, double distance) {
    }
    private FaceMatcher() {
    }
    /**
     * Keeps the smallest distance per user. The best user is accepted only if that distance is at most
     * {@code maxDistance} and no other user is within {@code minMargin} of it.
     */
    public static Optional<String> decide(List<Candidate> rows, double maxDistance, double minMargin) {
        Map<String, Double> best = new HashMap<>();
        for (Candidate c : rows) {
            best.merge(c.username(), c.distance(), Math::min);
        }
        List<Map.Entry<String, Double>> ranked = new ArrayList<>(best.entrySet());
        ranked.sort(Map.Entry.comparingByValue(Comparator.naturalOrder()));
        if (ranked.isEmpty() || ranked.get(0).getValue() > maxDistance) {
            return Optional.empty();
        }
        if (ranked.size() > 1 && ranked.get(1).getValue() - ranked.get(0).getValue() < minMargin) {
            return Optional.empty();
        }
        return Optional.of(ranked.get(0).getKey());
    }
}
