package io.github.amadi77.export.storage;

import java.io.File;
import java.io.InputStream;

/**
 * Storage Service Provider Interface (SPI) for generated export files.
 * <p>
 * By default, {@link LocalFileStorageService} is registered automatically.
 * Declare your own Spring bean implementing {@code IFileService} (for example backed by MinIO or S3)
 * to replace the default local filesystem storage without changing any module code.
 */
public interface IFileService {
    FileResponse upload(File file);

    InputStream download(String fileName);
}
