package io.github.amadi77.export.autoconfig;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;

@Getter
@Setter
@ConfigurationProperties(prefix = "export")
public class ExportProperties {

    /**
     * Fallback user ID when no custom {@code CurrentUserProvider} bean is registered
     * and no authenticated Spring Security principal is present.
     */
    private String defaultUserId = "system";

    private WebProperties web = new WebProperties();
    private StorageProperties storage = new StorageProperties();
    private AsyncProperties async = new AsyncProperties();
    private PdfProperties pdf = new PdfProperties();
    private ExcelConfigProperties excel = new ExcelConfigProperties();

    @Getter
    @Setter
    public static class WebProperties {
        /**
         * Enable or disable the built-in REST controller ({@code ExportController}).
         */
        private boolean enabled = true;

        /**
         * Base URL path for the built-in REST controller.
         */
        private String basePath = "/api/v1/exports";
    }

    @Getter
    @Setter
    public static class StorageProperties {
        /**
         * Directory used by the default {@code LocalFileStorageService} when no custom {@code IFileService} bean is defined.
         */
        private String localPath = Path.of(System.getProperty("java.io.tmpdir"), "export-files").toString();
    }

    @Getter
    @Setter
    public static class AsyncProperties {
        /**
         * Enable asynchronous export generation. Set to false for synchronous execution (e.g. in tests).
         */
        private boolean enabled = true;
        private int corePoolSize = 4;
        private int maxPoolSize = 16;
        private int queueCapacity = 100;
        private String threadNamePrefix = "export-";
    }

    @Getter
    @Setter
    public static class PdfProperties {
        /**
         * Enable Excel-to-PDF conversion via LibreOffice/JODConverter (initialized lazily on first PDF export).
         */
        private boolean enabled = true;

        /**
         * Optional custom LibreOffice installation directory. Leave blank for auto-detection.
         */
        private String officeHome;
    }

    @Getter
    @Setter
    public static class ExcelConfigProperties {
        private String sheetName = "Report";
        private String rowColumnTitle = "#";
        private String fontName = "Arial";
        private boolean rightToLeft = false;
        private boolean usePersianDates = true;
        private int landscapeColumnThreshold = 8;
        private boolean showTitleRow = true;
        private float titleRowHeight = 60f;
        private boolean showPrintHeader = true;
        private String headerTitle = "";
        private String headerSubtitle = "";
        private String createdDateLabel = "Created:";
        private boolean showPrintFooter = false;
        private String footerTitle = "";
        private String footerSubtitle = "";
    }
}
