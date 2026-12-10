package com.example.filerequest.service;

import com.example.filerequest.dto.FileRequestDto;
import com.example.filerequest.entity.FileRequest;
import com.example.filerequest.exception.NotFoundException;
import com.example.filerequest.repository.FileRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class FileRequestService {

    public static final String DRAFT = "Draft";
    public static final String SUBMITTED = "Submitted";

    private final FileRequestRepository repository;

    public FileRequestService(FileRequestRepository repository) {
        this.repository = repository;
    }

    /** Creates a new file request and generates its reference number: REQ/YEAR/ID. */
    @Transactional
    public FileRequestDto create(FileRequestDto dto, String user) {
        validateDates(dto);
        FileRequest entity = new FileRequest();
        entity.setCreatedBy(user);
        apply(entity, dto);
        FileRequest saved = repository.save(entity);          // id is generated here
        saved.setReferenceNumber("REQ/" + LocalDate.now().getYear() + "/" + saved.getId());
        return toDto(saved);                                   // managed entity, flushed on commit
    }

    /** Updates an existing file request. The reference number never changes. */
    @Transactional
    public FileRequestDto update(Long id, FileRequestDto dto) {
        validateDates(dto);
        FileRequest entity = find(id);
        apply(entity, dto);
        return toDto(entity);
    }

    @Transactional(readOnly = true)
    public FileRequestDto get(Long id) {
        return toDto(find(id));
    }

    @Transactional(readOnly = true)
    public List<FileRequestDto> listDrafts() {
        return repository.findByStatusOrderByIdDesc(DRAFT).stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<FileRequestDto> listSubmitted() {
        return repository.findByStatusOrderByIdDesc(SUBMITTED).stream().map(this::toDto).toList();
    }

    // ---------------------------------------------------------------- helpers

    private FileRequest find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("File request not found: " + id));
    }

    private void validateDates(FileRequestDto dto) {
        if (dto.publicationFrom() != null && dto.publicationTo() != null
                && dto.publicationTo().isBefore(dto.publicationFrom())) {
            throw new IllegalArgumentException("publicationTo cannot be before publicationFrom");
        }
    }

    private void apply(FileRequest e, FileRequestDto d) {
        e.setSubject(d.subject());
        e.setIssuingDepartment(d.issuingDepartment());
        e.setAdvertisementType(d.advertisementType());
        e.setReceivedOn(d.receivedOn());
        e.setPriority(d.priority() != null ? d.priority() : "Normal");
        e.setStatus(d.status() != null ? d.status() : DRAFT);
        e.setPublicationFrom(d.publicationFrom());
        e.setPublicationTo(d.publicationTo());
        e.setMediaCategory(joinCategories(d.mediaCategory()));
        e.setSummaryContent(d.summaryContent());
        e.setAssigneeId(d.assigneeId());
        e.setAssigneeName(d.assigneeName());
    }

    private FileRequestDto toDto(FileRequest e) {
        return new FileRequestDto(
                e.getId(), e.getSubject(), e.getIssuingDepartment(), e.getReferenceNumber(),
                e.getAdvertisementType(), e.getReceivedOn(), e.getPriority(), e.getStatus(),
                e.getPublicationFrom(), e.getPublicationTo(), splitCategories(e.getMediaCategory()),
                e.getSummaryContent(), e.getAssociatedDocument(), e.getAssigneeId(), e.getAssigneeName(),
                e.getDocumentName(), e.getDocumentContentType());
    }

    private String joinCategories(List<String> list) {
        if (list == null || list.isEmpty()) return null;
        String joined = list.stream()
                .filter(s -> s != null && !s.isBlank())
                .map(String::trim)
                .collect(Collectors.joining(","));
        if (joined.length() > 1000) {
            throw new IllegalArgumentException("mediaCategory is too long (max 1000 characters)");
        }
        return joined.isEmpty() ? null : joined;
    }

    private List<String> splitCategories(String value) {
        if (value == null || value.isBlank()) return List.of();
        return Arrays.stream(value.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }
}
