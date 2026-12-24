package io.github.amadi77.export.storage;

import io.github.amadi77.export.exception.ExportException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalFileStorageServiceTest {

    @Test
    void uploadsAndDownloadsFilePreservingExtension(@TempDir Path tempDir) throws Exception {
        LocalFileStorageService storage = new LocalFileStorageService(tempDir.toString());
        Path source = tempDir.resolve("sample.xlsx");
        Files.writeString(source, "hello-export");

        FileResponse uploaded = storage.upload(source.toFile());
        assertThat(uploaded.fileName()).endsWith(".xlsx");

        try (var in = storage.download(uploaded.fileName())) {
            assertThat(new String(in.readAllBytes())).isEqualTo("hello-export");
        }
    }

    @Test
    void rejectsMissingUploadAndInvalidDownloadPaths(@TempDir Path tempDir) {
        LocalFileStorageService storage = new LocalFileStorageService(tempDir.toString());

        assertThatThrownBy(() -> storage.upload(null))
                .isInstanceOf(ExportException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.BAD_REQUEST);

        assertThatThrownBy(() -> storage.upload(tempDir.resolve("missing.xlsx").toFile()))
                .isInstanceOf(ExportException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.BAD_REQUEST);

        assertThatThrownBy(() -> storage.download("../etc/passwd"))
                .isInstanceOf(ExportException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.BAD_REQUEST);

        assertThatThrownBy(() -> storage.download(" "))
                .isInstanceOf(ExportException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.NOT_FOUND);

        assertThatThrownBy(() -> storage.download("not-found.xlsx"))
                .isInstanceOf(ExportException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.NOT_FOUND);
    }
}
