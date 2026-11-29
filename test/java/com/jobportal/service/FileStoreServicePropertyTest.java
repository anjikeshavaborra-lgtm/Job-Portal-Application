package com.jobportal.service;

import com.jobportal.exception.InvalidResumeException;
import net.jqwik.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.lang.reflect.Field;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Property-based tests for FileStoreService.
 *
 * // Feature: job-portal-web-app, Property 8: Valid resume uploads are stored and associated
 *
 * Validates: Requirements 3.4
 */
class FileStoreServicePropertyTest {

    private static final String MIME_PDF  = "application/pdf";
    private static final String MIME_DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
    private static final int    MAX_SIZE  = 5 * 1024 * 1024;

    /**
     * Creates a FileStoreService backed by a fresh temporary directory.
     * We inject the base path via reflection since the service reads it from
     * @Value("${file.store.base-path:./uploads}") and we are not running a Spring context.
     */
    private FileStoreService createService(File tempDir) throws Exception {
        FileStoreService service = new FileStoreService();
        Field basePathField = FileStoreService.class.getDeclaredField("basePath");
        basePathField.setAccessible(true);
        basePathField.set(service, tempDir.getAbsolutePath());
        return service;
    }

    // Feature: job-portal-web-app, Property 8: Valid resume uploads are stored and associated
    @Property(tries = 10)
    void validResumeUploadsAreStoredAndAssociated(
            @ForAll("validResumeFiles") ResumeFile resumeFile
    ) throws Exception {
        // Use a unique temp directory per trial so tests are isolated
        File tempDir = java.nio.file.Files.createTempDirectory("file-store-test-").toFile();
        tempDir.deleteOnExit();

        FileStoreService fileStoreService = createService(tempDir);

        // Act: save the file
        String key = fileStoreService.save(resumeFile.bytes(), resumeFile.mimeType());

        // Assert: returned key is non-null and non-empty
        assertThat(key)
                .as("Returned storage key must be non-null and non-empty")
                .isNotNull()
                .isNotEmpty();

        // Act: retrieve the file
        ResumeFile retrieved = fileStoreService.retrieve(key);

        // Assert: retrieved bytes are identical to the uploaded bytes
        assertThat(retrieved.bytes())
                .as("Retrieved bytes must be identical to the uploaded bytes")
                .isEqualTo(resumeFile.bytes());

        // Assert: retrieved MIME type matches the uploaded MIME type
        assertThat(retrieved.mimeType())
                .as("Retrieved MIME type must match the uploaded MIME type")
                .isEqualTo(resumeFile.mimeType());
    }

    // Feature: job-portal-web-app, Property 9: Invalid resume uploads are rejected
    @Property(tries = 10)
    void invalidMimeType_isRejected(
            @ForAll("invalidMimeTypeFiles") ResumeFile resumeFile
    ) throws Exception {
        File tempDir = java.nio.file.Files.createTempDirectory("file-store-test-invalid-mime-").toFile();
        tempDir.deleteOnExit();

        FileStoreService fileStoreService = createService(tempDir);

        assertThatThrownBy(() -> fileStoreService.save(resumeFile.bytes(), resumeFile.mimeType()))
                .as("Uploading a file with an invalid MIME type must throw InvalidResumeException")
                .isInstanceOf(InvalidResumeException.class)
                .hasMessageContaining(resumeFile.mimeType());
    }

    // Feature: job-portal-web-app, Property 9: Invalid resume uploads are rejected
    @Property(tries = 10)
    void oversizedFile_isRejected(
            @ForAll("oversizedFileSizes") int extraBytes,
            @ForAll("validMimeTypes") String mimeType
    ) throws Exception {
        File tempDir = java.nio.file.Files.createTempDirectory("file-store-test-oversized-").toFile();
        tempDir.deleteOnExit();

        FileStoreService fileStoreService = createService(tempDir);

        // Create a byte array that is MAX_SIZE + extraBytes (always > 5 MB)
        byte[] oversized = new byte[MAX_SIZE + extraBytes];

        assertThatThrownBy(() -> fileStoreService.save(oversized, mimeType))
                .as("Uploading a file exceeding 5 MB must throw InvalidResumeException")
                .isInstanceOf(InvalidResumeException.class)
                .hasMessageContaining("5 MB");
    }

