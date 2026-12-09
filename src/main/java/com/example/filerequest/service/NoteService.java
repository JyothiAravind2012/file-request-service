package com.example.filerequest.service;
import com.example.filerequest.dto.NoteDto;
import com.example.filerequest.entity.FileRequest;
import com.example.filerequest.entity.Note;
import com.example.filerequest.exception.NotFoundException;
import com.example.filerequest.repository.FileRequestRepository;
import com.example.filerequest.repository.NoteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
@Service
public class NoteService {
    private final NoteRepository notes;
    private final FileRequestRepository requests;
    public NoteService(NoteRepository notes, FileRequestRepository requests) {
        this.notes = notes;
        this.requests = requests;
    }
    @Transactional(readOnly = true)
    public List<NoteDto> list(Long fileRequestId) {
        requireRequest(fileRequestId);
        return notes.findByFileRequestIdOrderByCreatedAtAscIdAsc(fileRequestId).stream().map(this::toDto).toList();
    }
    @Transactional
    public NoteDto add(Long fileRequestId, NoteDto dto) {
        FileRequest request = requireRequest(fileRequestId);
        Note note = new Note();
        note.setFileRequest(request);
        note.setContent(dto.content().trim());
        note.setAuthorName(dto.authorName().trim());
        note.setAuthorDesignation(dto.authorDesignation() == null ? null : dto.authorDesignation().trim());
        return toDto(notes.save(note));
    }
    private FileRequest requireRequest(Long id) {
        return requests.findById(id).orElseThrow(() -> new NotFoundException("File request not found: " + id));
    }
    private NoteDto toDto(Note n) {
        return new NoteDto(n.getId(), n.getFileRequest().getId(), n.getContent(),
                n.getAuthorName(), n.getAuthorDesignation(), n.getCreatedAt());
    }
}
