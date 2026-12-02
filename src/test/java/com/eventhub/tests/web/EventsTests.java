package com.eventhub.tests.web;

import com.eventhub.base.BaseTest;
import com.eventhub.pages.EventDetailsPage;
import com.eventhub.pages.EventsPage;
import com.eventhub.utils.TestCaseId;
import org.testng.SkipException;
import org.testng.Assert;
import org.testng.annotations.Test;

public class EventsTests extends BaseTest {

    @Test(description = "Events list is displayed after login")
    @TestCaseId("TC_EVT_001")
    public void eventsAreListed() {
        EventsPage events = loginAsValidUser();
        Assert.assertTrue(events.waitForEvents(), "No event cards appeared. URL: " + driver.getCurrentUrl());
        Assert.assertTrue(events.eventCount() > 0, "Event count was 0");
    }

    @Test(description = "Event card shows key details")
    @TestCaseId("TC_EVT_002")
    public void eventCardHasDetails() {
        EventsPage events = loginAsValidUser();
        Assert.assertTrue(events.waitForEvents(), "No event cards appeared");
        String text = events.firstEventText();
        LOG.info("First event card text: {}", text.replace("\n", " | "));
        Assert.assertTrue(text.length() > 5, "First event card has no meaningful text");
    }

    @Test(description = "Search events by name")
    @TestCaseId("TC_EVT_003")
    public void searchByName() {
        EventsPage events = loginAsValidUser();
        Assert.assertTrue(events.waitForEvents(), "No event cards appeared");
        if (!events.hasSearchBox()) {
            throw new SkipException("No search box found; update the searchBox locator in EventsPage if one exists");
        }
        String keyword = events.firstEventText().lines().filter(l -> l.trim().length() >= 3)
                .findFirst().orElse("").trim().split("\\s+")[0];
        if (keyword.length() < 3) {
            throw new SkipException("Could not derive a search keyword from the first event card");
        }
        events.search(keyword);
        Assert.assertTrue(events.waitForResultContaining(keyword),
                "No result contained the keyword '" + keyword + "'");
    }

    @Test(description = "Open event details")
    @TestCaseId("TC_EVT_010")
    public void openEventDetails() {
        EventsPage events = loginAsValidUser();
        Assert.assertTrue(events.waitForEvents(), "No event cards appeared");
        String listUrl = driver.getCurrentUrl();
        EventDetailsPage details = events.openFirstEvent();
        Assert.assertTrue(details.waitUrlChangesFrom(listUrl),
                "Clicking the first event did not navigate. URL still: " + driver.getCurrentUrl());
    }
}
