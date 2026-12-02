package com.eventhub.tests.api;

import com.eventhub.api.ApiClient;
import com.eventhub.config.ConfigReader;
import com.eventhub.utils.TestCaseId;
import io.restassured.response.Response;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.Map;

public class AuthApiTests {

    private static final String API = "API_TC";

    static void assertStatusIn(Response response, int... allowed) {
        for (int code : allowed) {
            if (response.getStatusCode() == code) {
                return;
            }
        }
        Assert.fail("Unexpected status " + response.getStatusCode() + " for "
                + java.util.Arrays.toString(allowed) + " expected");
    }

    @Test(description = "Login with valid credentials")
    @TestCaseId(value = "TC_API_AUTH_001", sheet = API)
    public void loginWithValidCredentials() {
        Response response = ApiClient.login(ConfigReader.get("email"), ConfigReader.get("password"));
        assertStatusIn(response, 200);
        Assert.assertNotNull(ApiClient.extractToken(response), "No token found in the login response");
    }

    @Test(description = "Login with wrong password")
    @TestCaseId(value = "TC_API_AUTH_002", sheet = API)
    public void loginWithWrongPassword() {
        Response response = ApiClient.login(ConfigReader.get("email"), "WrongPass@999");
        assertStatusIn(response, 401);
        Assert.assertNull(ApiClient.extractToken(response), "A token was returned for a wrong password");
    }

    @Test(description = "Login with unregistered email")
    @TestCaseId(value = "TC_API_AUTH_003", sheet = API)
    public void loginWithUnknownEmail() {
        Response response = ApiClient.login("nouser.eventhub@example.com", "Test@12345");
        assertStatusIn(response, 401);
        Assert.assertNull(ApiClient.extractToken(response), "A token was returned for an unknown user");
    }

    @Test(description = "Login with missing password")
    @TestCaseId(value = "TC_API_AUTH_004", sheet = API)
    public void loginWithMissingPassword() {
        Response response = ApiClient.spec().body(Map.of("email", ConfigReader.get("email")))
                .post(ConfigReader.get("api.login.path"));
        assertStatusIn(response, 400, 422);
    }

    @Test(description = "Login with empty body")
    @TestCaseId(value = "TC_API_AUTH_005", sheet = API)
    public void loginWithEmptyBody() {
        Response response = ApiClient.spec().body("{}").post(ConfigReader.get("api.login.path"));
        assertStatusIn(response, 400, 422);
    }

    @Test(description = "Login with SQL injection payload")
    @TestCaseId(value = "TC_API_AUTH_007", sheet = API)
    public void loginWithSqlInjection() {
        Response response = ApiClient.login("' OR 1=1--", "x");
        assertStatusIn(response, 400, 401);
        Assert.assertNull(ApiClient.extractToken(response), "A token was returned for an injection payload");
    }

    @Test(description = "Login using GET method")
    @TestCaseId(value = "TC_API_AUTH_008", sheet = API)
    public void loginWithGetIsRejected() {
        Response response = ApiClient.spec().get(ConfigReader.get("api.login.path"));
        assertStatusIn(response, 404, 405);
    }

    @Test(description = "Token structure")
    @TestCaseId(value = "TC_API_AUTH_009", sheet = API)
    public void tokenStructure() {
        String token = ApiClient.token();
        Assert.assertFalse(token.isBlank(), "Token is blank");
        if (token.contains(".")) {
            Assert.assertEquals(token.split("\\.").length, 3, "JWT should have 3 dot-separated parts");
        }
    }

    @Test(description = "Protected endpoint without token")
    @TestCaseId(value = "TC_API_AUTH_010", sheet = API)
    public void protectedEndpointWithoutToken() {
        assertStatusIn(ApiClient.spec().get(ConfigReader.get("api.bookings.path")), 401);
    }

    @Test(description = "Protected endpoint with invalid token")
    @TestCaseId(value = "TC_API_AUTH_011", sheet = API)
    public void protectedEndpointWithInvalidToken() {
        Response response = ApiClient.spec().header("Authorization", "Bearer invalid.token.value")
                .get(ConfigReader.get("api.bookings.path"));
        assertStatusIn(response, 401);
    }
}
