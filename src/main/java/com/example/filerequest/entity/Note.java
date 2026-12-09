package com.example.filerequest.entity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;
/** A note written on a file request. Author name and designation are stored as text. */
@Entity
@Table(name = "notes")
@Getter
@Setter
public class Note {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "file_request_id", nullable = false)
    private FileRequest fileRequest;
    @Column(name = "content", columnDefinition = "text", nullable = false)
    private String content;
    @Column(name = "author_name", length = 250, nullable = false)
    private String authorName;
    @Column(name = "author_designation", length = 250)
    private String authorDesignation;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }
}
