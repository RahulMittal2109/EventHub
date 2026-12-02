package com.eventhub.listeners;

import com.eventhub.driver.DriverFactory;
import com.eventhub.utils.ExcelUtil;
import com.eventhub.utils.ScreenshotUtil;
import com.eventhub.utils.TestCaseId;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.ISuite;
import org.testng.ISuiteListener;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Path;

/**
 * Logs every test, takes a screenshot on failure and records Pass / Fail / Skip
 * (with a comment for Fail and Skip) in the results workbook.
 * Test cases that never run stay as "Not Executed".
 */
public class TestListener implements ISuiteListener, ITestListener {

    private static final Logger LOG = LogManager.getLogger(TestListener.class);
    private static final int MAX_COMMENT = 600;

    @Override
    public void onStart(ISuite suite) {
        try {
            Path file = ExcelUtil.initResultsFile();
            LOG.info("Suite '{}' started. Results workbook: {}", suite.getName(), file.toAbsolutePath());
        } catch (IOException e) {
            LOG.error("Could not create the results workbook: {}", e.getMessage());
        }
    }

    @Override
    public void onFinish(ISuite suite) {
        ExcelUtil.finish();
        LOG.info("Suite '{}' finished", suite.getName());
    }

    @Override
    public void onTestStart(ITestResult result) {
        LOG.info("START  {} [{}]", result.getMethod().getMethodName(), tcId(result));
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        LOG.info("PASS   {} [{}]", result.getMethod().getMethodName(), tcId(result));
        record(result, "Pass", "");
    }

    @Override
    public void onTestFailure(ITestResult result) {
        Throwable error = result.getThrowable();
        String id = tcId(result);
        String shot = ScreenshotUtil.capture(DriverFactory.getDriver(),
                result.getMethod().getMethodName() + (id.isEmpty() ? "" : "_" + id));
        LOG.error("FAIL   {} [{}]", result.getMethod().getMethodName(), id, error);
        String comment = brief(error) + (shot == null ? "" : " | Screenshot: " + shot);
        record(result, "Fail", comment);
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        Throwable reason = result.getThrowable();
        LOG.warn("SKIP   {} [{}] {}", result.getMethod().getMethodName(), tcId(result), brief(reason));
        record(result, "Skip", reason == null ? "Skipped" : "Skipped: " + brief(reason));
    }

    // ---------------------------------------------------------------------------

    private void record(ITestResult result, String status, String comment) {
        String id = tcId(result);
        if (id.isEmpty()) {
            LOG.warn("No TC ID for {}; add @TestCaseId to record it in Excel", result.getMethod().getMethodName());
            return;
        }
        ExcelUtil.updateResult(sheet(result), id, status, comment);
    }

    private static String tcId(ITestResult result) {
        Object[] params = result.getParameters();
        if (params != null && params.length > 0 && params[0] instanceof String first && first.startsWith("TC_")) {
            return first;
        }
        TestCaseId annotation = annotation(result);
        return annotation == null ? "" : annotation.value();
    }

    private static String sheet(ITestResult result) {
        TestCaseId annotation = annotation(result);
        return annotation == null ? "Functional_TC" : annotation.sheet();
    }

    private static TestCaseId annotation(ITestResult result) {
        Method method = result.getMethod().getConstructorOrMethod().getMethod();
        return method == null ? null : method.getAnnotation(TestCaseId.class);
    }

    private static String brief(Throwable error) {
        if (error == null) {
            return "";
        }
        String message = error.getMessage() == null ? error.getClass().getSimpleName()
                : error.getMessage().lines().findFirst().orElse("");
        return message.length() > MAX_COMMENT ? message.substring(0, MAX_COMMENT) + "..." : message;
    }
}
