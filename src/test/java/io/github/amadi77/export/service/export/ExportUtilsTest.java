package io.github.amadi77.export.service.export;

import io.github.amadi77.export.annotation.ExcelField;
import io.github.amadi77.export.autoconfig.ExportProperties;
import io.github.amadi77.export.entity.ExportEntity;
import org.junit.jupiter.api.Test;

import java.lang.annotation.ElementType;
import java.lang.annotation.Target;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ExportUtilsTest {

    @Test
    void excelFieldAnnotationTargetsFieldsOnly() {
        Target target = ExcelField.class.getAnnotation(Target.class);
        assertThat(target.value()).containsExactly(ElementType.FIELD);
    }

    static class BaseDto {
        @ExcelField(name = "Base Field", order = 1)
        private String base;
    }

    static class ChildDto extends BaseDto {
        @ExcelField(name = "Third", order = 10)
        private String third;

        @ExcelField(name = "Second A", order = 5)
        private String secondA;

        @ExcelField(name = "Second B", order = 5)
        private String secondB;
    }

    @Test
    void getExcelFieldsHandlesInheritanceGapsAndDuplicateOrders() {
        List<ExcelFieldMapping> fields = ExportUtils.getExcelFields(ChildDto.class);
        assertThat(fields).hasSize(4);
        assertThat(fields.get(0).annotation().name()).isEqualTo("Base Field");
        assertThat(fields.get(3).annotation().name()).isEqualTo("Third");
    }

    @Test
    void getBasicExcelRespectsTitleSheetNameRtlAndLandscapeThreshold() throws Exception {
        ExportEntity entity = new ExportEntity();
        entity.setName("Sales");
        entity.setTitle("Q1 Sales");

        ExportProperties.ExcelConfigProperties config = new ExportProperties.ExcelConfigProperties();
        config.setSheetName("CustomSheet");
        config.setRightToLeft(true);
        config.setShowTitleRow(false);
        config.setLandscapeColumnThreshold(3); // 4 fields + 1 row-number col = 5 > 3 => landscape
        config.setShowPrintFooter(true);
        config.setFooterTitle("Confidential");

        ExcelProperties excel = ExportUtils.getBasicExcel(entity, ChildDto.class, config);
        try (var wb = excel.getWorkbook()) {
            assertThat(excel.getFirstRowIndex()).isZero();
            assertThat(excel.getSheet().getSheetName()).isEqualTo("CustomSheet");
            assertThat(excel.getSheet().isRightToLeft()).isTrue();
            assertThat(excel.getSheet().getPrintSetup().getLandscape()).isTrue();
            assertThat(excel.getSheet().getFooter().getCenter()).contains("Confidential");
        }
    }
}
