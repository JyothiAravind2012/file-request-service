package com.example.filerequest.service;
import com.example.filerequest.dto.FileRequestDto;
import com.example.filerequest.entity.FileRequest;
import com.example.filerequest.exception.NotFoundException;
import com.example.filerequest.repository.FileRequestRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
/**
 * Stores the document attached to a file request on disk, under app.upload-dir
 * (default: ~/file-request-uploads/{requestId}/). One document per request; a new upload replaces it.
 */
@Service
public class StoredDocumentService {
    /** Extension to content type. Only these can be uploaded. */
    private static final Map<String, String> TYPES = Map.ofEntries(
            Map.entry("pdf", "application/pdf"),
            Map.entry("png", "image/png"),
            Map.entry("jpg", "image/jpeg"),
            Map.entry("jpeg", "image/jpeg"),
            Map.entry("gif", "image/gif"),
            Map.entry("webp", "image/webp"),
            Map.entry("txt", "text/plain"),
            Map.entry("md", "text/plain"),
            Map.entry("csv", "text/plain"),
            Map.entry("doc", "application/msword"),
            Map.entry("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"));
    /** Types the browser may show inline. Everything else is served as a download. */
    private static final Set<String> INLINE = Set.of(
            "application/pdf", "image/png", "image/jpeg", "image/gif", "image/webp", "text/plain");

    private final FileRequestRepository repository;
    private final FileRequestService requests;
    private final Path root;

    public StoredDocumentService(FileRequestRepository repository, FileRequestService requests,
                           @Value("${app.upload-dir}") String uploadDir) {
        this.repository = repository;
        this.requests = requests;
        this.root = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @Transactional
    public FileRequestDto store(Long id, MultipartFile file) {
        FileRequest entity = find(id);
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("The file is empty");
        String name = safeName(file.getOriginalFilename());
        String type = TYPES.get(extension(name));
        if (type == null) {
            throw new IllegalArgumentException("File type not allowed. Use PDF, image, text or Word files.");
        }
        Path dir = root.resolve(String.valueOf(id)).normalize();
        Path target = dir.resolve(UUID.randomUUID() + "_" + name).normalize();
        if (!target.startsWith(root)) throw new IllegalArgumentException("Invalid file name");
        try {
            Files.createDirectories(dir);
            try (var in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            deleteQuietly(entity.getAssociatedDocument());
        } catch (IOException ex) {
            throw new UncheckedIOException("Could not store the file", ex);
        }
        entity.setAssociatedDocument(target.toString());
        entity.setDocumentName(name);
        entity.setDocumentContentType(type);
        return requests.get(id);
    }

    /** The stored document plus how to serve it. */
    public record Document(Resource resource, String name, String contentType, boolean inline) {
    }

    @Transactional(readOnly = true)
    public Document load(Long id) {
        FileRequest entity = find(id);
        if (entity.getAssociatedDocument() == null) throw new NotFoundException("No document for file request " + id);
        Path path = Paths.get(entity.getAssociatedDocument()).toAbsolutePath().normalize();
        if (!path.startsWith(root) || !Files.isRegularFile(path)) {
            throw new NotFoundException("The stored document is missing for file request " + id);
        }
        String type = entity.getDocumentContentType() != null ? entity.getDocumentContentType() : "application/octet-stream";
        return new Document(new FileSystemResource(path), entity.getDocumentName(), type, INLINE.contains(type));
    }

    private FileRequest find(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("File request not found: " + id));
    }

    private void deleteQuietly(String path) {
        if (path == null) return;
        Path p = Paths.get(path).toAbsolutePath().normalize();
        if (!p.startsWith(root)) return;
        try {
            Files.deleteIfExists(p);
        } catch (IOException ignored) {
            // an orphaned old file is harmless
        }
    }

    /** Strips any directory part and unusual characters from a client-supplied file name. */
    static String safeName(String original) {
        String n = original == null ? "" : original.replace('\\', '/');
        n = n.substring(n.lastIndexOf('/') + 1).replaceAll("[^\\p{L}\\p{N}._ -]", "_").trim();
        if (n.length() > 150) {
            String ext = extension(n);
            n = n.substring(0, 140) + (ext.isEmpty() ? "" : "." + ext);
        }
        if (n.isEmpty() || n.startsWith(".")) throw new IllegalArgumentException("Invalid file name");
        return n;
    }

    private static String extension(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
