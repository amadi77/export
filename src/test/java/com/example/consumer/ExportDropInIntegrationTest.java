package com.example.consumer;

import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import io.github.amadi77.export.annotation.ExcelField;
import io.github.amadi77.export.dto.ExportRequest;
import io.github.amadi77.export.entity.ExportEntity;
import io.github.amadi77.export.enums.ExportEnum;
import io.github.amadi77.export.enums.ExportMapperType;
import io.github.amadi77.export.enums.ExportStatus;
import io.github.amadi77.export.enums.ExportType;
import io.github.amadi77.export.model.Groupable;
import io.github.amadi77.export.model.GroupableFilter;
import io.github.amadi77.export.model.PageQueryParams;
import io.github.amadi77.export.repository.ExportRepository;
import io.github.amadi77.export.service.export.ExportGenerator;

import java.io.ByteArrayInputStream;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
        classes = ConsumerApplication.class,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:export_test;DB_CLOSE_DELAY=-1",
                "spring.datasource.driverClassName=org.h2.Driver",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "export.async.enabled=false"
        }
)
@AutoConfigureMockMvc
class ExportDropInIntegrationTest {

    @TempDir
    static Path tempStorageDir;

    @DynamicPropertySource
    static void registerStoragePath(DynamicPropertyRegistry registry) {
        registry.add("export.storage.local-path", () -> tempStorageDir.toString());
    }

    @Autowired
    private ExportGenerator exportGenerator;

    @Autowired
    private ExportRepository exportRepository;

    @Autowired
    private ConsumerRepository consumerRepository;

    @Autowired
    private MockMvc mockMvc;

    enum OrderStatus implements ExportEnum {
        PAID("Paid");

        private final String label;

        OrderStatus(String label) {
            this.label = label;
        }

        @Override
        public String getValue() {
            return label;
        }
    }

    static class DummyFilter implements GroupableFilter {
    }

    static class OrderRow implements Groupable {
        @ExcelField(name = "Order Code", order = 1)
        private final String code;

        @ExcelField(name = "Department", order = 2)
        private final String department;

        @ExcelField(name = "Status", order = 5, needMappers = true, mapperType = ExportMapperType.ENUM)
        private final OrderStatus status;

        @ExcelField(name = "Order Date", order = 10, needMappers = true, mapperType = ExportMapperType.ISO_DATE)
        private final LocalDate orderDate;

        OrderRow(String code, String department, OrderStatus status, LocalDate orderDate) {
            this.code = code;
            this.department = department;
            this.status = status;
            this.orderDate = orderDate;
        }

        @Override
        public <F extends GroupableFilter> String getKey(F filter) {
            return department;
        }

        @Override
        public Map<String, Object> getGroupValue() {
            return Map.of("Department", department);
        }
    }

    @Test
    void consumerOwnEntityAndRepositoryContinueWorking() {
        ConsumerEntity saved = consumerRepository.save(new ConsumerEntity("hello"));
        assertThat(saved.getId()).isNotNull();
        assertThat(consumerRepository.findById(saved.getId())).isPresent();
    }

    @Test
    void endToEndTabularExportAndRestDownloadWorksZeroConfig() throws Exception {
        ExportRequest request = ExportRequest.builder()
                .name("Orders Report")
                .title("Monthly Orders")
                .reportName("Orders")
                .moduleName("BILLING")
                .type(ExportType.EXCEL)
                .build();

        ExportEntity entity = exportGenerator.requestExport(
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 1, 31),
                request
        );
        assertThat(entity.getId()).isNotNull();
        assertThat(entity.getStatus()).isEqualTo(ExportStatus.PENDING);

        List<OrderRow> rows = List.of(
                new OrderRow("ORD-1", "Engineering", OrderStatus.PAID, LocalDate.of(2025, 1, 10)),
                new OrderRow("ORD-2", "Finance", OrderStatus.PAID, LocalDate.of(2025, 1, 15))
        );
        exportGenerator.generateFromListSync(rows, entity, OrderRow.class);

