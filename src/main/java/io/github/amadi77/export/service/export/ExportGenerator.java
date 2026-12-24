package io.github.amadi77.export.service.export;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.scheduling.annotation.Async;
import io.github.amadi77.export.annotation.ExcelField;
import io.github.amadi77.export.autoconfig.ExportProperties;
import io.github.amadi77.export.dto.ExportExcelResponse;
import io.github.amadi77.export.dto.ExportRequest;
import io.github.amadi77.export.entity.ExportEntity;
import io.github.amadi77.export.enums.ExportEnum;
import io.github.amadi77.export.enums.ExportStatus;
import io.github.amadi77.export.enums.ExportType;
import io.github.amadi77.export.exception.ExportException;
import io.github.amadi77.export.model.GroupData;
import io.github.amadi77.export.model.Groupable;
import io.github.amadi77.export.model.GroupableFilter;
import io.github.amadi77.export.model.PageQueryParams;
import io.github.amadi77.export.repository.ExportRepository;
import io.github.amadi77.export.security.CurrentUserProvider;
import io.github.amadi77.export.storage.FileResponse;
import io.github.amadi77.export.storage.IFileService;
import io.github.amadi77.export.util.GroupDataUtil;
import io.github.amadi77.export.util.date.DateTimeMapper;
import io.github.amadi77.export.util.date.PersianDateUtil;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
public class ExportGenerator {

    private static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter ISO_DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter TIME_ONLY = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final int FALLBACK_COLUMN_WIDTH = 20 * 256;

    private final IFileService fileService;
    private final ExportRepository exportRepository;
    private final ExcelToPdfService excelToPdfService;
    private final CurrentUserProvider currentUserProvider;
    private final ExportProperties properties;

    public ExportEntity requestExport(LocalDate from, LocalDate to, ExportRequest exportRequest) {
        if (exportRequest == null
                || exportRequest.getType() == null
                || exportRequest.getName() == null
                || exportRequest.getName().isBlank()) {
            throw ExportException.badRequest("ExportRequest name and export type must not be null or blank");
        }

        String baseReportName = exportRequest.getReportName() != null
                ? exportRequest.getReportName()
                : exportRequest.getName();

        String reportName = formatReportName(baseReportName, from, to);

        ExportEntity entity = new ExportEntity();
        entity.setFileName(UUID.randomUUID() + "." + exportRequest.getType().getExtension());
        entity.setReportName(reportName);
        entity.setCreated(LocalDateTime.now());
        entity.setStatus(ExportStatus.PENDING);
        entity.setUserId(currentUserProvider.getCurrentUserId());
        entity.setName(exportRequest.getName());
        entity.setTitle(exportRequest.getTitle() != null ? exportRequest.getTitle() : "");
        entity.setModuleName(exportRequest.getModuleName());
        entity.setType(exportRequest.getType());

        return exportRepository.save(entity);
    }

    @Async("exportTaskExecutor")
    public <T> void generateFromList(List<T> items, ExportEntity export, Class<T> clazz) {
        generateFromListSync(items, export, clazz);
    }

    public <T> ExportEntity generateFromListSync(List<T> items, ExportEntity export, Class<T> clazz) {
        doGenerateAndHandleExportStatus(export, () -> {
            GroupData<T> groupData = new GroupData<>();
            groupData.setExportObject(Map.of());
            groupData.setItems(items != null ? items : List.of());
            generateFile(export, new PageImpl<>(List.of(groupData)), clazz);
        });
        return export;
    }

    public <T> ExportEntity generateVerticalSingleRecordSync(T record, ExportEntity export, Class<T> clazz) {
        doGenerateAndHandleExportStatus(export, () -> generateVerticalSingleRecordFile(export, record, clazz));
        return export;
    }

    @Async("exportTaskExecutor")
    public <T, F> void generateExcelFunctionalByList(
            Function<F, List<T>> function,
            F filter,
            ExportEntity export,
            Class<T> clazz
    ) {
        doGenerateAndHandleExportStatus(export, () -> {
            List<T> result = function.apply(filter);
            GroupData<T> groupData = new GroupData<>();
            groupData.setExportObject(Map.of());
            groupData.setItems(result != null ? result : List.of());
            PageImpl<GroupData<T>> groupDataPage = new PageImpl<>(List.of(groupData));
            generateFile(export, groupDataPage, clazz);
        });
    }

