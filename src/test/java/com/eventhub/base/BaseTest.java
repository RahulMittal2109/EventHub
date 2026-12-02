package com.eventhub.base;

import com.eventhub.config.ConfigReader;
import com.eventhub.driver.DriverFactory;
import com.eventhub.pages.EventsPage;
import com.eventhub.pages.LoginPage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

/** Starts a fresh browser on the login page before each web test and closes it afterwards. */
public abstract class BaseTest {

    protected static final Logger LOG = LogManager.getLogger(BaseTest.class);
    protected WebDriver driver;

    @BeforeMethod(alwaysRun = true)
    public void setUp() {
        driver = DriverFactory.init();
        String url = ConfigReader.get("base.url") + ConfigReader.get("login.path");
        LOG.info("Opening {}", url);
        driver.get(url);
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown() {
        DriverFactory.quit();
    }

    /** Logs in with the configured account and returns the page that follows. */
    protected EventsPage loginAsValidUser() {
        LoginPage login = new LoginPage(driver);
        Assert.assertTrue(login.isLoaded(), "Login page did not load. URL: " + driver.getCurrentUrl());
        login.login(ConfigReader.get("email"), ConfigReader.get("password"));
        Assert.assertTrue(login.waitUntilLoggedIn(),
                "Valid login did not leave the login page. URL: " + driver.getCurrentUrl());
        return new EventsPage(driver);
    }
}
