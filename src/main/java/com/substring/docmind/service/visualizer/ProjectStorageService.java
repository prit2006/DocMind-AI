package com.substring.docmind.service.visualizer;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Slf4j
@Service
public class ProjectStorageService {

    private static final long MAX_ZIP_SIZE_BYTES = 50L * 1024 * 1024; // 50 MB
    private static final long MAX_UNCOMPRESSED_SIZE_BYTES = 150L * 1024 * 1024; // 150 MB
    private static final int MAX_ENTRY_COUNT = 5000;
    private static final int MAX_RAW_ENTRY_COUNT = 50000;

    private static final Set<String> IGNORED_DIRS = Set.of(
            "node_modules", "target", "build", "dist", ".git", ".idea",
            ".vscode", "__pycache__", ".gradle", ".mvn", "out", "bin", "coverage"
    );

    private static final Set<String> IGNORED_EXTENSIONS = Set.of(
            ".class", ".jar", ".war", ".ear", ".exe", ".dll", ".so", ".dylib",
            ".png", ".jpg", ".jpeg", ".gif", ".bmp", ".ico", ".svg", ".webp",
            ".pdf", ".zip", ".tar", ".gz", ".rar", ".7z",
            ".woff", ".woff2", ".ttf", ".eot", ".mp4", ".mp3", ".wav", ".lock"
    );

    private final Path baseStorageDir;

