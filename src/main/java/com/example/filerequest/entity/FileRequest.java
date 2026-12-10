package com.example.filerequest.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "file_requests")
@Getter
@Setter
public class FileRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "subject", length = 250, nullable = false)
    private String subject;

    @Column(name = "issuing_department", length = 250)
    private String issuingDepartment;

    /** Auto generated: REQ/YEAR/ID */
    @Column(name = "reference_number", length = 100, unique = true)
    private String referenceNumber;

    @Column(name = "advertisement_type", length = 250)
    private String advertisementType;

    @Column(name = "received_on")
    private LocalDate receivedOn;

    /** Normal, Urgent, Most Urgent */
    @Column(name = "priority", length = 50)
    private String priority;

    /** Draft, Submitted */
    @Column(name = "status", length = 50, nullable = false)
    private String status;

    @Column(name = "publication_from")
    private LocalDate publicationFrom;

    @Column(name = "publication_to")
    private LocalDate publicationTo;

    /** Comma separated values */
    @Column(name = "media_category", length = 1000)
    private String mediaCategory;

    @Column(name = "summary_content", columnDefinition = "text")
    private String summaryContent;

    /** Path where the file is stored on the machine */
    @Column(name = "associated_document", length = 1000)
    private String associatedDocument;

    /** Original file name of the uploaded document. */
    @Column(name = "document_name", length = 500)
    private String documentName;
    @Column(name = "document_content_type", length = 150)
    private String documentContentType;
    /** Login name of the user who created the request. */
    @Column(name = "created_by", length = 250)
    private String createdBy;
    @Column(name = "assignee_id")
    private Long assigneeId;

    @Column(name = "assignee_name", length = 250)
    private String assigneeName;
}
