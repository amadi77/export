# Export Generator (`io.github.amadi77:export-generator`)

A standalone, zero-configuration Spring Boot 4 (Java 21) module for generating tabular, grouped, and single-record **Excel (`.xlsx`)** and **PDF (`.pdf`)** reports with JPA job tracking, async execution, local or custom file storage, and built-in REST endpoints.

## Zero-Change Drop-In Installation

This module has **no parent POM dependency** and **no internal project dependencies**. You can add it to any Spring Boot 4 / Java 21 project in either of these ways:

### Option A: Install from GitHub Packages

Add the GitHub Packages repository to your `pom.xml`:

```xml
<repositories>
    <repository>
        <id>github</id>
        <url>https://maven.pkg.github.com/amadi77/export</url>
    </repository>
</repositories>
```

And add the dependency:

```xml
<dependency>
    <groupId>io.github.amadi77</groupId>
    <artifactId>export-generator</artifactId>
    <version>1.0.0</version>
</dependency>
```

### Option B: Install to local Maven repo

```bash
cd export-generator
mvn clean install
```

Then add the dependency above to your project's `pom.xml`.

### Option C: Copy the `export-generator/` folder directly into a multi-module project

Copy the entire `export-generator/` folder into your repository and add `<module>export-generator</module>` to your root `pom.xml`, then add the dependency above to your app module.

**No `@ComponentScan`, `@EntityScan`, or `@EnableJpaRepositories` changes are needed** — Spring Boot auto-configuration automatically registers:
- `ExportEntity` (`export_jobs` table) and `ExportRepository` (without affecting your own entities/repositories)
- `ExportGenerator`, `ExportService`, `ExcelToPdfService`
- Default `LocalFileStorageService` (`IFileService`)
- Default `DefaultCurrentUserProvider` (`CurrentUserProvider`, reads Spring Security principal if available, else `"system"`)
- Built-in REST API (`GET /api/v1/exports` and `GET /api/v1/exports/download/{fileName}`)

## Quick Usage

### 1. Annotate your export DTO

```java
import io.github.amadi77.export.annotation.ExcelField;
import io.github.amadi77.export.enums.ExportMapperType;

public class UserReportDto {
    @ExcelField(name = "Full Name", order = 1)
    private String fullName;

    @ExcelField(name = "Created Date", order = 2, needMappers = true, mapperType = ExportMapperType.ISO_DATE)
    private LocalDate createdDate;
}
```

### 2. Trigger an export

```java
@Service
@RequiredArgsConstructor
public class ReportService {
    private final ExportGenerator exportGenerator;

    public ExportEntity exportUsers(List<UserReportDto> rows) {
        ExportRequest request = ExportRequest.builder()
                .name("Users Report")
                .title("All Registered Users")
                .reportName("Users")
                .type(ExportType.EXCEL) // or ExportType.PDF (requires LibreOffice installed)
                .build();

        ExportEntity job = exportGenerator.requestExport(null, null, request);
        exportGenerator.generateFromList(rows, job, UserReportDto.class); // runs async
        return job;
    }
}
```

Other available `ExportGenerator` methods:
- `generateFromList` / `generateFromListSync`
- `generateExcelFunctionalByList`
- `generateExcelFunctional` (auto-paginated)
- `generateGroupableExcelFunctional` (auto-paginated + grouped rows using `Groupable` / `GroupableFilter`)
- `generateGroupableExcelFunctionalByCustomGroupFunction`
- `generateVerticalSingleRecordExcelFunctional` / `generateVerticalSingleRecordSync`

### 3. List & Download via built-in endpoints

- `GET /api/v1/exports` — paginated list of the current user's exports (supports `name`, `reportName`, `moduleName`, `from`, `to`, `statusList`, `pageNumber`, `pageSize`, `sort`, `sortKey`)
- `GET /api/v1/exports/download/{fileName}` — downloads a `COMPLETED` export file

## Optional Customization (Override Only What You Need)

### Custom Storage (e.g. MinIO / S3)
Declare any Spring bean implementing `IFileService` and the built-in local storage is replaced automatically:

```java
@Service
public class MinioExportStorage implements IFileService {
    @Override
    public FileResponse upload(File file) { /* upload and return object key */ }

    @Override
    public InputStream download(String fileName) { /* download stream */ }
}
```

### Custom Current User
Declare a Spring bean implementing `CurrentUserProvider`:

```java
@Component
public class MyCurrentUserProvider implements CurrentUserProvider {
    @Override
    public String getCurrentUserId() {
        return MyAuthContext.currentUserId();
    }
}
```

### Optional `application.properties`

```properties
# REST controller
export.web.enabled=true
export.web.base-path=/api/v1/exports

# Local file storage (when no custom IFileService bean is defined)
export.storage.local-path=/var/app/exports

# Async thread pool
export.async.enabled=true
export.async.core-pool-size=4
export.async.max-pool-size=16
export.async.queue-capacity=100

# PDF conversion via LibreOffice (started lazily on first PDF export)
export.pdf.enabled=true
export.pdf.office-home=

# Default user fallback
export.default-user-id=system

# Excel appearance & localization
export.excel.sheet-name=Report
export.excel.row-column-title=#
export.excel.font-name=Arial
export.excel.right-to-left=false
export.excel.use-persian-dates=true
export.excel.landscape-column-threshold=8
export.excel.show-title-row=true
export.excel.title-row-height=60
export.excel.show-print-header=true
export.excel.header-title=
export.excel.header-subtitle=
export.excel.created-date-label=Created:
export.excel.show-print-footer=false
export.excel.footer-title=
export.excel.footer-subtitle=
```

## License

Licensed under the [MIT License](LICENSE).
