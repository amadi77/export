package io.github.amadi77.export.dto;

import java.io.InputStream;

public record ExportExcelResponse(InputStream inputStream, String fileName) {
}
