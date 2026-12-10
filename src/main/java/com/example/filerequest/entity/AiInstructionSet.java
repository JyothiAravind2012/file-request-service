package com.example.filerequest.entity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.Instant;
/**
 * Rules the AI follows for one task (use case), e.g. tender-summary.
 * The entry with taskKey "common" holds rules applied to every task.
 */
@Entity
@Table(name = "ai_instruction_sets")
@Getter
@Setter
public class AiInstructionSet {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    /** Name clients send as ?task=. Lowercase letters, digits and hyphens. */
    @Column(name = "task_key", length = 100, nullable = false, unique = true)
    private String taskKey;
    @Column(name = "title", length = 250, nullable = false)
    private String title;
    @Column(name = "description", length = 500)
    private String description;
    /** Opening line of the system prompt ("You write ..."). */
    @Column(name = "role", columnDefinition = "text")
    private String role;
    /** One rule per line. */
    @Column(name = "rules", columnDefinition = "text", nullable = false)
    private String rules;
    @Column(name = "max_input_chars", nullable = false)
    private Integer maxInputChars;
    @Column(name = "updated_by", length = 250)
    private String updatedBy;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
    }
    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
