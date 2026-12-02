package com.eventhub.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class EventDetailsPage extends BasePage {

    private final By bookButton = By.xpath(
            "//button[contains(.,'Book') or contains(.,'Register') or contains(.,'Ticket')"
                    + " or contains(.,'Buy') or contains(.,'Reserve')]"
                    + " | //a[contains(.,'Book') or contains(.,'Register') or contains(.,'Ticket')"
                    + " or contains(.,'Buy') or contains(.,'Reserve')]");

    public EventDetailsPage(WebDriver driver) {
        super(driver);
    }

    public boolean waitForBookButton() {
        return waitVisibleQuietly(bookButton, 15);
    }
}
