package io.github.amadi77.export.service.export;

import lombok.AllArgsConstructor;
import lombok.Data;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;

import java.util.List;

@Data
@AllArgsConstructor
public class ExcelProperties {
    private List<ExcelFieldMapping> fields;
    private Workbook workbook;
    private Sheet sheet;
    private CellStyle normalStyle;
    private CellStyle headerStyle;
    private CellStyle groupStyle;
    private int firstRowIndex;
}
