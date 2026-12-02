package com.eventhub.api;

import com.eventhub.config.ConfigReader;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.List;
import java.util.Map;

/** Small helper around REST Assured so the tests stay short. Paths come from config.properties. */
public final class ApiClient {

    private static final String[] TOKEN_FIELDS = {"token", "accessToken", "access_token", "data.token",
            "data.accessToken", "jwt"};
    private static final String[] LIST_FIELDS = {"data", "events", "items", "content", "results"};
    private static volatile String cachedToken;

    private ApiClient() {
    }

    public static RequestSpecification spec() {
        return RestAssured.given().spec(new RequestSpecBuilder()
                .setBaseUri(ConfigReader.get("api.base.url"))
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .addFilter(new ApiLoggingFilter())
                .build());
    }

    public static RequestSpecification authSpec() {
        return spec().header("Authorization", "Bearer " + token());
    }

    // ------------------------------------------------------------------- auth

    public static Response login(String email, String password) {
        return spec().body(Map.of("email", email, "password", password)).post(ConfigReader.get("api.login.path"));
    }

    /** Logs in once with the configured account and reuses the token. */
    public static String token() {
        if (cachedToken == null) {
            synchronized (ApiClient.class) {
                if (cachedToken == null) {
                    Response response = login(ConfigReader.get("email"), ConfigReader.get("password"));
                    String found = extractToken(response);
                    if (found == null) {
                        throw new IllegalStateException("Login returned status " + response.getStatusCode()
                                + " and no token. Check api.login.path / api.token.field in config.properties");
                    }
                    cachedToken = found;
                }
            }
        }
        return cachedToken;
    }

    public static String extractToken(Response response) {
        String configured = ConfigReader.get("api.token.field");
        for (String path : prepend(configured, TOKEN_FIELDS)) {
            try {
                String value = response.jsonPath().getString(path);
                if (value != null && !value.isBlank()) {
                    return value;
                }
            } catch (Exception ignored) {
                // response was not JSON or the path does not exist: try the next candidate
            }
        }
        return null;
    }

    // ----------------------------------------------------------------- events

    /** GET without credentials first; if the API demands login, repeat with the token. */
    public static Response getPublicOrAuth(String path) {
        Response response = spec().get(path);
        if (response.getStatusCode() == 401 || response.getStatusCode() == 403) {
            response = authSpec().get(path);
        }
        return response;
    }

    /** Pulls the list of events out of a response that is either a JSON array or an object wrapping one. */
    public static List<Map<String, Object>> eventList(Response response) {
        try {
            List<Map<String, Object>> root = response.jsonPath().getList("$");
            if (root != null) {
                return root;
            }
        } catch (Exception ignored) {
            // not a top-level array
        }
        for (String field : LIST_FIELDS) {
            try {
                List<Map<String, Object>> nested = response.jsonPath().getList(field);
                if (nested != null) {
                    return nested;
                }
            } catch (Exception ignored) {
                // try next wrapper name
            }
        }
        return null;
    }

    /** Id of the first event in the list, or null if none could be found. */
    public static Object firstEventId() {
        List<Map<String, Object>> events = eventList(getPublicOrAuth(ConfigReader.get("api.events.path")));
        if (events == null || events.isEmpty()) {
            return null;
        }
        Map<String, Object> first = events.get(0);
        for (String key : new String[]{"id", "_id", "eventId"}) {
            if (first.get(key) != null) {
                return first.get(key);
            }
        }
        return null;
    }

    private static String[] prepend(String first, String[] rest) {
        String[] all = new String[rest.length + 1];
        all[0] = first;
        System.arraycopy(rest, 0, all, 1, rest.length);
        return all;
    }
}
