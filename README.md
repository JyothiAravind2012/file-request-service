# File Request Service (Spring Boot + PostgreSQL)

## Run
1. Create the database: `CREATE DATABASE filerequestdb;`
2. Edit credentials in `src/main/resources/application.properties`
3. `mvn spring-boot:run`

Tables are created automatically (`ddl-auto=update`). `sql/schema.sql` has the same DDL.

## APIs
| Method | URL | Purpose |
|---|---|---|
| POST | /api/file-requests | Save a new file request (reference number auto generated) |
| PUT | /api/file-requests/{id} | Update a file request |
| GET | /api/file-requests/{id} | Get one file request for the UI |
| GET | /api/file-requests/drafts | List with status = Draft |
| GET | /api/file-requests/submitted | List with status = Submitted |

## Sample request
```json
{
  "subject": "Tender notice for road works",
  "issuingDepartment": "Public Works",
  "advertisementType": "Display",
  "receivedOn": "2026-12-09",
  "priority": "Urgent",
  "status": "Draft",
  "publicationFrom": "2026-12-15",
  "publicationTo": "2026-12-20",
  "mediaCategory": ["Newspaper", "Online", "Radio"],
  "summaryContent": "Short summary text",
  "associatedDocument": "/data/files/tender-123.pdf",
  "assigneeId": 12,
  "assigneeName": "A. Kumar"
}
```
