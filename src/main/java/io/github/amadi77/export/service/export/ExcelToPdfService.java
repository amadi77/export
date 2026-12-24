package io.github.amadi77.export.service.export;

import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.jodconverter.core.office.OfficeException;
import org.jodconverter.local.JodConverter;
import org.jodconverter.local.office.LocalOfficeManager;
import io.github.amadi77.export.autoconfig.ExportProperties;
import io.github.amadi77.export.exception.ExportException;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.UUID;

/**
 * Converts Excel files to PDF using LibreOffice via JODConverter.
 * <p>
 * The LibreOffice process is started lazily on the first PDF conversion request so that
 * applications without LibreOffice installed still start cleanly and can generate Excel exports.
 */
@Slf4j
public class ExcelToPdfService {

    private final ExportProperties.PdfProperties pdfProperties;
    private volatile LocalOfficeManager officeManager;

    public ExcelToPdfService(ExportProperties.PdfProperties pdfProperties) {
        this.pdfProperties = pdfProperties != null ? pdfProperties : new ExportProperties.PdfProperties();
    }

    public File convertExcelToPdf(File inputFile) throws IOException, OfficeException {
        if (!pdfProperties.isEnabled()) {
            throw ExportException.badRequest("PDF export is disabled (export.pdf.enabled=false)");
        }
        ensureOfficeManagerStarted();
        File tempPdf = Files.createTempFile("export-" + UUID.randomUUID(), ".pdf").toFile();
        try {
            executeConversion(inputFile, tempPdf);
            return tempPdf;
        } catch (Exception e) {
            try {
                Files.deleteIfExists(tempPdf.toPath());
            } catch (IOException ignored) {
            }
            throw e;
        }
    }

    protected void executeConversion(File inputFile, File outputFile) throws OfficeException {
        JodConverter
                .convert(inputFile)
                .to(outputFile)
                .execute();
    }

    protected void ensureOfficeManagerStarted() throws OfficeException {
        if (officeManager != null && officeManager.isRunning()) {
            return;
        }
        synchronized (this) {
            if (officeManager != null && officeManager.isRunning()) {
                return;
            }
            LocalOfficeManager.Builder builder = LocalOfficeManager.builder().install();
            if (pdfProperties.getOfficeHome() != null && !pdfProperties.getOfficeHome().isBlank()) {
                builder.officeHome(pdfProperties.getOfficeHome());
            }
            LocalOfficeManager manager = builder.build();
            manager.start();
            this.officeManager = manager;
            log.info("Started LibreOffice local office manager for PDF exports");
        }
    }

    @PreDestroy
    public void stop() {
        LocalOfficeManager manager = this.officeManager;
        if (manager != null && manager.isRunning()) {
            try {
                manager.stop();
            } catch (OfficeException e) {
                log.warn("Error stopping LibreOffice office manager", e);
            }
        }
    }
}