    @Async("exportTaskExecutor")
    public <T, F, FilterModel> void generateVerticalSingleRecordExcelFunctional(
            Function<FilterModel, T> function,
            Function<F, FilterModel> filterMapper,
            F filter,
            ExportEntity export,
            Class<T> clazz
    ) {
        doGenerateAndHandleExportStatus(export, () -> {
            FilterModel filterModel = filterMapper.apply(filter);
            T result = function.apply(filterModel);
            generateVerticalSingleRecordFile(export, result, clazz);
        });
    }

    @Async("exportTaskExecutor")
    public <T, F, FilterModel> void generateExcelFunctional(
            BiFunction<FilterModel, PageQueryParams, Page<T>> retrievalFunction,
            Function<F, FilterModel> filterMapper,
            F filter,
            PageQueryParams pageQueryParams,
            ExportEntity export,
            Class<T> clazz
    ) {
        doGenerateAndHandleExportStatus(export, () -> {
            List<T> items = fetchAllPages(retrievalFunction, filterMapper.apply(filter), pageQueryParams);
            GroupData<T> groupData = new GroupData<>();
            groupData.setExportObject(Map.of());
            groupData.setItems(items);
            PageImpl<GroupData<T>> groupDataPage = new PageImpl<>(List.of(groupData));
            generateFile(export, groupDataPage, clazz);
        });
    }

    @Async("exportTaskExecutor")
    public <T extends Groupable, F extends GroupableFilter, FilterModel> void generateGroupableExcelFunctional(
            BiFunction<FilterModel, PageQueryParams, Page<T>> retrievalFunction,
            Function<F, FilterModel> filterMapper,
            F filter,
            PageQueryParams pageQueryParams,
            ExportEntity export,
            Class<T> clazz
    ) {
        doGenerateAndHandleExportStatus(export, () -> {
            List<T> items = fetchAllPages(retrievalFunction, filterMapper.apply(filter), pageQueryParams);
            PageImpl<T> finalPageResult = new PageImpl<>(items);
            PageImpl<GroupData<T>> groupData = GroupDataUtil.groupFromPageSet(finalPageResult, filter);
            generateFile(export, groupData, clazz);
        });
    }

    @Async("exportTaskExecutor")
    public <T, F, FilterModel, E> void generateGroupableExcelFunctionalByCustomGroupFunction(
            BiFunction<FilterModel, PageQueryParams, Page<E>> retrievalFunction,
            PageQueryParams pageQueryParams,
            Function<F, FilterModel> filterMapper,
            F filter,
            Function<E, GroupData<T>> customGroupFunction,
            ExportEntity export,
            Class<T> clazz
    ) {
        doGenerateAndHandleExportStatus(export, () -> {
            List<E> items = fetchAllPages(retrievalFunction, filterMapper.apply(filter), pageQueryParams);
            List<GroupData<T>> groupDataList = new LinkedList<>();
            for (E item : items) {
                groupDataList.add(customGroupFunction.apply(item));
            }
            PageImpl<GroupData<T>> groupData = new PageImpl<>(groupDataList);
            generateFile(export, groupData, clazz);
        });
    }

    public ExportExcelResponse downloadExcel(ExportEntity entity) {
        String fileUrl = entity.getFileUrl();
        entity.setLastDownloaded(LocalDateTime.now());
        exportRepository.save(entity);
        return new ExportExcelResponse(fileService.download(fileUrl), entity.getFileName());
    }

    private <T, FilterModel> List<T> fetchAllPages(
            BiFunction<FilterModel, PageQueryParams, Page<T>> retrievalFunction,
            FilterModel filterModel,
            PageQueryParams pageQueryParams
    ) {
        PageQueryParams params = new PageQueryParams();
        if (pageQueryParams != null) {
            params.setSort(pageQueryParams.getSort());
            if (pageQueryParams.getSortKey() != null) {
                params.setSortKey(new LinkedHashSet<>(pageQueryParams.getSortKey()));
            }
        }
        params.setPageSize(10000);
        params.setPageNumber(0);

        Page<T> result = retrievalFunction.apply(filterModel, params);
        if (result == null) {
            return List.of();
        }
        List<T> items = new LinkedList<>(result.getContent());
        int pageNumber = 2;
        while (result.hasNext()) {
            params.setPageNumber(params.getPageNumber() + 1);
            result = retrievalFunction.apply(filterModel, params);
            if (result == null) {
                break;
            }
            log.info("Fetched export page {} of {}", pageNumber++, result.getTotalPages());
            items.addAll(result.getContent());
        }
        return items;
    }

