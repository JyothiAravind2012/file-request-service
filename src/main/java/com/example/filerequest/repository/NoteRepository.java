package com.example.filerequest.repository;
import com.example.filerequest.entity.Note;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface NoteRepository extends JpaRepository<Note, Long> {
    List<Note> findByFileRequestIdOrderByCreatedAtAscIdAsc(Long fileRequestId);
}
