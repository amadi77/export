package io.github.amadi77.export.enums;

public enum ExportType {
    EXCEL("xlsx"),
    PDF("pdf");

    private final String extension;

    ExportType(String extension) {
        this.extension = extension;
    }

    public String getExtension() {
        return extension;
    }
}
