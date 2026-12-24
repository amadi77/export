package io.github.amadi77.export.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import io.github.amadi77.export.dto.ExportExcelResponse;
import io.github.amadi77.export.dto.ExportResponse;
import io.github.amadi77.export.exception.ExportException;
import io.github.amadi77.export.model.ExportQueryModel;
import io.github.amadi77.export.model.PageQueryParams;
import io.github.amadi77.export.service.ExportService;

import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("${export.web.base-path:/api/v1/exports}")
@RequiredArgsConstructor
public class ExportController {

    private final ExportService exportService;

    @GetMapping
    public Page<ExportResponse> getAllExports(PageQueryParams params, ExportQueryModel queryModel) {
        return exportService.findAll(params, queryModel);
    }

    @GetMapping("/download/{name}")
    public ResponseEntity<Resource> downloadExcel(@PathVariable("name") String name) {
        ExportExcelResponse exportExcelResponse = exportService.downloadExcel(name);
        InputStreamResource resource = new InputStreamResource(exportExcelResponse.inputStream());
        String contentType = determineContentType(exportExcelResponse.fileName());

        String fileName = exportExcelResponse.fileName() != null ? exportExcelResponse.fileName() : "export";
        ContentDisposition contentDisposition = ContentDisposition.attachment()
                .filename(fileName, StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition.toString())
                .body(resource);
    }

    @ExceptionHandler(ExportException.class)
    public ResponseEntity<Map<String, String>> handleExportException(ExportException ex) {
        return ResponseEntity.status(ex.getStatus())
                .body(Map.of("error", ex.getMessage() != null ? ex.getMessage() : "Export error"));
    }

    private String determineContentType(String fileName) {
        if (fileName == null) return MediaType.APPLICATION_OCTET_STREAM_VALUE;
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".xlsx")) return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        if (lower.endsWith(".xls")) return "application/vnd.ms-excel";
        if (lower.endsWith(".pdf")) return MediaType.APPLICATION_PDF_VALUE;
        return MediaType.APPLICATION_OCTET_STREAM_VALUE;
    }
}
