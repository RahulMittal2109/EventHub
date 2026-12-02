package com.eventhub.tests.web;

import com.eventhub.base.BaseTest;
import com.eventhub.config.ConfigReader;
import com.eventhub.pages.EventsPage;
import com.eventhub.pages.LoginPage;
import com.eventhub.utils.ExcelUtil;
import com.eventhub.utils.TestCaseId;
import org.testng.SkipException;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

public class LoginTests extends BaseTest {

    @DataProvider(name = "invalidLogins")
    public Object[][] invalidLogins() {
        // columns: TC ID, Scenario, Email, Password  (sheet LoginData)
        return ExcelUtil.readSheet(ConfigReader.get("testdata.file"), "LoginData");
    }

    @Test(description = "Login page loads with all fields")
    @TestCaseId("TC_LOGIN_001")
    public void loginPageLoads() {
        Assert.assertTrue(new LoginPage(driver).isLoaded(),
                "Email, password and submit button were not all visible");
    }

    @Test(description = "Login with valid credentials")
    @TestCaseId("TC_LOGIN_002")
    public void validLogin() {
        loginAsValidUser();
    }

    /** Covers TC_LOGIN_003, 004, 008, 012 and 013: one row per case in the LoginData sheet. */
    @Test(dataProvider = "invalidLogins", description = "Invalid login attempts from Excel")
    @TestCaseId
    public void invalidLogin(String tcId, String scenario, String email, String password) {
        LOG.info("Scenario {}: {}", tcId, scenario);
        LoginPage login = new LoginPage(driver);
        Assert.assertTrue(login.isLoaded(), "Login page did not load");
        login.login(email, password);
        Assert.assertFalse(login.isAlertPresent(), "A JavaScript alert fired for input: " + email);
        Assert.assertTrue(login.isRejected(), scenario + ": login was not rejected. URL: " + driver.getCurrentUrl());
    }

    @Test(description = "Login with both fields empty")
    @TestCaseId("TC_LOGIN_005")
    public void bothFieldsEmpty() {
        LoginPage login = new LoginPage(driver);
        Assert.assertTrue(login.isLoaded(), "Login page did not load");
        login.clickLogin();
        Assert.assertTrue(login.isRejected(), "Empty form was not rejected. URL: " + driver.getCurrentUrl());
    }

    @Test(description = "Login with empty email only")
    @TestCaseId("TC_LOGIN_006")
    public void emptyEmail() {
        LoginPage login = new LoginPage(driver);
        Assert.assertTrue(login.isLoaded(), "Login page did not load");
        login.enterPassword(ConfigReader.get("password")).clickLogin();
        Assert.assertTrue(login.isRejected(), "Empty email was not rejected. URL: " + driver.getCurrentUrl());
    }

    @Test(description = "Login with empty password only")
    @TestCaseId("TC_LOGIN_007")
    public void emptyPassword() {
        LoginPage login = new LoginPage(driver);
        Assert.assertTrue(login.isLoaded(), "Login page did not load");
        login.enterEmail(ConfigReader.get("email")).clickLogin();
        Assert.assertTrue(login.isRejected(), "Empty password was not rejected. URL: " + driver.getCurrentUrl());
    }

    @Test(description = "Password field is masked")
    @TestCaseId("TC_LOGIN_009")
    public void passwordIsMasked() {
        LoginPage login = new LoginPage(driver);
        Assert.assertTrue(login.isLoaded(), "Login page did not load");
        login.enterPassword("SomeSecret@1");
        Assert.assertEquals(login.passwordFieldType(), "password", "Password input is not type=password");
    }

    @Test(description = "Email with leading/trailing spaces")
    @TestCaseId("TC_LOGIN_010")
    public void emailWithSpaces() {
        LoginPage login = new LoginPage(driver);
        Assert.assertTrue(login.isLoaded(), "Login page did not load");
        login.login("  " + ConfigReader.get("email") + "  ", ConfigReader.get("password"));
        boolean loggedIn = login.waitUntilLoggedIn();
        boolean rejected = !loggedIn && login.isRejected();
        LOG.info("Padded email behaviour: loggedIn={}, rejected={}", loggedIn, rejected);
        Assert.assertTrue(loggedIn || rejected, "Application neither logged in nor showed a message");
    }

    @Test(description = "Enter key submits the login form")
    @TestCaseId("TC_LOGIN_014")
    public void enterKeySubmits() {
        LoginPage login = new LoginPage(driver);
        Assert.assertTrue(login.isLoaded(), "Login page did not load");
        login.enterEmail(ConfigReader.get("email")).enterPassword(ConfigReader.get("password"));
        login.pressEnterInPasswordField();
        Assert.assertTrue(login.waitUntilLoggedIn(), "Enter key did not submit the form");
    }

    @Test(description = "Session persists on page refresh")
    @TestCaseId("TC_LOGIN_018")
    public void sessionSurvivesRefresh() {
        loginAsValidUser();
        driver.navigate().refresh();
        new LoginPage(driver).waitForPageLoad();
        Assert.assertFalse(new LoginPage(driver).isOnLoginPage(),
                "Refresh sent the user back to login. URL: " + driver.getCurrentUrl());
    }

    @Test(description = "Protected page without login redirects to login")
    @TestCaseId("TC_LOGIN_019")
    public void protectedPageRequiresLogin() {
        String url = ConfigReader.get("base.url") + ConfigReader.get("protected.path");
        driver.get(url);
        LoginPage login = new LoginPage(driver);
        Assert.assertTrue(login.isLoaded() && login.isOnLoginPage(),
                "Opening " + url + " without login did not show the login page. URL: " + driver.getCurrentUrl()
                        + " (check protected.path in config.properties)");
    }

    @Test(description = "Logout ends the session")
    @TestCaseId("TC_LOGIN_020")
    public void logoutEndsSession() {
        EventsPage page = loginAsValidUser();
        if (!page.hasLogout()) {
            throw new SkipException("Logout control not found; update the logoutControl locator in EventsPage");
        }
        page.logout();
        LoginPage login = new LoginPage(driver);
        Assert.assertTrue(login.waitUntilOnLoginPage(), "After logout the user is not on the login page");
        driver.navigate().back();
        login.waitForPageLoad();
        Assert.assertTrue(login.isOnLoginPage() || login.isLoaded(),
                "Back button restored an authenticated page. URL: " + driver.getCurrentUrl());
    }
}
