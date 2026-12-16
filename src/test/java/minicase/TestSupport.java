package minicase;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;

import static org.testng.Assert.*;

class TestSupport {
    static final String BASE = System.getenv().getOrDefault("BASE_URL", "http://127.0.0.1:8000");
    static final String REVIEWER = "reviewer-token-7f3a";
    static final String READER = "reader-token-2c9d";
    static final Path DB = Path.of(System.getenv().getOrDefault("MINICASE_DB", "data/minicase.db"));
    static final ObjectMapper JSON = new ObjectMapper();
    static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    static HttpResponse<String> request(String method, String path, String token, Object body) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(BASE + path)).timeout(Duration.ofSeconds(15));
        if (token != null) builder.header("Authorization", "Bearer " + token);
        if (body != null) builder.header("Content-Type", "application/json");
        builder.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));
        return HTTP.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    static JsonNode json(HttpResponse<String> response, int status) throws Exception {
        assertEquals(response.statusCode(), status, response.body());
        assertTrue(response.headers().firstValue("content-type").orElse("").startsWith("application/json"));
        return JSON.readTree(response.body());
    }

    static JsonNode seed(int age, String events) throws Exception {
        return json(request("POST", "/test-api/seed", REVIEWER,
                JSON.readTree("{\"receipt_date\":\"2026-03-14\",\"reporter_type\":1,\"patient_age\":" + age + ",\"events\":" + events + "}")), 201);
    }

    static JsonNode read(String id) throws Exception {
        return json(request("GET", "/cases/" + id, REVIEWER, null), 200);
    }

    static void error(HttpResponse<String> response, int status, String field) throws Exception {
        JsonNode errors = json(response, status).path("errors");
        assertTrue(errors.isArray() && !errors.isEmpty());
        assertTrue(errors.get(0).has("field") && errors.get(0).path("message").isTextual());
        assertTrue(errors.toString().contains(field), errors.toString());
    }
}
