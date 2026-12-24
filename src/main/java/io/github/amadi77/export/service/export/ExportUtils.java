package io.github.amadi77.export.service.export;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Footer;
import org.apache.poi.ss.usermodel.Header;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.PageMargin;
import org.apache.poi.ss.usermodel.PrintSetup;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import io.github.amadi77.export.annotation.ExcelField;
import io.github.amadi77.export.autoconfig.ExportProperties;
import io.github.amadi77.export.entity.ExportEntity;
import io.github.amadi77.export.util.date.DateTimeMapper;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class ExportUtils {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter ISO_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private ExportUtils() {
    }

    public static ExcelProperties getBasicExcel(
            ExportEntity entity,
            Class<?> clazz,
            ExportProperties.ExcelConfigProperties config
    ) {
        ExportProperties.ExcelConfigProperties cfg = config != null ? config : new ExportProperties.ExcelConfigProperties();
        Workbook workbook = new XSSFWorkbook();
        String sheetName = (cfg.getSheetName() == null || cfg.getSheetName().isBlank()) ? "Report" : cfg.getSheetName();
        Sheet sheet = workbook.createSheet(sheetName);
        sheet.setRightToLeft(cfg.isRightToLeft());
        sheet.setMargin(PageMargin.TOP, 1.565);
        sheet.setMargin(PageMargin.LEFT, 0.3);
        sheet.setMargin(PageMargin.RIGHT, 0.3);
        sheet.setHorizontallyCenter(true);

        if (cfg.isShowPrintHeader()) {
            createPrintHeaderPage(entity, sheet, cfg);
        }
        if (cfg.isShowPrintFooter()) {
            createPrintFooterPage(sheet, cfg);
        }

        List<ExcelFieldMapping> excelFields = getExcelFields(clazz);
        // +1 for the row-number column
        setPrintSettings(sheet, excelFields.size() + 1, cfg.getLandscapeColumnThreshold());

        int firstRowIndex = 0;
        if (cfg.isShowTitleRow()) {
            int lastColumn = Math.max(1, excelFields.size());
            setTitle(entity.getTitle(), workbook, sheet, lastColumn, cfg);
            firstRowIndex = 1;
        }

        return new ExcelProperties(
                excelFields,
                workbook,
                sheet,
                createNormalStyle(workbook, cfg.getFontName()),
                createHeaderStyle(workbook, cfg.getFontName()),
                createGroupStyle(workbook, cfg.getFontName()),
                firstRowIndex
        );
    }

    public static void setTitle(
            String title,
            Workbook workbook,
            Sheet sheet,
            int lastColumnIndex,
            ExportProperties.ExcelConfigProperties cfg
    ) {
        Row row = sheet.createRow(0);
        row.setHeightInPoints(cfg.getTitleRowHeight());
        Cell mergedCell = row.createCell(0);
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setFontHeightInPoints((short) 11);
        font.setFontName(cfg.getFontName());
        style.setFont(font);
        style.setAlignment(cfg.isRightToLeft() ? HorizontalAlignment.RIGHT : HorizontalAlignment.LEFT);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setWrapText(true);
        DataFormat format = workbook.createDataFormat();
        style.setDataFormat(format.getFormat("@"));
        mergedCell.setCellStyle(style);
        mergedCell.setCellValue(title == null ? "" : title);
        if (lastColumnIndex > 0) {
            CellRangeAddress cellRangeAddress = new CellRangeAddress(0, 0, 0, lastColumnIndex);
            sheet.addMergedRegion(cellRangeAddress);
        }
    }

    private static void createPrintFooterPage(Sheet sheet, ExportProperties.ExcelConfigProperties cfg) {
        Footer footer = sheet.getFooter();
        StringBuilder center = new StringBuilder();
        if (hasText(cfg.getFooterTitle())) {
            center.append("&\"%s,%s\"&%s %s".formatted(cfg.getFontName(), "Bold", "11", cfg.getFooterTitle()));
        }
        if (hasText(cfg.getFooterSubtitle())) {
            if (!center.isEmpty()) {
                center.append("\n");
            }
            center.append("&\"%s,%s\"&%s %s".formatted(cfg.getFontName(), "normal", "11", cfg.getFooterSubtitle()));
        }
        if (!center.isEmpty()) {
            footer.setCenter(center.toString());
        }
    }

    private static void createPrintHeaderPage(
            ExportEntity entity,
            Sheet sheet,
            ExportProperties.ExcelConfigProperties cfg
    ) {
        Header header = sheet.getHeader();
        StringBuilder center = new StringBuilder();
        if (hasText(cfg.getHeaderTitle())) {
            center.append("&\"%s,%s\"&%s %s".formatted(cfg.getFontName(), "Bold", "13", cfg.getHeaderTitle()));
        }
        if (hasText(cfg.getHeaderSubtitle())) {
            if (!center.isEmpty()) {
                center.append("\n");
            }
            center.append("&\"%s,%s\"&%s %s".formatted(cfg.getFontName(), "normal", "11", cfg.getHeaderSubtitle()));
        }
        if (!center.isEmpty()) {
            header.setCenter(center.toString());
        }

        LocalDateTime created = entity.getCreated() != null ? entity.getCreated() : LocalDateTime.now();
        String formattedDate = cfg.isUsePersianDates()
                ? DateTimeMapper.convertLocalDateTimeToPersianDateStr(created)
                : ISO_DATE_FORMATTER.format(created);
        String dateText = (cfg.getCreatedDateLabel() != null ? cfg.getCreatedDateLabel() + " " : "")
                + formattedDate + " - " + created.toLocalTime().format(TIME_FORMATTER);

        String leftText = "&\"%s,%s\"&%s %s".formatted(cfg.getFontName(), "normal", "11", dateText)
                + "\n" + "&\"%s,%s\"&%s %s".formatted(cfg.getFontName(), "normal", "11", "&P / &N");
        header.setLeft(leftText);

        if (hasText(entity.getName())) {
            String rightText = "&\"%s,%s\"&%s %s".formatted(cfg.getFontName(), "Bold", "13", entity.getName());
            header.setRight(rightText);
        }
    }

    public static List<ExcelFieldMapping> getExcelFields(Class<?> clazz) {
        List<ExcelFieldMapping> mappings = new ArrayList<>();
        Class<?> current = clazz;
        while (current != null && current != Object.class) {
            for (Field field : current.getDeclaredFields()) {
                ExcelField annotation = field.getAnnotation(ExcelField.class);
                if (annotation != null) {
                    mappings.add(new ExcelFieldMapping(annotation, field));
                }
            }
            current = current.getSuperclass();
        }
        mappings.sort(Comparator.comparingInt(m -> m.annotation().order()));
        return mappings;
    }

    private static CellStyle createHeaderStyle(Workbook workbook, String fontName) {
        return createBorderedStyle(workbook, fontName, true);
    }

    private static CellStyle createGroupStyle(Workbook workbook, String fontName) {
        return createBorderedStyle(workbook, fontName, true);
    }

    private static CellStyle createNormalStyle(Workbook workbook, String fontName) {
        return createBorderedStyle(workbook, fontName, false);
    }

    private static CellStyle createBorderedStyle(Workbook workbook, String fontName, boolean bold) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(bold);
        font.setFontHeightInPoints((short) 11);
        font.setFontName(fontName);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);

        BorderStyle borderStyle = BorderStyle.THIN;
        IndexedColors borderColor = IndexedColors.GREY_40_PERCENT;
        style.setBorderTop(borderStyle);
        style.setTopBorderColor(borderColor.getIndex());
        style.setBorderBottom(borderStyle);
        style.setBottomBorderColor(borderColor.getIndex());
        style.setBorderRight(borderStyle);
        style.setRightBorderColor(borderColor.getIndex());
        style.setBorderLeft(borderStyle);
        style.setLeftBorderColor(borderColor.getIndex());
        return style;
    }

    private static void setPrintSettings(Sheet sheet, int maxColumns, int landscapeThreshold) {
        PrintSetup printSetup = sheet.getPrintSetup();
        printSetup.setLandscape(maxColumns > landscapeThreshold);
        sheet.setAutobreaks(true);
        sheet.setFitToPage(true);
        printSetup.setFitWidth((short) 1);
        printSetup.setFitHeight((short) 0);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