    public ProjectStorageService(@Value("${docmind.visualizer.storage-dir:./uploads/projects}") String storageDir) {
        this.baseStorageDir = Paths.get(storageDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.baseStorageDir);
        } catch (IOException e) {
            throw new IllegalStateException("Could not initialize project storage directory", e);
        }
    }

    public Path storeAndExtractZip(MultipartFile file, Long userId) {
        validateZipFile(file);

        String folderName = "user-" + userId + "-" + UUID.randomUUID();
        Path targetDir = baseStorageDir.resolve(folderName).normalize();
        if (!targetDir.startsWith(baseStorageDir)) {
            throw new SecurityException("Invalid target directory path");
        }

        try {
            Files.createDirectories(targetDir);
            extractSafely(file.getInputStream(), targetDir);
            return targetDir;
        } catch (IOException e) {
            deleteDirectoryQuietly(targetDir);
            throw new IllegalArgumentException("Failed to extract ZIP archive: " + e.getMessage(), e);
        } catch (RuntimeException e) {
            deleteDirectoryQuietly(targetDir);
            throw e;
        }
    }

    private void validateZipFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded ZIP file is empty");
        }
        String originalName = file.getOriginalFilename();
        if (originalName == null || !originalName.toLowerCase().endsWith(".zip")) {
            throw new IllegalArgumentException("Only .zip archives are supported");
        }
        if (file.getSize() > MAX_ZIP_SIZE_BYTES) {
            throw new IllegalArgumentException("ZIP file exceeds maximum allowed size of 50 MB");
        }
    }

    private void extractSafely(InputStream inputStream, Path targetDir) throws IOException {
        long totalUncompressed = 0;
        int entryCount = 0;
        int rawEntryCount = 0;
        byte[] buffer = new byte[8192];

        try (ZipInputStream zis = new ZipInputStream(inputStream)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                rawEntryCount++;
                if (rawEntryCount > MAX_RAW_ENTRY_COUNT) {
                    throw new IllegalArgumentException("ZIP archive exceeds maximum allowed total entries (" + MAX_RAW_ENTRY_COUNT + ")");
                }

                String entryName = entry.getName().replace('\\', '/');
                if (shouldIgnore(entryName)) {
                    zis.closeEntry();
                    continue;
                }

                entryCount++;
                if (entryCount > MAX_ENTRY_COUNT) {
                    throw new IllegalArgumentException("ZIP archive exceeds maximum allowed source file count (" + MAX_ENTRY_COUNT + ")");
                }

                Path resolvedPath = targetDir.resolve(entryName).normalize();
                if (!resolvedPath.startsWith(targetDir)) {
                    throw new SecurityException("Blocked Zip Slip path traversal attempt: " + entryName);
                }

                if (entry.isDirectory()) {
                    Files.createDirectories(resolvedPath);
                } else {
                    if (resolvedPath.getParent() != null) {
                        Files.createDirectories(resolvedPath.getParent());
                    }
                    try (var out = Files.newOutputStream(resolvedPath)) {
                        int len;
                        while ((len = zis.read(buffer)) > 0) {
                            totalUncompressed += len;
                            if (totalUncompressed > MAX_UNCOMPRESSED_SIZE_BYTES) {
                                throw new IllegalArgumentException("ZIP archive exceeds maximum uncompressed size of 150 MB");
                            }
                            out.write(buffer, 0, len);
                        }
                    }
                }
                zis.closeEntry();
            }
        }
    }

    public boolean shouldIgnore(String entryName) {
        if (entryName == null || entryName.isBlank()) {
            return true;
        }
        String lower = entryName.toLowerCase();
        String[] segments = lower.split("/");
        for (String seg : segments) {
            if (IGNORED_DIRS.contains(seg)) {
                return true;
            }
        }
        for (String ext : IGNORED_EXTENSIONS) {
            if (lower.endsWith(ext)) {
                return true;
            }
        }
        return false;
    }

    public void deleteDirectoryQuietly(Path dir) {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder())
                    .forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException ex) {
                            log.warn("Failed to delete path {}: {}", p, ex.getMessage());
                        }
                    });
        } catch (IOException e) {
            log.warn("Failed to walk directory for deletion {}: {}", dir, e.getMessage());
        }
    }

    public record GitHubImportResult(Path extractedDir, String repoName, long sizeBytes) {}

    public GitHubImportResult storeAndExtractFromGitHub(String githubUrl, Long userId) {
        if (githubUrl == null || githubUrl.isBlank()) {
            throw new IllegalArgumentException("GitHub URL is required");
        }
        URI uri = URI.create(githubUrl.trim());
        if (!"https".equalsIgnoreCase(uri.getScheme()) || !"github.com".equalsIgnoreCase(uri.getHost())) {
            throw new IllegalArgumentException("Only https://github.com/<owner>/<repo> URLs are supported");
        }

        String path = uri.getPath().replaceAll("^/+|/+$", "");
        if (path.endsWith(".git")) {
            path = path.substring(0, path.length() - 4);
        }
        String[] parts = path.split("/");
        if (parts.length < 2) {
            throw new IllegalArgumentException("Invalid GitHub repository URL. Expected https://github.com/<owner>/<repo>");
        }
        String owner = parts[0];
        String repo = parts[1];

        String folderName = "user-" + userId + "-" + UUID.randomUUID();
        Path targetDir = baseStorageDir.resolve(folderName).normalize();
        if (!targetDir.startsWith(baseStorageDir)) {
            throw new SecurityException("Invalid target directory path");
        }

        try {
            Files.createDirectories(targetDir);
            String mainZipUrl = "https://github.com/" + owner + "/" + repo + "/archive/refs/heads/main.zip";
            String masterZipUrl = "https://github.com/" + owner + "/" + repo + "/archive/refs/heads/master.zip";

            long sizeBytes = downloadAndExtract(mainZipUrl, targetDir);
            if (sizeBytes < 0) {
                sizeBytes = downloadAndExtract(masterZipUrl, targetDir);
            }
            if (sizeBytes < 0) {
                throw new IllegalArgumentException("Could not download repository archive (checked main and master branches). Ensure the repository is public.");
            }
            return new GitHubImportResult(targetDir, repo, sizeBytes);
        } catch (IOException e) {
            deleteDirectoryQuietly(targetDir);
            throw new IllegalArgumentException("Failed to import GitHub repository: " + e.getMessage(), e);
        } catch (RuntimeException e) {
            deleteDirectoryQuietly(targetDir);
            throw e;
        }
    }

    private long downloadAndExtract(String zipUrl, Path targetDir) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(zipUrl).openConnection();
        conn.setInstanceFollowRedirects(true);
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(30000);
        conn.setRequestProperty("User-Agent", "DocMind-AI-Visualizer");

        int status = conn.getResponseCode();
        if (status == HttpURLConnection.HTTP_NOT_FOUND) {
            conn.disconnect();
            return -1;
        }
        if (status != HttpURLConnection.HTTP_OK) {
            conn.disconnect();
            throw new IOException("GitHub returned HTTP " + status);
        }

        long contentLength = conn.getContentLengthLong();
        if (contentLength > MAX_ZIP_SIZE_BYTES) {
            conn.disconnect();
            throw new IllegalArgumentException("Repository archive exceeds maximum allowed size of 50 MB");
        }

        try (InputStream in = conn.getInputStream()) {
            extractSafely(in, targetDir);
        } finally {
            conn.disconnect();
        }
        return contentLength > 0 ? contentLength : 0L;
    }
}
