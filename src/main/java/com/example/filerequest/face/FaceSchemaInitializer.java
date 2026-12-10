package com.example.filerequest.face;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Creates the face_descriptor table. Needs Postgres with pgvector, like the document tables. */
@Component
public class FaceSchemaInitializer {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(FaceSchemaInitializer.class);
    private final JdbcTemplate jdbc;

    public FaceSchemaInitializer(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void init() {
        try {
            jdbc.execute("CREATE EXTENSION IF NOT EXISTS vector");
            jdbc.execute("""
                    CREATE TABLE IF NOT EXISTS face_descriptor (
                      id bigserial PRIMARY KEY,
                      username varchar(100) NOT NULL,
                      descriptor vector(128) NOT NULL,
                      created_at timestamptz NOT NULL DEFAULT now())""");
            jdbc.execute("CREATE INDEX IF NOT EXISTS idx_face_descriptor_username ON face_descriptor(username)");
        } catch (org.springframework.dao.DataAccessException e) {
            log.warn("pgvector is not available, so /api/face is disabled: {}", e.getMostSpecificCause().getMessage());
        }
    }
}
