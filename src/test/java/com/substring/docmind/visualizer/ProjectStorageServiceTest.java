package com.substring.docmind.visualizer;

import com.substring.docmind.service.visualizer.ProjectStorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class ProjectStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void storeAndExtractZip_extractsValidFilesAndIgnoresNodeModules() throws Exception {
        ProjectStorageService service = new ProjectStorageService(tempDir.toString());

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            zos.putNextEntry(new ZipEntry("src/App.tsx"));
            zos.write("export function App() {}".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();

            zos.putNextEntry(new ZipEntry("node_modules/pkg/index.js"));
            zos.write("module.exports = {};".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }

        MockMultipartFile file = new MockMultipartFile("file", "project.zip", "application/zip", baos.toByteArray());
        Path extracted = service.storeAndExtractZip(file, 1L);

        assertTrue(Files.exists(extracted.resolve("src/App.tsx")));
        assertFalse(Files.exists(extracted.resolve("node_modules/pkg/index.js")));
    }

    @Test
    void storeAndExtractZip_blocksZipSlipPathTraversal() throws Exception {
        ProjectStorageService service = new ProjectStorageService(tempDir.toString());

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            zos.putNextEntry(new ZipEntry("../../evil.txt"));
            zos.write("malicious".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }

        MockMultipartFile file = new MockMultipartFile("file", "evil.zip", "application/zip", baos.toByteArray());
        assertThrows(SecurityException.class, () -> service.storeAndExtractZip(file, 1L));
    }

    @Test
    void storeAndExtractZip_rejectsNonZipFile() {
        ProjectStorageService service = new ProjectStorageService(tempDir.toString());
        MockMultipartFile file = new MockMultipartFile("file", "notes.txt", "text/plain", "hello".getBytes(StandardCharsets.UTF_8));
        assertThrows(IllegalArgumentException.class, () -> service.storeAndExtractZip(file, 1L));
    }
}