    private void doGenerateAndHandleExportStatus(ExportEntity export, Runnable runnable) {
        export.setStatus(ExportStatus.IN_PROGRESS);
        export.setErrorMessage(null);
        exportRepository.saveAndFlush(export);
        long startTime = System.currentTimeMillis();
        try {
            runnable.run();
        } catch (Exception e) {
            log.error("Export generation failed for file={}", export.getFileName(), e);
            export.setStatus(ExportStatus.FAILED);
            String message = e.getMessage();
            export.setErrorMessage((message != null && !message.isBlank()) ? message : e.getClass().getSimpleName());
        } finally {
            long elapsed = System.currentTimeMillis() - startTime;
            log.info("Export {} finished with status {} in {} ms", export.getFileName(), export.getStatus(), elapsed);
            export.setTotalTime(elapsed);
            exportRepository.saveAndFlush(export);
        }
    }

    private <T> void generateFile(ExportEntity entity, PageImpl<GroupData<T>> groupData, Class<T> clazz) {
        log.info("Starting tabular export generation for {}", entity.getFileName());
        ExportProperties.ExcelConfigProperties excelConfig = properties.getExcel();
        ExcelProperties basicExcel = ExportUtils.getBasicExcel(entity, clazz, excelConfig);
        try {
            int rowNumber = basicExcel.getFirstRowIndex();
            Row headerRow = createTableHeaderRow(rowNumber++, basicExcel.getSheet());
            createCell(0, headerRow, basicExcel.getHeaderStyle()).setCellValue(excelConfig.getRowColumnTitle());

            List<ExcelFieldMapping> fields = basicExcel.getFields();
            for (int col = 0; col < fields.size(); col++) {
                createCell(col + 1, headerRow, basicExcel.getHeaderStyle())
                        .setCellValue(fields.get(col).annotation().name());
            }

            int groupCount = 1;
            for (GroupData<T> eachGroup : groupData.getContent()) {
                if (eachGroup == null) {
                    continue;
                }
                if (eachGroup.getExportObject() != null && !eachGroup.getExportObject().isEmpty()) {
                    log.debug("Writing group {} of {}", groupCount++, groupData.getContent().size());
                    rowNumber = createGroupDataRow(
                            eachGroup,
                            rowNumber,
                            basicExcel.getSheet(),
                            basicExcel.getGroupStyle(),
                            fields.size()
                    );
                }
                rowNumber = fillCells(
                        eachGroup,
                        basicExcel.getSheet(),
                        rowNumber,
                        fields,
                        basicExcel.getNormalStyle(),
                        excelConfig.isUsePersianDates()
                );
            }

            setColumnSizeAuto(basicExcel);
            writeAndUpload(entity, basicExcel);
        } catch (ExportException e) {
            closeQuietly(basicExcel);
            throw e;
        } catch (Exception e) {
            closeQuietly(basicExcel);
            throw new ExportException("Failed to generate tabular export file: " + entity.getFileName(), e);
        }
    }

    private <T> void generateVerticalSingleRecordFile(ExportEntity entity, T result, Class<T> clazz) {
        log.info("Starting vertical single-record export generation for {}", entity.getFileName());
        ExportProperties.ExcelConfigProperties excelConfig = properties.getExcel();
        ExcelProperties basicExcel = ExportUtils.getBasicExcel(entity, clazz, excelConfig);
        try {
            int rowNumber = basicExcel.getFirstRowIndex();
            for (ExcelFieldMapping mapping : basicExcel.getFields()) {
                Field field = mapping.field();
                ExcelField excelField = mapping.annotation();
                field.setAccessible(true);
                Row row = createNormalRow(rowNumber++, basicExcel.getSheet());
                createCell(0, row, basicExcel.getNormalStyle())
                        .setCellValue(excelField.name() == null ? "-" : excelField.name());
                fillCellAndMapIfNeed(
                        basicExcel.getNormalStyle(),
                        result,
                        excelField,
                        field,
                        1,
                        row,
                        excelConfig.isUsePersianDates()
                );
            }
            setColumnSizeAuto(basicExcel);
            writeAndUpload(entity, basicExcel);
        } catch (ExportException e) {
            closeQuietly(basicExcel);
            throw e;
        } catch (Exception e) {
            closeQuietly(basicExcel);
            throw new ExportException("Failed to generate vertical export file: " + entity.getFileName(), e);
        }
    }

