package minicase;

import com.fasterxml.jackson.databind.JsonNode;
import org.testng.annotations.Test;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import static minicase.TestSupport.*;
import static org.testng.Assert.*;

public class ApiTest {
    @Test
    public void ageBoundaryAndRejectedEditPreserveData() throws Exception {
        JsonNode created = seed(0, "[{\"term\":\"Headache\",\"serious\":false}]");
        String id = created.path("case_id").asText();
        assertEquals(0, created.path("patient_age").asInt());
        assertTrue(id.matches("MC-\\d{4}"));
        assertEquals(1, created.path("events").size());
        error(request("PATCH", "/cases/" + id, REVIEWER, JSON.readTree("{\"patient_age\":-1}")), 422, "patient_age");
        assertEquals(0, read(id).path("patient_age").asInt());
        assertEquals("Headache", read(id).path("events").get(0).path("term").asText());
    }

    @Test
    public void reviewerCanSaveAndSqliteMatchesFreshApiRead() throws Exception {
        String id = seed(40, "[]").path("case_id").asText();
        JsonNode saved = json(request("PATCH", "/cases/" + id, REVIEWER, JSON.readTree("{\"patient_age\":41}")), 200);
        assertEquals(41, saved.path("patient_age").asInt());
        assertEquals(41, read(id).path("patient_age").asInt());
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:file:" + DB.toAbsolutePath().toUri().getPath() + "?mode=ro");
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery("SELECT patient_age FROM cases WHERE case_id = '" + id + "'")) {
            assertTrue(rows.next());
            assertEquals(41, rows.getInt(1));
        }
    }

    @Test
    public void readerCanReadButCannotSave() throws Exception {
        String id = seed(40, "[]").path("case_id").asText();
        assertEquals(40, json(request("GET", "/cases/" + id, READER, null), 200).path("patient_age").asInt());
        error(request("PATCH", "/cases/" + id, READER, JSON.readTree("{\"patient_age\":41}")), 403, "reviewer role");
        assertEquals(40, read(id).path("patient_age").asInt());
        error(request("PATCH", "/cases/" + id, null, JSON.readTree("{\"patient_age\":41}")), 401, "Missing or invalid token");
    }
}
