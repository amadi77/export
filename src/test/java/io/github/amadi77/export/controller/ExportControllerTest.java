package io.github.amadi77.export.controller;

import io.github.amadi77.export.dto.ExportExcelResponse;
import io.github.amadi77.export.service.ExportService;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.io.ByteArrayInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ExportControllerTest {

    @Test
    void downloadUsesRfc5987ContentDispositionAndCorrectMediaTypes() {
        ExportService exportService = mock(ExportService.class);
        ExportController controller = new ExportController(exportService);

        when(exportService.downloadExcel("Monthly Report 2025.pdf"))
                .thenReturn(new ExportExcelResponse(new ByteArrayInputStream(new byte[]{1}), "Monthly Report 2025.pdf"));

        ResponseEntity<Resource> response = controller.downloadExcel("Monthly Report 2025.pdf");

        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PDF);
        String disposition = response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION);
        assertThat(disposition).contains("filename*=UTF-8''Monthly%20Report%202025.pdf");
        assertThat(disposition).doesNotContain("+");
    }
}
