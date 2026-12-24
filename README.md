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

Other available `ExportGenerator` methods are covered in the [Functional & Auto-Paginated Scenarios](#functional--auto-paginated-scenarios-recommended) section below.

### 3. List & Download via built-in endpoints

- `GET /api/v1/exports` — paginated list of the current user's exports (supports `name`, `reportName`, `moduleName`, `from`, `to`, `statusList`, `pageNumber`, `pageSize`, `sort`, `sortKey`)
- `GET /api/v1/exports/download/{fileName}` — downloads a `COMPLETED` export file

## Functional & Auto-Paginated Scenarios (Recommended)

The most powerful way to use `ExportGenerator` is to pass **functional interfaces / method references** from your existing query services instead of pre-loading rows into memory on the HTTP thread.

When you pass a retrieval function:
1. `requestExport(...)` immediately saves and returns a `PENDING` `ExportEntity` so your endpoint responds right away.
2. In the background (`@Async("exportTaskExecutor")`), `ExportGenerator` maps your filter, **automatically fetches all pages** (starting at 10,000 rows/page and scaling to 50,000 for large result sets), generates the `.xlsx` or `.pdf`, uploads it via `IFileService`, and updates the job status (`IN_PROGRESS` → `COMPLETED` or `FAILED`).

### Scenario A: Auto-Paginated Tabular Export (`generateExcelFunctional`)

Reuse an existing paginated search method directly via a method reference (`BiFunction<FilterModel, PageQueryParams, Page<T>>`) and a filter mapper (`Function<F, FilterModel>`):

```java
@Service
@RequiredArgsConstructor
public class OrderExportService {
    private final ExportGenerator exportGenerator;
    private final OrderQueryService orderQueryService; // existing search(OrderQuery, PageQueryParams) -> Page<OrderRowDto>
    private final OrderFilterMapper filterMapper;      // existing toQuery(OrderSearchRequest) -> OrderQuery

    public ExportEntity exportOrders(OrderSearchRequest filter, PageQueryParams pageParams) {
        ExportRequest request = ExportRequest.builder()
                .name("Orders Report")
                .title("Filtered Orders")
                .reportName("Orders")
                .moduleName("BILLING")
                .type(ExportType.EXCEL)
                .build();

        ExportEntity job = exportGenerator.requestExport(filter.getFromDate(), filter.getToDate(), request);

        // Runs asynchronously: maps filter, fetches every page automatically, builds & uploads file
        exportGenerator.generateExcelFunctional(
                orderQueryService::search,
                filterMapper::toQuery,
                filter,
                pageParams,
                job,
                OrderRowDto.class
        );
        return job;
    }
}
```

### Scenario B: Auto-Paginated Grouped Export (`generateGroupableExcelFunctional`)

Implement `Groupable` on your row DTO and `GroupableFilter` on your filter to automatically group paginated results under merged section banner rows:

```java
public class OrderRowDto implements Groupable {
    @ExcelField(name = "Order Code", order = 1)
    private String code;

    @ExcelField(name = "Department", order = 2)
    private String department;

    @Override
    public <F extends GroupableFilter> String getKey(F filter) {
        return department;
    }

    @Override
    public Map<String, Object> getGroupValue() {
        return Map.of("Department", department);
    }
}
```

```java
exportGenerator.generateGroupableExcelFunctional(
        orderQueryService::search,
        filterMapper::toQuery,
        groupableFilter,
        pageParams,
        job,
        OrderRowDto.class
);
```

If your query already returns grouped aggregates (or you don't want your DTO to implement `Groupable`), pass a custom mapping function (`Function<E, GroupData<T>>`) instead:

```java
exportGenerator.generateGroupableExcelFunctionalByCustomGroupFunction(
        departmentSummaryService::findPaged,
        pageParams,
        filterMapper::toQuery,
        filter,
        dept -> {
            GroupData<OrderRowDto> group = new GroupData<>(dept.getCode(), Map.of("Department", dept.getName()));
            group.setExportObject(Map.of("Department", dept.getName(), "Total", dept.getTotalAmount()));
            group.setItems(dept.getOrders());
            return group;
        },
        job,
        OrderRowDto.class
);
```

### Scenario C: Functional List & Single-Record Vertical Exports

- **Non-paginated query (`Function<F, List<T>>`):**
  ```java
  exportGenerator.generateExcelFunctionalByList(
          userQueryService::findAllByFilter,
          filter,
          job,
          UserReportDto.class
  );
  ```
- **Single-record vertical layout (`Function<FilterModel, T>` — renders `Field Name | Value` rows, ideal for invoices or profile summaries):**
  ```java
  exportGenerator.generateVerticalSingleRecordExcelFunctional(
          invoiceService::findDetailById,
          InvoiceFilter::getInvoiceId,
          filter,
          job,
          InvoiceSummaryDto.class
  );
  ```

### Choosing the Right `ExportGenerator` Method

| Method | Execution | Best For |
|---|---|---|
| `generateExcelFunctional` | Async | Large paginated datasets using an existing `Page<T>` search method |
| `generateGroupableExcelFunctional` | Async | Paginated datasets grouped under banner rows via `Groupable` |
| `generateGroupableExcelFunctionalByCustomGroupFunction` | Async | Paginated pre-grouped records mapped with a custom `Function<E, GroupData<T>>` |
| `generateExcelFunctionalByList` | Async | Non-paginated `Function<F, List<T>>` queries |
| `generateVerticalSingleRecordExcelFunctional` | Async | Single-record `Key \| Value` sheet fetched via `Function<FilterModel, T>` |
| `generateFromList` / `generateFromListSync` | Async / Sync | In-memory `List<T>` already available |
| `generateVerticalSingleRecordSync` | Sync | Single in-memory record (e.g., tests or synchronous jobs) |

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
