package com.eventhub.tests.api;

import com.eventhub.api.ApiClient;
import com.eventhub.config.ConfigReader;
import com.eventhub.utils.TestCaseId;
import io.restassured.response.Response;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.util.Map;

/** Note: TC_API_BKG_001 creates a real booking on the test account each time it runs. */
public class BookingsApiTests {

    private static final String API = "API_TC";

    private static Object eventIdOrSkip() {
        Object id = ApiClient.firstEventId();
        if (id == null) {
            throw new SkipException("No event id could be read from the events list");
        }
        return id;
    }

    @Test(description = "Create booking")
    @TestCaseId(value = "TC_API_BKG_001", sheet = API)
    public void createBooking() {
        Response response = ApiClient.authSpec()
                .body(Map.of("eventId", eventIdOrSkip(), "quantity", 1))
                .post(ConfigReader.get("api.bookings.path"));
        AuthApiTests.assertStatusIn(response, 200, 201);
    }

    @Test(description = "Create booking with quantity 0")
    @TestCaseId(value = "TC_API_BKG_002", sheet = API)
    public void createBookingWithZeroQuantity() {
        Response response = ApiClient.authSpec()
                .body(Map.of("eventId", eventIdOrSkip(), "quantity", 0))
                .post(ConfigReader.get("api.bookings.path"));
        AuthApiTests.assertStatusIn(response, 400, 422);
    }

    @Test(description = "Create booking for invalid event")
    @TestCaseId(value = "TC_API_BKG_005", sheet = API)
    public void createBookingForUnknownEvent() {
        Response response = ApiClient.authSpec()
                .body(Map.of("eventId", 999999999, "quantity", 1))
                .post(ConfigReader.get("api.bookings.path"));
        AuthApiTests.assertStatusIn(response, 400, 404);
    }

    @Test(description = "Get my bookings")
    @TestCaseId(value = "TC_API_BKG_006", sheet = API)
    public void getMyBookings() {
        Response response = ApiClient.authSpec().get(ConfigReader.get("api.bookings.path"));
        AuthApiTests.assertStatusIn(response, 200);
    }
}
