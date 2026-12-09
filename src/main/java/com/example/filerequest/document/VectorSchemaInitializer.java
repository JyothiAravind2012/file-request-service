package com.example.filerequest.document;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
/** Enables pgvector and creates the document tables. Needs a Postgres with the pgvector extension installed. */
@Component
public class VectorSchemaInitializer {
    private final JdbcTemplate jdbc;
    private final EmbeddingClient embeddings;
    public VectorSchemaInitializer(JdbcTemplate jdbc, EmbeddingClient embeddings) {
        this.jdbc = jdbc;
        this.embeddings = embeddings;
    }
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(VectorSchemaInitializer.class);

    // A Postgres without pgvector should not stop the file request APIs from running.
    @EventListener(ApplicationReadyEvent.class)
    public void init() {
        try {
            createSchema();
        } catch (org.springframework.dao.DataAccessException e) {
            log.warn("pgvector is not available, so /api/documents is disabled: {}", e.getMostSpecificCause().getMessage());
        }
    }

    private void createSchema() {
        jdbc.execute("CREATE EXTENSION IF NOT EXISTS vector");
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS documents (
                  id bigserial PRIMARY KEY,
                  file_request_id bigint,
                  file_name varchar(500) NOT NULL,
                  created_at timestamptz NOT NULL DEFAULT now())""");
        jdbc.execute("ALTER TABLE documents ADD COLUMN IF NOT EXISTS content_hash char(64)");
        jdbc.execute("CREATE UNIQUE INDEX IF NOT EXISTS uq_documents_content_hash ON documents(content_hash)");
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS document_chunks (
                  id bigserial PRIMARY KEY,
                  document_id bigint NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
                  chunk_index int NOT NULL,
                  content text NOT NULL,
                  embedding vector(%d))""".formatted(embeddings.dimensions()));
        jdbc.execute("CREATE INDEX IF NOT EXISTS idx_documents_file_request ON documents(file_request_id)");
        jdbc.execute("CREATE INDEX IF NOT EXISTS idx_chunks_document ON document_chunks(document_id)");
        jdbc.execute("CREATE INDEX IF NOT EXISTS idx_chunks_embedding ON document_chunks "
                + "USING hnsw (embedding vector_cosine_ops)");
    }
}
