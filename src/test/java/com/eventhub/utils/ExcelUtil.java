package com.eventhub.utils;

import com.eventhub.config.ConfigReader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xddf.usermodel.chart.AxisCrosses;
import org.apache.poi.xddf.usermodel.chart.AxisPosition;
import org.apache.poi.xddf.usermodel.chart.BarDirection;
import org.apache.poi.xddf.usermodel.chart.BarGrouping;
import org.apache.poi.xddf.usermodel.chart.ChartTypes;
import org.apache.poi.xddf.usermodel.chart.LegendPosition;
import org.apache.poi.xddf.usermodel.chart.XDDFChartData;
import org.apache.poi.xddf.usermodel.chart.XDDFCategoryAxis;
import org.apache.poi.xddf.usermodel.chart.XDDFChartLegend;
import org.apache.poi.xddf.usermodel.chart.XDDFDataSourcesFactory;
import org.apache.poi.xddf.usermodel.chart.XDDFNumericalDataSource;
import org.apache.poi.xddf.usermodel.chart.XDDFValueAxis;
import org.apache.poi.xddf.usermodel.chart.XDDFBarChartData;
import org.apache.poi.xssf.usermodel.XSSFChart;
import org.apache.poi.xssf.usermodel.XSSFClientAnchor;
import org.apache.poi.xssf.usermodel.XSSFDrawing;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Reads test data from Excel and writes execution status back to a per-run copy of the
 * master test case workbook. The master file is never modified.
 *
 * Status values: Pass, Fail, Skip, Not Executed.
 */
public final class ExcelUtil {

    private static final Logger LOG = LogManager.getLogger(ExcelUtil.class);
    private static final Object LOCK = new Object();
    private static final String[] SHEETS = {"Functional_TC", "API_TC"};
    private static final String[] STATUSES = {"Pass", "Fail", "Skip", "Not Executed"};
    private static final DataFormatter FORMATTER = new DataFormatter();

    private static volatile Path resultsFile;

    private ExcelUtil() {
    }

    // ------------------------------------------------------------------ results

