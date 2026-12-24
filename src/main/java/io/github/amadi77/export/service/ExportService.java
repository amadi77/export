package io.github.amadi77.export.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import io.github.amadi77.export.dto.ExportExcelResponse;
import io.github.amadi77.export.dto.ExportResponse;
import io.github.amadi77.export.entity.ExportEntity;
import io.github.amadi77.export.enums.ExportStatus;
import io.github.amadi77.export.exception.ExportException;
import io.github.amadi77.export.model.ExportQueryModel;
import io.github.amadi77.export.model.PageQueryParams;
import io.github.amadi77.export.repository.ExportRepository;
import io.github.amadi77.export.repository.ExportSpecification;
import io.github.amadi77.export.security.CurrentUserProvider;
import io.github.amadi77.export.service.export.ExportGenerator;
import io.github.amadi77.export.util.PageableUtils;

import java.util.Optional;

@RequiredArgsConstructor
public class ExportService {
    private final ExportRepository exportRepository;
    private final ExportGenerator exportGenerator;
    private final CurrentUserProvider currentUserProvider;

    public Page<ExportResponse> findAll(PageQueryParams pageQueryParams, ExportQueryModel queryModel) {
        String currentUserId = currentUserProvider.getCurrentUserId();
        return exportRepository
                .findAll(
                        ExportSpecification.byQueryModel(currentUserId, queryModel),
                        PageableUtils.toPageable(pageQueryParams)
                )
                .map(ExportResponse::new);
    }

    public ExportExcelResponse downloadExcel(String name) {
        String currentUserId = currentUserProvider.getCurrentUserId();
        Optional<ExportEntity> optionalExport = exportRepository.findByFileName(name);

        if (optionalExport.isPresent()
                && currentUserId.equals(optionalExport.get().getUserId())
                && optionalExport.get().getStatus() == ExportStatus.COMPLETED) {
            return exportGenerator.downloadExcel(optionalExport.get());
        }
        throw ExportException.notFound("Export file not found or not ready for download: " + name);
    }
}
