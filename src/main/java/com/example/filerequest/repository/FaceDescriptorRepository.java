package com.example.filerequest.repository;
import com.example.filerequest.face.FaceMatcher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

/** Biometric data. Descriptors are only written and compared in SQL; they are never read back into the app. */
@Repository
public class FaceDescriptorRepository {
    private final JdbcTemplate jdbc;

    public FaceDescriptorRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Nearest rows by L2 distance. {@code vector} is a pgvector literal. */
    public List<FaceMatcher.Candidate> findNearest(String vector, int limit) {
        return jdbc.query("SELECT username, descriptor <-> ?::vector AS dist FROM face_descriptor ORDER BY dist LIMIT ?",
                (rs, i) -> new FaceMatcher.Candidate(rs.getString(1), rs.getDouble(2)), vector, limit);
    }

    /** Smallest distance to any descriptor of a different user, or null if there are none. */
    public Double nearestOtherUserDistance(String username, String vector) {
        return jdbc.queryForObject("SELECT MIN(descriptor <-> ?::vector) FROM face_descriptor WHERE username <> ?",
                Double.class, vector, username);
    }

    public void deleteByUsername(String username) {
        jdbc.update("DELETE FROM face_descriptor WHERE username = ?", username);
    }

    public void insert(String username, String vector) {
        jdbc.update("INSERT INTO face_descriptor (username, descriptor) VALUES (?, ?::vector)", username, vector);
    }

    public int count(String username) {
        Integer n = jdbc.queryForObject("SELECT count(*) FROM face_descriptor WHERE username = ?", Integer.class, username);
        return n == null ? 0 : n;
    }
}
