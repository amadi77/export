package io.github.amadi77.export.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import io.github.amadi77.export.enums.ExportType;

@Setter
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExportRequest {
    @NotNull(message = "Export name must not be null")
    private String name;

    @NotNull(message = "Export title must not be null")
    private String title;

    @NotNull(message = "Export type must not be null")
    private ExportType type;

    private String reportName;

    private String moduleName;

    public void putReportName(String reportName) {
        this.reportName = reportName;
    }

    public void putModuleName(String moduleName) {
        this.moduleName = moduleName;
    }
}
