package io.github.amadi77.export.service.export;

import io.github.amadi77.export.annotation.ExcelField;
import io.github.amadi77.export.autoconfig.ExportProperties;
import io.github.amadi77.export.dto.ExportRequest;
import io.github.amadi77.export.entity.ExportEntity;
import io.github.amadi77.export.enums.ExportEnum;
import io.github.amadi77.export.enums.ExportMapperType;
import io.github.amadi77.export.enums.ExportStatus;
import io.github.amadi77.export.enums.ExportType;
import io.github.amadi77.export.exception.ExportException;
import io.github.amadi77.export.model.GroupData;
import io.github.amadi77.export.model.PageQueryParams;
import io.github.amadi77.export.repository.ExportRepository;
import io.github.amadi77.export.security.CurrentUserProvider;
import io.github.amadi77.export.storage.FileResponse;
import io.github.amadi77.export.storage.IFileService;
import io.github.amadi77.export.storage.LocalFileStorageService;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.jodconverter.core.office.OfficeException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExportGeneratorTest {

    @TempDir
    Path tempDir;

    private IFileService fileService;
    private ExportRepository exportRepository;
    private ExcelToPdfService excelToPdfService;
    private CurrentUserProvider currentUserProvider;
    private ExportProperties properties;
    private ExportGenerator generator;

    @BeforeEach
    void setUp() {
        fileService = new LocalFileStorageService(tempDir.toString());
        exportRepository = mock(ExportRepository.class);
        when(exportRepository.save(any(ExportEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(exportRepository.saveAndFlush(any(ExportEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        excelToPdfService = mock(ExcelToPdfService.class);
        currentUserProvider = () -> "tester";
        properties = new ExportProperties();
        generator = new ExportGenerator(fileService, exportRepository, excelToPdfService, currentUserProvider, properties);
    }

    enum SampleEnum implements ExportEnum {
        ACTIVE("Active");

        private final String label;

        SampleEnum(String label) {
            this.label = label;
        }

        @Override
        public String getValue() {
            return label;
        }
    }

    static class AllMappersDto {
        @ExcelField(name = "Date", order = 1, needMappers = true, mapperType = ExportMapperType.DATE)
        private final LocalDate date;

        @ExcelField(name = "DateTime", order = 2, needMappers = true, mapperType = ExportMapperType.DATE_TIME)
        private final LocalDateTime dateTime;

        @ExcelField(name = "SqlDate", order = 3, needMappers = true, mapperType = ExportMapperType.DATE_SQL)
        private final Date sqlDate;

        @ExcelField(name = "IsoDate", order = 4, needMappers = true, mapperType = ExportMapperType.ISO_DATE)
        private final LocalDate isoDate;

        @ExcelField(name = "IsoDateTime", order = 5, needMappers = true, mapperType = ExportMapperType.ISO_DATE_TIME)
        private final LocalDateTime isoDateTime;

        @ExcelField(name = "DayOfWeek", order = 6, needMappers = true, mapperType = ExportMapperType.PERSIAN_DAY_OF_WEEK)
        private final Integer dayOfWeek;

        @ExcelField(name = "Enum", order = 7, needMappers = true, mapperType = ExportMapperType.ENUM)
        private final SampleEnum status;

        @ExcelField(name = "Nullable", order = 8)
        private final String nullableField;

        AllMappersDto(LocalDate date, LocalDateTime dateTime, Date sqlDate, LocalDate isoDate,
                      LocalDateTime isoDateTime, Integer dayOfWeek, SampleEnum status, String nullableField) {
            this.date = date;
            this.dateTime = dateTime;
            this.sqlDate = sqlDate;
            this.isoDate = isoDate;
            this.isoDateTime = isoDateTime;
            this.dayOfWeek = dayOfWeek;
            this.status = status;
            this.nullableField = nullableField;
        }
    }

    @Test
    void requestExportValidatesInputAndFormatsDateRange() {
        assertThatThrownBy(() -> generator.requestExport(null, null, null))
                .isInstanceOf(ExportException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.BAD_REQUEST);

        assertThatThrownBy(() -> generator.requestExport(null, null, ExportRequest.builder().name("NoType").build()))
                .isInstanceOf(ExportException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.BAD_REQUEST);

        assertThatThrownBy(() -> generator.requestExport(null, null, ExportRequest.builder().name("  ").type(ExportType.EXCEL).build()))
                .isInstanceOf(ExportException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.BAD_REQUEST);

        properties.getExcel().setUsePersianDates(false);
        ExportEntity entity = generator.requestExport(
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 1, 31),
                ExportRequest.builder().name("Sales").type(ExportType.PDF).build()
        );
        assertThat(entity.getFileName()).endsWith(".pdf");
        assertThat(entity.getReportName()).isEqualTo("Sales - 2025-01-01 to 2025-01-31");
        assertThat(entity.getTitle()).isEqualTo("");
        assertThat(entity.getUserId()).isEqualTo("tester");
        assertThat(entity.getStatus()).isEqualTo(ExportStatus.PENDING);
    }

    @Test
    void allMapperTypesAndNullFieldsAreRenderedCorrectly() throws Exception {
        properties.getExcel().setUsePersianDates(true);
        ExportEntity entity = generator.requestExport(
                null,
                null,
                ExportRequest.builder().name("Mappers").title("All Mappers").type(ExportType.EXCEL).build()
        );

        AllMappersDto row = new AllMappersDto(
                LocalDate.of(2025, 3, 21),
                LocalDateTime.of(2025, 3, 21, 14, 30, 5),
                Date.valueOf(LocalDate.of(2025, 3, 21)),
                LocalDate.of(2025, 3, 21),
                LocalDateTime.of(2025, 3, 21, 14, 30, 5),
                1,
                SampleEnum.ACTIVE,
                null
        );

        generator.generateFromListSync(List.of(row), entity, AllMappersDto.class);
        assertThat(entity.getStatus()).isEqualTo(ExportStatus.COMPLETED);

        try (var in = fileService.download(entity.getFileUrl()); Workbook wb = new XSSFWorkbook(in)) {
            Sheet sheet = wb.getSheetAt(0);
            Row dataRow = sheet.getRow(2);
            assertThat(dataRow.getCell(1).getStringCellValue()).isEqualTo("1404-01-01");
            assertThat(dataRow.getCell(2).getStringCellValue()).isEqualTo("1404/01/01 14:30:05");
            assertThat(dataRow.getCell(3).getStringCellValue()).isEqualTo("1404-01-01");
            assertThat(dataRow.getCell(4).getStringCellValue()).isEqualTo("2025-03-21");
            assertThat(dataRow.getCell(5).getStringCellValue()).isEqualTo("2025-03-21 14:30:05");
            assertThat(dataRow.getCell(6).getStringCellValue()).isEqualTo("شنبه");
            assertThat(dataRow.getCell(7).getStringCellValue()).isEqualTo("Active");
            assertThat(dataRow.getCell(8).getStringCellValue()).isEqualTo("-");
        }
    }

    @Test
    void marksJobFailedAndRecordsErrorMessageWhenUploadFails() {
        IFileService failingStorage = mock(IFileService.class);
        when(failingStorage.upload(any(File.class))).thenThrow(new RuntimeException("Disk full"));
        ExportGenerator failingGenerator = new ExportGenerator(
                failingStorage, exportRepository, excelToPdfService, currentUserProvider, properties
        );

        ExportEntity entity = failingGenerator.requestExport(
                null, null, ExportRequest.builder().name("Broken").type(ExportType.EXCEL).build()
        );
        failingGenerator.generateFromListSync(List.of(), entity, AllMappersDto.class);

        assertThat(entity.getStatus()).isEqualTo(ExportStatus.FAILED);
        assertThat(entity.getErrorMessage()).contains("Error while generating or uploading export file");
        assertThat(entity.getTotalTime()).isNotNull();
    }

    @Test
    void multiPageFunctionalExportFetchesAllPages() throws Exception {
        ExportEntity entity = generator.requestExport(
                null, null, ExportRequest.builder().name("Paged").title("Paged").type(ExportType.EXCEL).build()
        );

        AllMappersDto item1 = new AllMappersDto(null, null, null, null, null, null, SampleEnum.ACTIVE, "row-1");
        AllMappersDto item2 = new AllMappersDto(null, null, null, null, null, null, SampleEnum.ACTIVE, "row-2");

        generator.generateExcelFunctional(
                (filter, params) -> {
                    if (params.getPageNumber() == 0) {
                        return new PageImpl<>(List.of(item1), PageRequest.of(0, 1), 2);
                    }
                    return new PageImpl<>(List.of(item2), PageRequest.of(1, 1), 2);
                },
                f -> f,
                "filter",
                new PageQueryParams(),
                entity,
                AllMappersDto.class
        );

        assertThat(entity.getStatus()).isEqualTo(ExportStatus.COMPLETED);
        try (var in = fileService.download(entity.getFileUrl()); Workbook wb = new XSSFWorkbook(in)) {
            Sheet sheet = wb.getSheetAt(0);
            assertThat(sheet.getRow(2).getCell(8).getStringCellValue()).isEqualTo("row-1");
            assertThat(sheet.getRow(3).getCell(8).getStringCellValue()).isEqualTo("row-2");
        }
    }

    @Test
    void multiPageExportKeepsConsistentPageSizeAbove20PagesAndDoesNotMutateCallerParams() {
        ExportEntity entity = generator.requestExport(
                null, null, ExportRequest.builder().name("Large").title("Large").type(ExportType.EXCEL).build()
        );

        PageQueryParams callerParams = new PageQueryParams(3, 50, null, null);
        List<Integer> observedPageSizes = new java.util.ArrayList<>();
        List<Integer> observedPageNumbers = new java.util.ArrayList<>();
        AllMappersDto item = new AllMappersDto(null, null, null, null, null, null, SampleEnum.ACTIVE, "row");

        generator.generateExcelFunctional(
                (filter, params) -> {
                    observedPageSizes.add(params.getPageSize());
                    observedPageNumbers.add(params.getPageNumber());
                    // Simulate 25 total pages (1 item per page) to ensure pageSize never changes mid-iteration
                    return new PageImpl<>(List.of(item), PageRequest.of(params.getPageNumber(), 1), 25);
                },
                f -> f,
                "filter",
                callerParams,
                entity,
                AllMappersDto.class
        );

        assertThat(entity.getStatus()).isEqualTo(ExportStatus.COMPLETED);
        assertThat(observedPageNumbers).hasSize(25);
        assertThat(observedPageNumbers.get(0)).isZero();
        assertThat(observedPageNumbers.get(24)).isEqualTo(24);
        assertThat(observedPageSizes).containsOnly(10000);
        // Caller params remain untouched
        assertThat(callerParams.getPageNumber()).isEqualTo(3);
        assertThat(callerParams.getPageSize()).isEqualTo(50);
    }

    @Test
    void pdfExportDelegatesToExcelToPdfService() throws Exception {
        Path fakePdfPath = Files.createTempFile(tempDir, "converted-", ".pdf");
        Files.writeString(fakePdfPath, "%PDF-1.4");
        when(excelToPdfService.convertExcelToPdf(any(File.class))).thenReturn(fakePdfPath.toFile());

        ExportEntity entity = generator.requestExport(
                null, null, ExportRequest.builder().name("Invoice").type(ExportType.PDF).build()
        );
        generator.generateFromListSync(List.of(), entity, AllMappersDto.class);

        verify(excelToPdfService).convertExcelToPdf(any(File.class));
        assertThat(entity.getStatus()).isEqualTo(ExportStatus.COMPLETED);
        assertThat(entity.getFileUrl()).endsWith(".pdf");
        assertThat(entity.getSize()).isGreaterThan(0L);
    }

    @Test
    void excelToPdfServiceRejectsWhenDisabled() {
        ExportProperties.PdfProperties pdfProps = new ExportProperties.PdfProperties();
        pdfProps.setEnabled(false);
        ExcelToPdfService service = new ExcelToPdfService(pdfProps);

        assertThatThrownBy(() -> service.convertExcelToPdf(new File("dummy.xlsx")))
                .isInstanceOf(ExportException.class)
                .extracting("status")
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void excelToPdfServiceDeletesTempPdfWhenConversionFails() {
        List<File> createdTargets = new java.util.ArrayList<>();
        ExcelToPdfService failingService = new ExcelToPdfService(new ExportProperties.PdfProperties()) {
            @Override
            protected void ensureOfficeManagerStarted() {
                // no-op for unit test
            }

            @Override
            protected void executeConversion(File inputFile, File outputFile) throws OfficeException {
                createdTargets.add(outputFile);
                throw new OfficeException("LibreOffice crashed");
            }
        };

        assertThatThrownBy(() -> failingService.convertExcelToPdf(new File("dummy.xlsx")))
                .isInstanceOf(OfficeException.class);
        assertThat(createdTargets).hasSize(1);
        assertThat(createdTargets.get(0)).doesNotExist();
    }

    static class UtilDateDto {
        @ExcelField(name = "LegacyDate", order = 1, needMappers = true, mapperType = ExportMapperType.DATE_SQL)
        private final java.util.Date legacyDate;

        UtilDateDto(java.util.Date legacyDate) {
            this.legacyDate = legacyDate;
        }
    }

    @Test
    void handlesUtilDateNullGroupItemsAndNullExceptionMessages() throws Exception {
        // 1. java.util.Date with DATE_SQL mapper
        properties.getExcel().setUsePersianDates(false);
        ExportEntity dateEntity = generator.requestExport(
                null, null, ExportRequest.builder().name("UtilDate").title("UtilDate").type(ExportType.EXCEL).build()
        );
        java.util.Date utilDate = java.util.Date.from(
                LocalDate.of(2025, 3, 21).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant()
        );
        generator.generateFromListSync(List.of(new UtilDateDto(utilDate)), dateEntity, UtilDateDto.class);
        assertThat(dateEntity.getStatus()).isEqualTo(ExportStatus.COMPLETED);
        try (var in = fileService.download(dateEntity.getFileUrl()); Workbook wb = new XSSFWorkbook(in)) {
            assertThat(wb.getSheetAt(0).getRow(2).getCell(1).getStringCellValue()).isEqualTo("2025-03-21");
        }

        // 2. GroupData with null items list does not throw NPE
        ExportEntity groupEntity = generator.requestExport(
                null, null, ExportRequest.builder().name("NullGroupItems").title("NullGroupItems").type(ExportType.EXCEL).build()
        );
        generator.generateGroupableExcelFunctionalByCustomGroupFunction(
                (filter, params) -> new PageImpl<>(List.of("grp")),
                new PageQueryParams(),
                f -> f,
                "f",
                key -> {
                    GroupData<UtilDateDto> g = new GroupData<>();
                    g.setExportObject(java.util.Map.of("Group", key));
                    g.setItems(null);
                    return g;
                },
                groupEntity,
                UtilDateDto.class
        );
        assertThat(groupEntity.getStatus()).isEqualTo(ExportStatus.COMPLETED);

        // 3. Exception with null message falls back to exception class name
        ExportEntity nullMsgEntity = generator.requestExport(
                null, null, ExportRequest.builder().name("NullMsg").title("NullMsg").type(ExportType.EXCEL).build()
        );
        generator.generateExcelFunctionalByList(
                f -> {
                    throw new NullPointerException();
                },
                "f",
                nullMsgEntity,
                UtilDateDto.class
        );
        assertThat(nullMsgEntity.getStatus()).isEqualTo(ExportStatus.FAILED);
        assertThat(nullMsgEntity.getErrorMessage()).isEqualTo("NullPointerException");
    }
}
