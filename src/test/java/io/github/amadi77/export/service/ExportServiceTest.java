package io.github.amadi77.export.service;

import io.github.amadi77.export.dto.ExportExcelResponse;
import io.github.amadi77.export.entity.ExportEntity;
import io.github.amadi77.export.enums.ExportStatus;
import io.github.amadi77.export.exception.ExportException;
import io.github.amadi77.export.repository.ExportRepository;
import io.github.amadi77.export.security.CurrentUserProvider;
import io.github.amadi77.export.service.export.ExportGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.io.ByteArrayInputStream;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ExportServiceTest {

    private ExportRepository exportRepository;
    private ExportGenerator exportGenerator;
    private CurrentUserProvider currentUserProvider;
    private ExportService exportService;

    @BeforeEach
    void setUp() {
        exportRepository = mock(ExportRepository.class);
        exportGenerator = mock(ExportGenerator.class);
        currentUserProvider = mock(CurrentUserProvider.class);
        exportService = new ExportService(exportRepository, exportGenerator, currentUserProvider);
    }

    @Test
    void downloadSucceedsForOwnerWhenCompleted() {
        ExportEntity entity = new ExportEntity();
        entity.setFileName("report.xlsx");
        entity.setUserId("alice");
        entity.setStatus(ExportStatus.COMPLETED);

        ExportExcelResponse expected = new ExportExcelResponse(new ByteArrayInputStream(new byte[]{1}), "report.xlsx");
        when(currentUserProvider.getCurrentUserId()).thenReturn("alice");
        when(exportRepository.findByFileName("report.xlsx")).thenReturn(Optional.of(entity));
        when(exportGenerator.downloadExcel(entity)).thenReturn(expected);

        ExportExcelResponse response = exportService.downloadExcel("report.xlsx");

        assertThat(response).isSameAs(expected);
        verify(exportGenerator).downloadExcel(entity);
    }

    @Test
    void downloadRejectsDifferentUser() {
        ExportEntity entity = new ExportEntity();
        entity.setFileName("secret.xlsx");
        entity.setUserId("alice");
        entity.setStatus(ExportStatus.COMPLETED);

        when(currentUserProvider.getCurrentUserId()).thenReturn("bob");
        when(exportRepository.findByFileName("secret.xlsx")).thenReturn(Optional.of(entity));

        assertThatThrownBy(() -> exportService.downloadExcel("secret.xlsx"))
                .isInstanceOf(ExportException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.NOT_FOUND);
        verifyNoInteractions(exportGenerator);
    }

    @Test
    void downloadRejectsIncompleteExports() {
        ExportEntity entity = new ExportEntity();
        entity.setFileName("failed.xlsx");
        entity.setUserId("alice");
        entity.setStatus(ExportStatus.FAILED);

        when(currentUserProvider.getCurrentUserId()).thenReturn("alice");
        when(exportRepository.findByFileName("failed.xlsx")).thenReturn(Optional.of(entity));

        assertThatThrownBy(() -> exportService.downloadExcel("failed.xlsx"))
                .isInstanceOf(ExportException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.NOT_FOUND);
        verifyNoInteractions(exportGenerator);
    }
}
