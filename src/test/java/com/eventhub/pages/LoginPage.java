package com.eventhub.pages;

import com.eventhub.config.ConfigReader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.NoAlertPresentException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.util.List;

/**
 * Login page. The locators use common attribute patterns because the page is rendered by
 * JavaScript and could not be inspected while writing this. If a test reports "element not
 * found", open the page in Chrome DevTools and tighten the locator below.
 */
public class LoginPage extends BasePage {

    private static final Logger LOG = LogManager.getLogger(LoginPage.class);

    private final By emailInput = By.cssSelector("input[type='email'], input[name='email'], input#email");
    private final By passwordInput = By.cssSelector("input[type='password'], input[name='password'], input#password");
    private final By submitButton = By.cssSelector("button[type='submit']");
    private final By errorMessage = By.cssSelector(
            "[role='alert'], .error, .alert, .alert-danger, [class*='error'], [class*='toast']");

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    public boolean isLoaded() {
        return waitVisibleQuietly(emailInput, 15) && isDisplayed(passwordInput) && isDisplayed(submitButton);
    }

    public LoginPage enterEmail(String email) {
        type(emailInput, email);
        return this;
    }

    public LoginPage enterPassword(String password) {
        type(passwordInput, password);
        return this;
    }

    public void clickLogin() {
        click(submitButton);
    }

    public void login(String email, String password) {
        LOG.info("Logging in as '{}'", email);
        enterEmail(email);
        enterPassword(password);
        clickLogin();
    }

    public void pressEnterInPasswordField() {
        visible(passwordInput).sendKeys(Keys.ENTER);
    }

    public String passwordFieldType() {
        return visible(passwordInput).getAttribute("type");
    }

    public boolean isOnLoginPage() {
        return driver.getCurrentUrl().contains(ConfigReader.get("login.path"));
    }

    /** True once the browser has left the login URL. */
    public boolean waitUntilLoggedIn() {
        try {
            wait.until(ExpectedConditions.not(ExpectedConditions.urlContains(ConfigReader.get("login.path"))));
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    /** True once the browser is on the login URL (used after logout). */
    public boolean waitUntilOnLoginPage() {
        try {
            wait.until(ExpectedConditions.urlContains(ConfigReader.get("login.path")));
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    /** Login was refused when the login form remains available after submission. */
    public boolean isRejected() {
        boolean stillOnLogin = isOnLoginPage();
        boolean message = waitVisibleQuietly(errorMessage, 5);
        boolean browserValidation = isFieldInvalid(emailInput) || isFieldInvalid(passwordInput);
        boolean formAvailable = stillOnLogin && isLoaded();
        LOG.info("Rejected check: stillOnLogin={}, message={}, browserValidation={}, formAvailable={}",
                stillOnLogin, message, browserValidation, formAvailable);
        return stillOnLogin && (message || browserValidation || formAvailable);
    }

    public boolean isAlertPresent() {
        try {
            driver.switchTo().alert();
            return true;
        } catch (NoAlertPresentException e) {
            return false;
        }
    }

    private boolean isFieldInvalid(By locator) {
        List<WebElement> found = driver.findElements(locator);
        if (found.isEmpty()) {
            return false;
        }
        Object invalid = ((JavascriptExecutor) driver).executeScript(
                "return arguments[0].validity ? !arguments[0].validity.valid : false;", found.get(0));
        return Boolean.TRUE.equals(invalid);
    }
}
