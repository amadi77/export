package io.github.amadi77.export.model;

import lombok.Getter;
import lombok.Setter;
import io.github.amadi77.export.enums.ExportStatus;

import java.time.LocalDateTime;
import java.util.List;

@Setter
@Getter
public class ExportQueryModel {
    private String reportName;
    private String name;
    private String moduleName;
    private LocalDateTime from;
    private LocalDateTime to;
    private List<ExportStatus> statusList;
}
