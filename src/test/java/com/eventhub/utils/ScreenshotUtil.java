package com.eventhub.utils;

import com.eventhub.config.ConfigReader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class ScreenshotUtil {

    private static final Logger LOG = LogManager.getLogger(ScreenshotUtil.class);
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");

    private ScreenshotUtil() {
    }

    /** Saves a PNG and returns its absolute path, or null when no screenshot could be taken. */
    public static String capture(WebDriver driver, String name) {
        if (!(driver instanceof TakesScreenshot shooter)) {
            return null;
        }
        try {
            Path dir = Path.of(ConfigReader.get("screenshots.dir"));
            Files.createDirectories(dir);
            String file = name.replaceAll("[^a-zA-Z0-9_.-]", "_") + "_" + LocalDateTime.now().format(STAMP) + ".png";
            Path target = dir.resolve(file);
            Files.write(target, shooter.getScreenshotAs(OutputType.BYTES));
            LOG.info("Screenshot saved: {}", target.toAbsolutePath());
            return target.toAbsolutePath().toString();
        } catch (Exception e) {
            LOG.error("Could not take screenshot: {}", e.getMessage());
            return null;
        }
    }
}
