package com.eventhub.pages;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.Keys;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

/**
 * Events list shown after login. Locators are generic guesses (see LoginPage note) and are the
 * first thing to adjust after the initial run.
 */
public class EventsPage extends BasePage {

    private static final Logger LOG = LogManager.getLogger(EventsPage.class);

    private final By eventCards = By.cssSelector(
            "[data-testid*='event' i], [class*='event-card' i], [class*='EventCard'], article");
    private final By eventLinks = By.cssSelector("a[href*='/events/'], a[href*='/event/']");
    private final By searchBox = By.cssSelector(
            "input[type='search'], input[placeholder*='search' i], input[name*='search' i]");
    private final By logoutControl = By.xpath(
            "//*[self::a or self::button][contains(normalize-space(.),'Logout')"
                    + " or contains(normalize-space(.),'Log out') or contains(normalize-space(.),'Sign out')]");

    public EventsPage(WebDriver driver) {
        super(driver);
    }

    public boolean waitForEvents() {
        return waitVisibleQuietly(eventCards, 20);
    }

    public int eventCount() {
        return driver.findElements(eventCards).size();
    }

    public String firstEventText() {
        List<WebElement> cards = driver.findElements(eventCards);
        return cards.isEmpty() ? "" : cards.get(0).getText().trim();
    }

    public boolean hasSearchBox() {
        return isPresent(searchBox);
    }

    public void search(String text) {
        LOG.info("Searching events for '{}'", text);
        type(searchBox, text);
        visible(searchBox).sendKeys(Keys.ENTER);
    }

    /** True when some result text contains the keyword within 10 seconds. */
    public boolean waitForResultContaining(String keyword) {
        String needle = keyword.toLowerCase();
        try {
            new WebDriverWait(driver, Duration.ofSeconds(10)).until(d ->
                    d.findElements(eventCards).stream().anyMatch(e -> e.getText().toLowerCase().contains(needle)));
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    public EventDetailsPage openFirstEvent() {
        List<WebElement> links = driver.findElements(eventLinks);
        WebElement target = links.isEmpty() ? driver.findElements(eventCards).get(0) : links.get(0);
        try {
            target.click();
        } catch (ElementClickInterceptedException e) {
            jsClick(target);
        }
        return new EventDetailsPage(driver);
    }

    public boolean hasLogout() {
        return isPresent(logoutControl);
    }

    public void logout() {
        WebElement control = driver.findElement(logoutControl);
        try {
            control.click();
        } catch (ElementClickInterceptedException e) {
            jsClick(control);
        }
    }
}
