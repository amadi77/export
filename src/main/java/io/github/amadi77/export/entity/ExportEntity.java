package io.github.amadi77.export.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import io.github.amadi77.export.enums.ExportStatus;
import io.github.amadi77.export.enums.ExportType;

import java.time.LocalDateTime;

@Entity
@Table(name = "export_jobs")
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ExportEntity {

    @Id
    @Column(name = "id_pk", updatable = false, nullable = false)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "title", nullable = false, columnDefinition = "text")
    private String title;

    @Column(name = "total_time")
    private Long totalTime;

    @Column(name = "size")
    private Long size;

    @Column(name = "module_name")
    private String moduleName;

    @Column(name = "file_name", unique = true)
    private String fileName;

    @Column(name = "report_name")
    private String reportName;

    @Column(name = "file_url")
    private String fileUrl;

    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    private ExportStatus status;

    @Column(name = "user_id_fk", nullable = false)
    private String userId;

    @Column(name = "created")
    private LocalDateTime created;

    @Column(name = "last_download")
    private LocalDateTime lastDownloaded;

    @Column(name = "type")
    @Enumerated(EnumType.STRING)
    private ExportType type;

    @Column(name = "error_message", columnDefinition = "text")
    private String errorMessage;
}