    private void setColumnSizeAuto(ExcelProperties basicExcel) {
        Sheet sheet = basicExcel.getSheet();
        Row headerRow = sheet.getRow(basicExcel.getFirstRowIndex());
        if (headerRow == null) {
            return;
        }
        int cellCount = headerRow.getPhysicalNumberOfCells();
        for (int i = 0; i < cellCount; i++) {
            try {
                sheet.autoSizeColumn(i);
                int currentWidth = sheet.getColumnWidth(i);
                int extraWidth = 2 * 256;
                sheet.setColumnWidth(i, Math.min(currentWidth + extraWidth, 255 * 256));
            } catch (Throwable t) {
                log.debug("Column auto-sizing fallback for column {}: {}", i, t.getMessage());
                sheet.setColumnWidth(i, FALLBACK_COLUMN_WIDTH);
            }
        }
    }

    private void writeAndUpload(ExportEntity entity, ExcelProperties basicExcel) throws IOException {
        File tempExcelFile = Files.createTempFile("export-", ".xlsx").toFile();
        File pdfTempFile = null;
        try {
            try (OutputStream fileOut = new FileOutputStream(tempExcelFile)) {
                basicExcel.getWorkbook().write(fileOut);
            } finally {
                closeQuietly(basicExcel);
            }

            if (entity.getType() == ExportType.EXCEL) {
                FileResponse response = fileService.upload(tempExcelFile);
                entity.setSize(Files.size(tempExcelFile.toPath()));
                entity.setFileUrl(response.fileName());
            } else if (entity.getType() == ExportType.PDF) {
                pdfTempFile = excelToPdfService.convertExcelToPdf(tempExcelFile);
                FileResponse response = fileService.upload(pdfTempFile);
                entity.setSize(Files.size(pdfTempFile.toPath()));
                entity.setFileUrl(response.fileName());
            } else {
                throw ExportException.badRequest("Unsupported export type: " + entity.getType());
            }

            entity.setCreated(LocalDateTime.now());
            entity.setStatus(ExportStatus.COMPLETED);
            exportRepository.save(entity);
            log.info("Uploaded export file {}", entity.getFileName());
        } catch (ExportException e) {
            throw e;
        } catch (Exception e) {
            throw new ExportException("Error while generating or uploading export file: " + entity.getFileName(), e);
        } finally {
            deleteQuietly(tempExcelFile);
            deleteQuietly(pdfTempFile);
        }
    }

    private String formatReportName(String baseReportName, LocalDate from, LocalDate to) {
        String safeName = baseReportName != null ? baseReportName : "Report";
        if (from == null && to == null) {
            return safeName;
        }
        boolean usePersian = properties.getExcel().isUsePersianDates();
        String fromStr = from == null ? "" : (usePersian
                ? DateTimeMapper.convertLocalDateToPersianDateStrWithDelimiter(from, "/")
                : ISO_DATE.format(from));
        String toStr = to == null ? "" : (usePersian
                ? DateTimeMapper.convertLocalDateToPersianDateStrWithDelimiter(to, "/")
                : ISO_DATE.format(to));
        return "%s - %s to %s".formatted(safeName, fromStr, toStr);
    }

    private static <T> int createGroupDataRow(
            GroupData<T> eachGroup,
            int rowNumber,
            Sheet sheet,
            CellStyle groupStyle,
            int headerLength
    ) {
        Row groupRow = createTableHeaderRow(rowNumber++, sheet);
        groupRow.setRowStyle(groupStyle);
        String groupedValue = eachGroup.getExportObject().entrySet().stream()
                .map(item -> "%s: %s".formatted(item.getKey(), item.getValue()))
                .collect(Collectors.joining(" - "));

        if (headerLength > 0) {
            CellRangeAddress cellRangeAddress = new CellRangeAddress(rowNumber - 1, rowNumber - 1, 0, headerLength);
            sheet.addMergedRegion(cellRangeAddress);
        }

        Cell mergedCell = createCell(0, groupRow, groupStyle);
        mergedCell.setCellValue(groupedValue);
        return rowNumber;
    }

