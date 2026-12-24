package io.github.amadi77.export.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import io.github.amadi77.export.entity.ExportEntity;
import io.github.amadi77.export.enums.ExportStatus;
import io.github.amadi77.export.enums.ExportType;

import java.time.LocalDateTime;

@Setter
@Getter
@NoArgsConstructor
public class ExportResponse {
    private Long id;
    private String fileName;
    private String reportName;
    private String moduleName;
    private ExportStatus status;
    private LocalDateTime created;
    private String name;
    private String title;
    private Long totalTime;
    private Long size;
    private ExportType type;
    private String errorMessage;

    public ExportResponse(ExportEntity entity) {
        this.id = entity.getId();
        this.fileName = entity.getFileName();
        this.reportName = entity.getReportName();
        this.moduleName = entity.getModuleName();
        this.status = entity.getStatus();
        this.created = entity.getCreated();
        this.name = entity.getName();
        this.title = entity.getTitle();
        this.totalTime = entity.getTotalTime();
        this.size = entity.getSize();
        this.type = entity.getType();
        this.errorMessage = entity.getErrorMessage();
    }
}