    /**
     * Generates files with MIME types that are neither PDF nor DOCX,
     * with a size within the valid range (1–5 MB) so only the MIME type triggers rejection.
     */
    @Provide
    Arbitrary<ResumeFile> invalidMimeTypeFiles() {
        List<String> invalidMimes = List.of(
                "image/png", "image/jpeg", "text/plain", "application/zip",
                "application/octet-stream", "text/html", "application/json",
                "video/mp4", "audio/mpeg", "application/xml"
        );
        Arbitrary<String> mimeTypes = Arbitraries.of(invalidMimes);

        Arbitrary<byte[]> bytes = Arbitraries.bytes()
                .array(byte[].class)
                .ofMinSize(1)
                .ofMaxSize(1024);

        return Combinators.combine(bytes, mimeTypes).as(ResumeFile::new);
    }

    /**
     * Generates extra byte counts (1 to 1024) to add on top of MAX_SIZE,
     * producing file sizes strictly greater than 5 MB without allocating huge random arrays.
     */
    @Provide
    Arbitrary<Integer> oversizedFileSizes() {
        return Arbitraries.integers().between(1, 1024);
    }

    /**
     * Generates valid MIME types (PDF or DOCX).
     */
    @Provide
    Arbitrary<String> validMimeTypes() {
        return Arbitraries.of(MIME_PDF, MIME_DOCX);
    }

    // Feature: job-portal-web-app, Property 28: Resume upload-download round trip preserves content and MIME type
    // Validates: Requirements 12.1, 12.2
    @Property(tries = 10)
    void resumeRoundTripPreservesContentAndMimeType(
            @ForAll("validResumeFiles") ResumeFile resumeFile
    ) throws Exception {
        // Use a unique temp directory per trial so tests are isolated
        File tempDir = java.nio.file.Files.createTempDirectory("file-store-roundtrip-").toFile();
        tempDir.deleteOnExit();

        FileStoreService fileStoreService = createService(tempDir);

        // Step 1: Upload the file
        String key = fileStoreService.save(resumeFile.bytes(), resumeFile.mimeType());

        // Step 2: Download the file via retrieve
        ResumeFile retrieved = fileStoreService.retrieve(key);

        // Assert: body is byte-for-byte identical to the uploaded content
        assertThat(retrieved.bytes())
                .as("Downloaded bytes must be byte-for-byte identical to the uploaded content")
                .isEqualTo(resumeFile.bytes());

        // Assert: Content-Type matches the original file's MIME type
        assertThat(retrieved.mimeType())
                .as("Downloaded MIME type must match the original file's MIME type")
                .isEqualTo(resumeFile.mimeType());
    }

    /**
     * Generates valid resume files: byte arrays of size 1 to 5 MB,
     * with MIME type randomly chosen from PDF and DOCX.
     */
    @Provide
    Arbitrary<ResumeFile> validResumeFiles() {
        Arbitrary<String> mimeTypes = Arbitraries.of(MIME_PDF, MIME_DOCX);

        // Keep byte arrays small in practice (1–1024 bytes) to keep tests fast,
        // while also occasionally generating larger files up to 5 MB.
        Arbitrary<byte[]> smallBytes = Arbitraries.bytes()
                .array(byte[].class)
                .ofMinSize(1)
                .ofMaxSize(1024);

        Arbitrary<byte[]> largeBytes = Arbitraries.bytes()
                .array(byte[].class)
                .ofMinSize(1024 * 1024)
                .ofMaxSize(MAX_SIZE);

        Arbitrary<byte[]> bytes = Arbitraries.frequencyOf(
                Tuple.of(9, smallBytes),
                Tuple.of(1, largeBytes)
        );

        return Combinators.combine(bytes, mimeTypes)
                .as(ResumeFile::new);
    }
}
