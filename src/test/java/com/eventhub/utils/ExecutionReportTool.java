package com.eventhub.utils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Adds the execution summary and chart to an existing TestNG results workbook. */
public final class ExecutionReportTool {

    private ExecutionReportTool() {
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 1) {
            throw new IllegalArgumentException("Usage: ExecutionReportTool <results-workbook.xlsx>");
        }
        Path report = Path.of(args[0]).toAbsolutePath();
        ExcelUtil.refreshReportFile(report);
        Path latest = report.resolveSibling("EventHub_TestResults_Latest.xlsx");
        if (!report.equals(latest)) {
            Files.copy(report, latest, StandardCopyOption.REPLACE_EXISTING);
        }
        System.out.println("Execution report updated: " + report);
    }
}