        ExportEntity reloaded = exportRepository.findByFileName(entity.getFileName()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(ExportStatus.COMPLETED);
        assertThat(reloaded.getSize()).isGreaterThan(0L);

        // Verify list endpoint
        mockMvc.perform(get("/api/v1/exports").param("moduleName", "BILLING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].fileName").value(entity.getFileName()))
                .andExpect(jsonPath("$.content[0].status").value("COMPLETED"));

        // Verify download endpoint returns valid XLSX
        MvcResult downloadResult = mockMvc.perform(get("/api/v1/exports/download/{name}", entity.getFileName()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andReturn();

        byte[] xlsxBytes = downloadResult.getResponse().getContentAsByteArray();
        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(xlsxBytes))) {
            Sheet sheet = wb.getSheetAt(0);
            // Row 0: title, Row 1: header, Row 2: ORD-1, Row 3: ORD-2
            assertThat(sheet.getRow(0).getCell(0).getStringCellValue()).isEqualTo("Monthly Orders");
            assertThat(sheet.getRow(1).getCell(1).getStringCellValue()).isEqualTo("Order Code");
            assertThat(sheet.getRow(1).getCell(3).getStringCellValue()).isEqualTo("Status");
            assertThat(sheet.getRow(1).getCell(4).getStringCellValue()).isEqualTo("Order Date");
            assertThat(sheet.getRow(2).getCell(1).getStringCellValue()).isEqualTo("ORD-1");
            assertThat(sheet.getRow(2).getCell(3).getStringCellValue()).isEqualTo("Paid");
            assertThat(sheet.getRow(2).getCell(4).getStringCellValue()).isEqualTo("2025-01-10");
        }
    }

    @Test
    void groupableExportWorks() throws Exception {
        ExportRequest groupReq = ExportRequest.builder()
                .name("Grouped Orders")
                .title("Grouped Orders Title")
                .type(ExportType.EXCEL)
                .build();
        ExportEntity groupExport = exportGenerator.requestExport(null, null, groupReq);

        List<OrderRow> rows = List.of(
                new OrderRow("ORD-1", "Engineering", OrderStatus.PAID, LocalDate.of(2025, 2, 1)),
                new OrderRow("ORD-2", "Engineering", OrderStatus.PAID, LocalDate.of(2025, 2, 2))
        );
        exportGenerator.generateGroupableExcelFunctional(
                (filter, page) -> new PageImpl<>(rows),
                f -> f,
                new DummyFilter(),
                new PageQueryParams(),
                groupExport,
                OrderRow.class
        );

        ExportEntity completedGroup = exportRepository.findByFileName(groupExport.getFileName()).orElseThrow();
        assertThat(completedGroup.getStatus()).isEqualTo(ExportStatus.COMPLETED);

        try (var stream = exportGenerator.downloadExcel(completedGroup).inputStream();
             Workbook wb = new XSSFWorkbook(stream)) {
            Sheet sheet = wb.getSheetAt(0);
            // Row 0: title, Row 1: table header, Row 2: group banner, Row 3: ORD-1, Row 4: ORD-2
            assertThat(sheet.getRow(2).getCell(0).getStringCellValue()).contains("Department: Engineering");
            assertThat(sheet.getRow(3).getCell(1).getStringCellValue()).isEqualTo("ORD-1");
        }
    }

    @Test
    void verticalSingleRecordExportWorks() throws Exception {
        ExportRequest vertReq = ExportRequest.builder()
                .name("Single Order")
                .title("Order Summary")
                .type(ExportType.EXCEL)
                .build();
        ExportEntity vertExport = exportGenerator.requestExport(null, null, vertReq);
        OrderRow row = new OrderRow("ORD-1", "Engineering", OrderStatus.PAID, LocalDate.of(2025, 2, 1));
        exportGenerator.generateVerticalSingleRecordSync(row, vertExport, OrderRow.class);

        ExportEntity completedVert = exportRepository.findByFileName(vertExport.getFileName()).orElseThrow();
        assertThat(completedVert.getStatus()).isEqualTo(ExportStatus.COMPLETED);

        try (var stream = exportGenerator.downloadExcel(completedVert).inputStream();
             Workbook wb = new XSSFWorkbook(stream)) {
            Sheet sheet = wb.getSheetAt(0);
            assertThat(sheet.getRow(1).getCell(0).getStringCellValue()).isEqualTo("Order Code");
            assertThat(sheet.getRow(1).getCell(1).getStringCellValue()).isEqualTo("ORD-1");
        }
    }

    @Test
    void downloadingMissingOrPendingExportReturns404() throws Exception {
        mockMvc.perform(get("/api/v1/exports/download/does-not-exist.xlsx"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());

        ExportEntity pending = exportGenerator.requestExport(
                null,
                null,
                ExportRequest.builder().name("Pending Report").title("Pending Title").type(ExportType.EXCEL).build()
        );
        mockMvc.perform(get("/api/v1/exports/download/{name}", pending.getFileName()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }
}
