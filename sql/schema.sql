CREATE TABLE IF NOT EXISTS file_requests (
    id                   BIGSERIAL PRIMARY KEY,
    subject              VARCHAR(250) NOT NULL,
    issuing_department   VARCHAR(250),
    reference_number     VARCHAR(100) UNIQUE,
    advertisement_type   VARCHAR(250),
    received_on          DATE,
    priority             VARCHAR(50),
    status               VARCHAR(50) NOT NULL,
    publication_from     DATE,
    publication_to       DATE,
    media_category       VARCHAR(1000),
    summary_content      TEXT,
    associated_document  VARCHAR(1000),
    assignee_id          BIGINT,
    assignee_name        VARCHAR(250),
    document_name        VARCHAR(500),
    document_content_type VARCHAR(150)
);
ALTER TABLE file_requests ADD COLUMN IF NOT EXISTS document_name VARCHAR(500);
ALTER TABLE file_requests ADD COLUMN IF NOT EXISTS document_content_type VARCHAR(150);

CREATE TABLE IF NOT EXISTS movement_flow (
    id                BIGSERIAL PRIMARY KEY,
    reference_number  VARCHAR(100) NOT NULL,
    from_user         BIGINT,
    to_user           BIGINT,
    "date"            DATE
);
CREATE TABLE IF NOT EXISTS notes (
    id                  BIGSERIAL PRIMARY KEY,
    file_request_id     BIGINT NOT NULL REFERENCES file_requests (id),
    content             TEXT NOT NULL,
    author_name         VARCHAR(250) NOT NULL,
    author_designation  VARCHAR(250),
    created_at          TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_notes_file_request ON notes (file_request_id);