    /** Copies the master workbook to a timestamped results file and resets every status. */
    public static Path initResultsFile() throws IOException {
        synchronized (LOCK) {
            Path master = Path.of(ConfigReader.get("testcases.master"));
            Path dir = Path.of(ConfigReader.get("results.dir"));
            Files.createDirectories(dir);
            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            resultsFile = dir.resolve("EventHub_TestResults_" + stamp + ".xlsx");
            Files.copy(master, resultsFile, StandardCopyOption.REPLACE_EXISTING);

            mutate(wb -> {
                for (String name : SHEETS) {
                    Sheet sheet = wb.getSheet(name);
                    if (sheet == null) {
                        continue;
                    }
                    Map<String, Integer> col = headerIndex(sheet.getRow(0));
                    for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                        Row row = sheet.getRow(r);
                        if (row == null || text(row.getCell(col.get("TC ID"))).isEmpty()) {
                            continue;
                        }
                        setText(row, col.get("Status"), "Not Executed");
                        setText(row, col.get("Comments"), "");
                        setText(row, col.get("Executed On"), "");
                    }
                }
            });
            return resultsFile;
        }
    }

    /** Writes status (and a comment for Fail/Skip) for one test case. */
    public static void updateResult(String sheetName, String tcId, String status, String comment) {
        if (resultsFile == null) {
            LOG.warn("Results workbook not initialised; cannot record {} for {}", status, tcId);
            return;
        }
        synchronized (LOCK) {
            try {
                mutate(wb -> {
                    Sheet sheet = wb.getSheet(sheetName);
                    if (sheet == null) {
                        LOG.warn("Sheet '{}' not found; cannot record {}", sheetName, tcId);
                        return;
                    }
                    Map<String, Integer> col = headerIndex(sheet.getRow(0));
                    for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                        Row row = sheet.getRow(r);
                        if (row == null || !tcId.equals(text(row.getCell(col.get("TC ID"))))) {
                            continue;
                        }
                        String existingStatus = text(row.getCell(col.get("Status")));
                        String existingComment = text(row.getCell(col.get("Comments")));
                        if ("Fail".equals(existingStatus) && !"Fail".equals(status)) {
                            // data-driven case: an earlier failing iteration must not be hidden by a later pass
                            return;
                        }
                        String finalComment = comment == null ? "" : comment;
                        if ("Fail".equals(existingStatus) && "Fail".equals(status) && !existingComment.isEmpty()) {
                            finalComment = existingComment + " || " + finalComment;
                        }
                        setText(row, col.get("Status"), status);
                        setText(row, col.get("Comments"), "Pass".equals(status) ? "" : finalComment);
                        setText(row, col.get("Executed On"),
                                LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MMM-yyyy HH:mm:ss")));
                        return;
                    }
                    LOG.warn("TC ID '{}' not found in sheet '{}'", tcId, sheetName);
                });
            } catch (IOException e) {
                LOG.error("Could not update results workbook for {}: {}", tcId, e.getMessage());
            }
        }
    }

    /** Saves a *_Latest.xlsx copy and logs the status totals for each sheet. */
    public static void finish() {
        if (resultsFile == null) {
            return;
        }
        synchronized (LOCK) {
            try {
                mutate(resultsFile, ExcelUtil::refreshSummaryAndChart);
                Files.copy(resultsFile, resultsFile.resolveSibling("EventHub_TestResults_Latest.xlsx"),
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                LOG.warn("Could not refresh EventHub_TestResults_Latest.xlsx (is it open in Excel?): {}", e.getMessage());
            }
            try (InputStream in = Files.newInputStream(resultsFile); Workbook wb = WorkbookFactory.create(in)) {
                for (String name : SHEETS) {
                    Sheet sheet = wb.getSheet(name);
                    if (sheet == null) {
                        continue;
                    }
                    int statusCol = headerIndex(sheet.getRow(0)).get("Status");
                    Map<String, Integer> counts = new LinkedHashMap<>();
                    for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                        Row row = sheet.getRow(r);
                        if (row != null) {
                            counts.merge(text(row.getCell(statusCol)), 1, Integer::sum);
                        }
                    }
                    LOG.info("Result summary [{}]: {}", name, counts);
                }
            } catch (IOException e) {
                LOG.error("Could not read results workbook: {}", e.getMessage());
            }
            LOG.info("Results workbook: {}", resultsFile.toAbsolutePath());
        }
    }

    /** Refreshes summary counts and the status chart in an existing results workbook. */
    public static void refreshReportFile(Path file) throws IOException {
        synchronized (LOCK) {
            mutate(file, ExcelUtil::refreshSummaryAndChart);
        }
    }

    // ---------------------------------------------------------------- test data

    /**
     * Reads a sheet into a TestNG DataProvider array. Row 1 is the header and is skipped.
     * ${EMAIL} and ${PASSWORD} are replaced from the configuration.
     */
    public static Object[][] readSheet(String file, String sheetName) {
        try (InputStream in = Files.newInputStream(Path.of(file)); Workbook wb = WorkbookFactory.create(in)) {
            Sheet sheet = wb.getSheet(sheetName);
            if (sheet == null) {
                throw new IllegalArgumentException("Sheet '" + sheetName + "' not found in " + file);
            }
            int cols = sheet.getRow(0).getLastCellNum();
            List<Object[]> rows = new ArrayList<>();
            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null || text(row.getCell(0)).isEmpty()) {
                    continue;
                }
                Object[] data = new Object[cols];
                for (int c = 0; c < cols; c++) {
                    data[c] = resolve(text(row.getCell(c)));
                }
                rows.add(data);
            }
            return rows.toArray(new Object[0][]);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + file, e);
        }
    }

    // ------------------------------------------------------------------ helpers

    private static void mutate(Consumer<Workbook> action) throws IOException {
        mutate(resultsFile, action);
    }

    private static void mutate(Path file, Consumer<Workbook> action) throws IOException {
        Workbook wb;
        try (InputStream in = Files.newInputStream(file)) {
            wb = WorkbookFactory.create(in);
        }
        try {
            action.accept(wb);
            wb.setForceFormulaRecalculation(true); // Summary sheet refreshes when opened in Excel
            try (OutputStream out = Files.newOutputStream(file)) {
                wb.write(out);
            }
        } finally {
            wb.close();
        }
    }

    private static void refreshSummaryAndChart(Workbook workbook) {
        Sheet summary = workbook.getSheet("Summary");
        if (summary == null) {
            return;
        }

        int[][] counts = new int[STATUSES.length][SHEETS.length];
        int[] totals = new int[SHEETS.length];
        int[] automated = new int[SHEETS.length];
        for (int s = 0; s < SHEETS.length; s++) {
            Sheet sheet = workbook.getSheet(SHEETS[s]);
            if (sheet == null || sheet.getRow(0) == null) {
                continue;
            }
            Map<String, Integer> columns = headerIndex(sheet.getRow(0));
            Integer idColumn = columns.get("TC ID");
            Integer statusColumn = columns.get("Status");
            Integer automatedColumn = columns.get("Automated");
            if (idColumn == null || statusColumn == null) {
                continue;
            }
            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null || text(row.getCell(idColumn)).isEmpty()) {
                    continue;
                }
                totals[s]++;
                if (automatedColumn != null && "Yes".equalsIgnoreCase(text(row.getCell(automatedColumn)))) {
                    automated[s]++;
                }
                String status = text(row.getCell(statusColumn));
                for (int i = 0; i < STATUSES.length; i++) {
                    if (STATUSES[i].equals(status)) {
                        counts[i][s]++;
                        break;
                    }
                }
            }
        }

        for (int i = 0; i < STATUSES.length; i++) {
            Row row = summary.getRow(i + 1);
            if (row == null) row = summary.createRow(i + 1);
            setText(row, 0, STATUSES[i]);
            setNumber(row, 1, counts[i][0]);
            setNumber(row, 2, counts[i][1]);
            setNumber(row, 3, counts[i][0] + counts[i][1]);
        }
        Row totalRow = summary.getRow(5);
        if (totalRow == null) totalRow = summary.createRow(5);
        setText(totalRow, 0, "Total");
        setNumber(totalRow, 1, totals[0]);
        setNumber(totalRow, 2, totals[1]);
        setNumber(totalRow, 3, totals[0] + totals[1]);

        Row passRateRow = summary.getRow(6);
        if (passRateRow == null) passRateRow = summary.createRow(6);
        setText(passRateRow, 0, "Pass %");
        for (int s = 0; s < SHEETS.length; s++) {
            double rate = totals[s] == 0 ? 0 : (double) counts[0][s] / totals[s];
            passRateRow.getCell(s + 1, Row.MissingCellPolicy.CREATE_NULL_AS_BLANK).setCellValue(rate);
        }
        passRateRow.getCell(3, Row.MissingCellPolicy.CREATE_NULL_AS_BLANK)
                .setCellValue(totals[0] + totals[1] == 0 ? 0
                        : (double) (counts[0][0] + counts[0][1]) / (totals[0] + totals[1]));

        Row automatedRow = summary.getRow(7);
        if (automatedRow == null) automatedRow = summary.createRow(7);
        setText(automatedRow, 0, "Automated cases");
        setNumber(automatedRow, 1, automated[0]);
        setNumber(automatedRow, 2, automated[1]);
        setNumber(automatedRow, 3, automated[0] + automated[1]);

        if (workbook instanceof XSSFWorkbook xssf) {
            refreshChart(xssf, counts);
        }
    }

    private static void refreshChart(XSSFWorkbook workbook, int[][] counts) {
        XSSFSheet summary = workbook.getSheet("Summary");
        for (int i = 0; i < STATUSES.length; i++) {
            Row row = summary.getRow(i + 10);
            if (row == null) row = summary.createRow(i + 10);
            setText(row, 0, STATUSES[i]);
            setNumber(row, 1, counts[i][0] + counts[i][1]);
        }
        XSSFDrawing drawing = summary.createDrawingPatriarch();
        if (!drawing.getCharts().isEmpty()) {
            return;
        }

        XSSFClientAnchor anchor = drawing.createAnchor(0, 0, 0, 0, 5, 0, 15, 18);
        XSSFChart chart = drawing.createChart(anchor);
        chart.setTitleText("EventHub Test Case Execution Status");
        chart.setTitleOverlay(false);
        XDDFChartLegend legend = chart.getOrAddLegend();
        legend.setPosition(LegendPosition.BOTTOM);

        XDDFCategoryAxis categoryAxis = chart.createCategoryAxis(AxisPosition.BOTTOM);
        categoryAxis.setTitle("Execution status");
        XDDFValueAxis valueAxis = chart.createValueAxis(AxisPosition.LEFT);
        valueAxis.setTitle("Test cases");
        valueAxis.setCrosses(AxisCrosses.AUTO_ZERO);

        CellRangeAddress categories = new CellRangeAddress(10, 13, 0, 0);
        CellRangeAddress values = new CellRangeAddress(10, 13, 1, 1);
        XDDFChartData data = chart.createData(ChartTypes.BAR, categoryAxis, valueAxis);
        XDDFBarChartData bars = (XDDFBarChartData) data;
        bars.setBarDirection(BarDirection.COL);
        bars.setBarGrouping(BarGrouping.CLUSTERED);
        XDDFNumericalDataSource<Double> countsSource = XDDFDataSourcesFactory
                .fromNumericCellRange(summary, values);
        XDDFChartData.Series series = data.addSeries(
                XDDFDataSourcesFactory.fromStringCellRange(summary, categories), countsSource);
        series.setTitle("Test cases", null);
        chart.plot(data);
    }

    private static void setNumber(Row row, int column, int value) {
        row.getCell(column, Row.MissingCellPolicy.CREATE_NULL_AS_BLANK).setCellValue(value);
    }

    private static Map<String, Integer> headerIndex(Row header) {
        Map<String, Integer> index = new HashMap<>();
        for (Cell cell : header) {
            index.put(text(cell), cell.getColumnIndex());
        }
        return index;
    }

    private static String text(Cell cell) {
        return cell == null ? "" : FORMATTER.formatCellValue(cell).trim();
    }

    private static void setText(Row row, int column, String value) {
        row.getCell(column, Row.MissingCellPolicy.CREATE_NULL_AS_BLANK).setCellValue(value);
    }

    private static String resolve(String value) {
        return value.replace("${EMAIL}", ConfigReader.get("email"))
                .replace("${PASSWORD}", ConfigReader.get("password"));
    }
}
