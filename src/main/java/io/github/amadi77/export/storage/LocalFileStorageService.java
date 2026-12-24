package io.github.amadi77.export.storage;

import lombok.extern.slf4j.Slf4j;
import io.github.amadi77.export.exception.ExportException;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * Default local-disk implementation of {@link IFileService}.
 * Allows the export module to work out of the box with zero external object storage.
 */
@Slf4j
public class LocalFileStorageService implements IFileService {

    private final Path storageDir;

    public LocalFileStorageService(String localPath) {
        this.storageDir = Path.of(localPath).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.storageDir);
        } catch (IOException e) {
            throw new ExportException("Failed to initialize local export storage directory: " + this.storageDir, e);
        }
    }

    @Override
    public FileResponse upload(File file) {
        if (file == null || !file.exists()) {
            throw ExportException.badRequest("Cannot upload missing export file");
        }
        String extension = extractExtension(file.getName());
        String storedName = UUID.randomUUID() + extension;
        Path target = resolveSafe(storedName);
        try {
            Files.createDirectories(storageDir);
            Files.copy(file.toPath(), target, StandardCopyOption.REPLACE_EXISTING);
            log.debug("Stored export file locally at {}", target);
            return new FileResponse(storedName);
        } catch (IOException e) {
            throw new ExportException("Failed to store export file locally", e);
        }
    }

    @Override
    public InputStream download(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            throw ExportException.notFound("Export file path is empty");
        }
        Path target = resolveSafe(fileName);
        if (!Files.exists(target) || !Files.isRegularFile(target)) {
            throw ExportException.notFound("Export file not found: " + fileName);
        }
        try {
            return Files.newInputStream(target);
        } catch (IOException e) {
            throw new ExportException("Failed to read export file: " + fileName, e);
        }
    }

    private Path resolveSafe(String fileName) {
        Path resolved = storageDir.resolve(fileName).normalize();
        if (!resolved.startsWith(storageDir)) {
            throw ExportException.badRequest("Invalid export file path: " + fileName);
        }
        return resolved;
    }

    private String extractExtension(String name) {
        int dot = name.lastIndexOf('.');
        return (dot >= 0 && dot < name.length() - 1) ? name.substring(dot) : "";
    }
}
