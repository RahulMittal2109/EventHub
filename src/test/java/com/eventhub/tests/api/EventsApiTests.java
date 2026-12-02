package com.eventhub.tests.api;

import com.eventhub.api.ApiClient;
import com.eventhub.config.ConfigReader;
import com.eventhub.utils.TestCaseId;
import io.restassured.response.Response;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;

public class EventsApiTests {

    private static final String API = "API_TC";

    @Test(description = "Get all events")
    @TestCaseId(value = "TC_API_EVT_001", sheet = API)
    public void getAllEvents() {
        Response response = ApiClient.getPublicOrAuth(ConfigReader.get("api.events.path"));
        AuthApiTests.assertStatusIn(response, 200);
        Assert.assertNotNull(ApiClient.eventList(response), "Response did not contain a list of events");
    }

    @Test(description = "Events response content type")
    @TestCaseId(value = "TC_API_EVT_002", sheet = API)
    public void eventsContentType() {
        Response response = ApiClient.getPublicOrAuth(ConfigReader.get("api.events.path"));
        AuthApiTests.assertStatusIn(response, 200);
        Assert.assertTrue(response.contentType().contains("application/json"),
                "Content-Type was " + response.contentType());
    }

    @Test(description = "Events response time")
    @TestCaseId(value = "TC_API_EVT_003", sheet = API)
    public void eventsResponseTime() {
        Response response = ApiClient.getPublicOrAuth(ConfigReader.get("api.events.path"));
        AuthApiTests.assertStatusIn(response, 200);
        long limit = ConfigReader.getInt("api.response.time.ms");
        Assert.assertTrue(response.getTime() < limit,
                "Response took " + response.getTime() + " ms; limit is " + limit + " ms");
    }

    @Test(description = "Get event by valid id")
    @TestCaseId(value = "TC_API_EVT_004", sheet = API)
    public void getEventById() {
        Object id = ApiClient.firstEventId();
        if (id == null) {
            throw new SkipException("No event id could be read from the events list");
        }
        Response response = ApiClient.getPublicOrAuth(ConfigReader.get("api.events.path") + "/" + id);
        AuthApiTests.assertStatusIn(response, 200);
    }

    @Test(description = "Get event by non-existent id")
    @TestCaseId(value = "TC_API_EVT_005", sheet = API)
    public void getEventWithUnknownId() {
        Response response = ApiClient.getPublicOrAuth(ConfigReader.get("api.events.path") + "/999999999");
        AuthApiTests.assertStatusIn(response, 404);
    }
}
