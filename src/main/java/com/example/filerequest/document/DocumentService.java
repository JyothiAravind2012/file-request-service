package com.example.filerequest.document;
import com.example.filerequest.document.DocumentDto.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
@Service
public class DocumentService {
    private final JdbcTemplate jdbc;
    private final EmbeddingClient embeddings;
    private final int chunkSize;
    private final int chunkOverlap;
    public DocumentService(JdbcTemplate jdbc, EmbeddingClient embeddings,
                           @Value("${embedding.chunk-size:1000}") int chunkSize,
                           @Value("${embedding.chunk-overlap:150}") int chunkOverlap) {
        this.jdbc = jdbc;
        this.embeddings = embeddings;
        this.chunkSize = chunkSize;
        this.chunkOverlap = chunkOverlap;
    }
    /**
     * Chunks the text, embeds each chunk (when an embedding service is configured) and stores everything.
     * Text that was already stored (same content hash) is not stored again; the existing document is returned.
     */
    @Transactional
    public IngestResponse ingest(IngestRequest req) {
        String hash = hash(req.text());
        IngestResponse existing = existing(hash, req.fileRequestId());
        if (existing != null) return existing;
        List<String> chunks = TextChunker.split(req.text(), chunkSize, chunkOverlap);
        if (chunks.isEmpty()) throw new IllegalArgumentException("No text to store");
        List<float[]> vectors = embeddings.enabled() ? embeddings.embed(chunks) : null;
        List<Long> ids = jdbc.queryForList("""
                INSERT INTO documents (file_request_id, file_name, content_hash) VALUES (?, ?, ?)
                ON CONFLICT (content_hash) DO NOTHING RETURNING id""",
                Long.class, req.fileRequestId(), req.fileName(), hash);
        if (ids.isEmpty()) { // a concurrent request stored the same text first
            return existing(hash, req.fileRequestId());
        }
        Long docId = ids.get(0);
        for (int i = 0; i < chunks.size(); i++) {
            jdbc.update("INSERT INTO document_chunks (document_id, chunk_index, content, embedding) VALUES (?, ?, ?, ?::vector)",
                    docId, i, chunks.get(i), vectors == null ? null : literal(vectors.get(i)));
        }
        return new IngestResponse(docId, chunks.size(), vectors != null, false, null);
    }
    private IngestResponse existing(String hash, Long fileRequestId) {
        List<Long> ids = jdbc.queryForList("SELECT id FROM documents WHERE content_hash = ?", Long.class, hash);
        if (ids.isEmpty()) return null;
        Long id = ids.get(0);
        if (fileRequestId != null) {
            jdbc.update("UPDATE documents SET file_request_id = ? WHERE id = ? AND file_request_id IS NULL", fileRequestId, id);
        }
        Integer n = jdbc.queryForObject("SELECT count(*) FROM document_chunks WHERE document_id = ?", Integer.class, id);
        Integer embedded = jdbc.queryForObject(
                "SELECT count(embedding) FROM document_chunks WHERE document_id = ?", Integer.class, id);
        return new IngestResponse(id, n == null ? 0 : n, n != null && n > 0 && n.equals(embedded), true, owner(id));
    }
    /** The saved request that owns this document, if any. */
    private ExistingRequest owner(Long documentId) {
        List<ExistingRequest> r = jdbc.query("""
                SELECT r.id, r.reference_number, r.status, r.subject, r.created_by, r.assignee_name
                FROM documents d JOIN file_requests r ON r.id = d.file_request_id WHERE d.id = ?""",
                (rs, n) -> new ExistingRequest(rs.getLong("id"), rs.getString("reference_number"), rs.getString("status"),
                        rs.getString("subject"), rs.getString("created_by"), rs.getString("assignee_name")),
                documentId);
        return r.isEmpty() ? null : r.get(0);
    }
    /** SHA-256 of the text with whitespace collapsed, so spacing differences between parses don't matter. */
    private static String hash(String text) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256")
                    .digest(text.strip().replaceAll("\\s+", " ").getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
    /** Nearest chunks by cosine similarity (score 1 = identical direction). */
    @Transactional(readOnly = true)
    public SearchResponse search(SearchRequest req) {
        if (!embeddings.enabled()) throw new IllegalArgumentException("Search needs embedding.base-url to be configured");
        int limit = Math.min(Math.max(req.limit() == null ? 5 : req.limit(), 1), 50);
        String q = literal(embeddings.embed(List.of(req.query())).get(0));
        List<SearchHit> hits = jdbc.query("""
                SELECT d.id, d.file_name, d.file_request_id, c.chunk_index, c.content,
                       1 - (c.embedding <=> ?::vector) AS score
                FROM document_chunks c JOIN documents d ON d.id = c.document_id
                WHERE c.embedding IS NOT NULL
                ORDER BY c.embedding <=> ?::vector
                LIMIT ?""",
                (rs, n) -> new SearchHit(rs.getLong("id"), rs.getString("file_name"),
                        rs.getObject("file_request_id", Long.class), rs.getInt("chunk_index"),
                        rs.getString("content"), rs.getDouble("score")),
                q, q, limit);
        return new SearchResponse(hits);
    }
    private static String literal(float[] v) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < v.length; i++) sb.append(i == 0 ? "" : ",").append(v[i]);
        return sb.append(']').toString();
    }
}
