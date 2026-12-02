package com.eventhub.tests.web;

import com.eventhub.base.BaseTest;
import com.eventhub.config.ConfigReader;
import com.eventhub.pages.LoginPage;
import com.eventhub.utils.TestCaseId;
import org.openqa.selenium.By;
import org.testng.Assert;
import org.testng.annotations.Test;

public class GeneralTests extends BaseTest {

    @Test(description = "Application page title")
    @TestCaseId("TC_GEN_001")
    public void pageTitleIsSet() {
        new LoginPage(driver).waitForPageLoad();
        String title = driver.getTitle();
        LOG.info("Page title: {}", title);
        Assert.assertTrue(title != null && title.contains("EventHub"),
                "Unexpected page title: '" + title + "'");
    }

    @Test(description = "Invalid URL shows 404 or redirects")
    @TestCaseId("TC_GEN_002")
    public void invalidUrlIsHandled() {
        driver.get(ConfigReader.get("base.url") + "/this-page-does-not-exist-xyz");
        new LoginPage(driver).waitForPageLoad();
        String body = driver.findElement(By.tagName("body")).getText().toLowerCase();
        LOG.info("Invalid URL landed on: {}", driver.getCurrentUrl());
        Assert.assertFalse(body.contains("exception") || body.contains("stack trace") || body.contains("whitelabel"),
                "Error page leaks technical details");
        Assert.assertFalse(body.isBlank() && driver.getCurrentUrl().contains("this-page-does-not-exist"),
                "Invalid URL produced a blank page");
    }
}
