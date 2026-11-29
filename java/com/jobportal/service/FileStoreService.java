package com.jobportal.service;

import com.jobportal.exception.EntityNotFoundException;
import com.jobportal.exception.InvalidResumeException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.UUID;

@Service
public class FileStoreService {

    private static final String MIME_PDF  = "application/pdf";
    private static final String MIME_DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    private static final long   MAX_BYTES = 5L * 1024 * 1024;

    private static final Map<String, String> MIME_TO_EXT = Map.of(
            MIME_PDF,  ".pdf",
            MIME_DOCX, ".docx"
    );

    private static final Map<String, String> EXT_TO_MIME = Map.of(
            ".pdf",  MIME_PDF,
            ".docx", MIME_DOCX
    );

    @Value("${file.store.base-path:./uploads}")
    private String basePath;

    /**
     * Validates and stores the given file bytes.
     *
     * @param bytes    raw file content
     * @param mimeType MIME type of the file (must be PDF or DOCX)
     * @return storage key (filename) that can be used to retrieve the file
     */
    public String save(byte[] bytes, String mimeType) {
        if (!MIME_TO_EXT.containsKey(mimeType)) {
            throw new InvalidResumeException(
                    "Unsupported file type: " + mimeType +
                    ". Only PDF and DOCX files are accepted.");
        }
        if (bytes.length > MAX_BYTES) {
            throw new InvalidResumeException(
                    "File size " + bytes.length + " bytes exceeds the 5 MB limit.");
        }

        String extension = MIME_TO_EXT.get(mimeType);
        String filename  = UUID.randomUUID() + extension;

        try {
            Path dir = Paths.get(basePath);
            Files.createDirectories(dir);
            Files.write(dir.resolve(filename), bytes);
        } catch (IOException e) {
            throw new RuntimeException("Failed to store file: " + e.getMessage(), e);
        }

        return filename;
    }

    /**
     * Retrieves a previously stored file by its key.
     *
     * @param key storage key returned by {@link #save}
     * @return {@link ResumeFile} containing the raw bytes and MIME type
     */
    public ResumeFile retrieve(String key) {
        Path filePath = Paths.get(basePath).resolve(key);
        if (!Files.exists(filePath)) {
            throw new EntityNotFoundException("Resume file not found: " + key);
        }

        String lower = key.toLowerCase();
        String mimeType = EXT_TO_MIME.entrySet().stream()
                .filter(e -> lower.endsWith(e.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse("application/octet-stream");

        try {
            byte[] bytes = Files.readAllBytes(filePath);
            return new ResumeFile(bytes, mimeType);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read file: " + e.getMessage(), e);
        }
    }
}
