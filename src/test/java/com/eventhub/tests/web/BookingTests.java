package com.eventhub.tests.web;

import com.eventhub.base.BaseTest;
import com.eventhub.pages.EventDetailsPage;
import com.eventhub.pages.EventsPage;
import com.eventhub.utils.TestCaseId;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Only the read-only start of the booking flow is automated. Creating or cancelling real bookings
 * needs the booking form fields, which have to be mapped once the screens have been inspected.
 */
public class BookingTests extends BaseTest {

    @Test(description = "Booking option available on event details")
    @TestCaseId("TC_BKG_001")
    public void bookingOptionIsAvailable() {
        EventsPage events = loginAsValidUser();
        Assert.assertTrue(events.waitForEvents(), "No event cards appeared");
        EventDetailsPage details = events.openFirstEvent();
        Assert.assertTrue(details.waitForBookButton(),
                "No book/register button found on event page. URL: " + driver.getCurrentUrl()
                        + " (the first event may be sold out, or the bookButton locator needs updating)");
    }
}