    private static <T> int fillCells(
            GroupData<T> eachGroup,
            Sheet sheet,
            int rowNumber,
            List<ExcelFieldMapping> fieldMappings,
            CellStyle normalStyle,
            boolean usePersianDates
    ) throws IllegalAccessException {
        if (eachGroup == null || eachGroup.getItems() == null) {
            return rowNumber;
        }
        int indexInGroup = 1;
        for (T eachItem : eachGroup.getItems()) {
            Row itemRow = createNormalRow(rowNumber++, sheet);
            int col = 0;
            createCell(col++, itemRow, normalStyle).setCellValue(indexInGroup++);
            for (ExcelFieldMapping mapping : fieldMappings) {
                Field field = mapping.field();
                ExcelField excelField = mapping.annotation();
                field.setAccessible(true);
                fillCellAndMapIfNeed(normalStyle, eachItem, excelField, field, col++, itemRow, usePersianDates);
            }
        }
        return rowNumber;
    }

    private static <T> void fillCellAndMapIfNeed(
            CellStyle normalStyle,
            T item,
            ExcelField excelField,
            Field field,
            int colIndex,
            Row row,
            boolean usePersianDates
    ) throws IllegalAccessException {
        Object rawValue = item != null ? field.get(item) : null;
        if (rawValue == null) {
            createCell(colIndex, row, normalStyle).setCellValue("-");
            return;
        }
        if (!excelField.needMappers()) {
            createCell(colIndex, row, normalStyle).setCellValue(rawValue.toString());
            return;
        }
        Object mapped = switch (excelField.mapperType()) {
            case DATE -> {
                LocalDate d = (LocalDate) rawValue;
                yield usePersianDates
                        ? DateTimeMapper.convertLocalDateToPersianDateStrWithDelimiter(d, "-")
                        : ISO_DATE.format(d);
            }
            case DATE_TIME -> {
                LocalDateTime dt = (LocalDateTime) rawValue;
                yield usePersianDates
                        ? DateTimeMapper.convertLocalDateTimeToPersianDateStrWithDelimiter(dt, "/")
                        + " " + dt.toLocalTime().format(TIME_ONLY)
                        : ISO_DATE_TIME.format(dt);
            }
            case DATE_SQL -> {
                LocalDate d = switch (rawValue) {
                    case Date sqlDate -> sqlDate.toLocalDate();
                    case java.util.Date utilDate -> utilDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
                    case LocalDate localDate -> localDate;
                    default -> throw ExportException.badRequest(
                            "Unsupported value type for DATE_SQL mapper: " + rawValue.getClass().getName());
                };
                yield usePersianDates
                        ? DateTimeMapper.convertLocalDateToPersianDateStrWithDelimiter(d, "-")
                        : ISO_DATE.format(d);
            }
            case ISO_DATE -> ISO_DATE.format((LocalDate) rawValue);
            case ISO_DATE_TIME -> ISO_DATE_TIME.format((LocalDateTime) rawValue);
            case ENUM -> rawValue instanceof ExportEnum exportEnum ? exportEnum.getValue() : rawValue.toString();
            case PERSIAN_DAY_OF_WEEK -> rawValue instanceof Integer day
                    ? PersianDateUtil.getPersianDayOfWeekString(day)
                    : null;
            case NONE -> rawValue.toString();
        };
        createCell(colIndex, row, normalStyle).setCellValue(mapped == null ? "-" : mapped.toString());
    }

    private static Row createTableHeaderRow(int rowNumber, Sheet sheet) {
        Row headerRow = sheet.createRow(rowNumber);
        headerRow.setHeightInPoints(30);
        return headerRow;
    }

    private static Row createNormalRow(int rowNumber, Sheet sheet) {
        Row row = sheet.createRow(rowNumber);
        row.setHeightInPoints(25);
        return row;
    }

    private static Cell createCell(int cellNumber, Row row, CellStyle style) {
        Cell cell = row.createCell(cellNumber);
        cell.setCellStyle(style);
        return cell;
    }

    private static void closeQuietly(ExcelProperties excelProperties) {
        if (excelProperties != null && excelProperties.getWorkbook() != null) {
            try {
                excelProperties.getWorkbook().close();
            } catch (IOException ignored) {
            }
        }
    }

    private static void deleteQuietly(File file) {
        if (file != null && file.exists()) {
            try {
                Files.deleteIfExists(file.toPath());
            } catch (IOException ignored) {
            }
        }
    }
}
