package minicase;

import com.fasterxml.jackson.databind.JsonNode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.testng.annotations.Test;

import static minicase.TestSupport.*;
import static org.testng.Assert.*;

public class ExtractionEvaluationTest {
    @Test
    public void scorerSeparatesMissingExtraWrongAndAbsent() throws Exception {
        JsonNode label = JSON.readTree("{\"receipt_date\":null,\"reporter_type\":1,\"patient_age\":0,\"events\":[{\"term\":\"Rash (arms)\",\"serious\":false,\"onset_date\":null}]}");
        JsonNode output = JSON.readTree("{\"fields\":{\"receipt_date\":{\"value\":null},\"reporter_type\":{\"value\":2,\"confidence\":\"High\"},\"patient_age\":{\"value\":null},\"events\":[{\"term\":{\"value\":\"Rash (arms)\"},\"serious\":{\"value\":true},\"onset_date\":{\"value\":null}},{\"term\":{\"value\":\"Fever\",\"confidence\":\"High\"},\"serious\":{\"value\":null},\"onset_date\":{\"value\":null}}]}}");
        ExtractionScorer score = new ExtractionScorer();
        score.score("fixture", label, output);
        assertEquals(1, score.fields.get("events.term").correct);
        assertEquals(1, score.fields.get("events.term").extra);
        assertEquals(1, score.fields.get("events.serious").wrong);
        assertEquals(1, score.fields.get("patient_age").missing);
        assertEquals(1, score.fields.get("receipt_date").absent);
        assertEquals(0, score.fields.get("receipt_date").correct);
        assertEquals(2, score.highErrors.size());
    }

    @Test
    public void evaluateTenReportsThreeTimes() throws Exception {
        Path directory = Path.of("reports/evaluation");
        Files.createDirectories(directory);
        for (int run = 1; run <= 3; run++) {
            ExtractionScorer total = new ExtractionScorer();
            List<Map<String, Object>> reports = new ArrayList<>();
            for (int number = 1; number <= 10; number++) {
                String name = String.format("doc-%02d", number);
                JsonNode label = JSON.readTree(Files.readString(Path.of("expected", name + ".json")));
                String text = Files.readString(Path.of("documents", name + ".txt"));
                JsonNode prediction = json(request("POST", "/extract", REVIEWER, Map.of("text", text)), 200);
                ExtractionScorer result = new ExtractionScorer();
                result.score(name, label, prediction);
                total.merge(result);
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("report", name);
                row.put("expected", label);
                row.put("prediction", prediction);
                row.put("counts", result.fields);
                reports.add(row);
            }
            Map<String, Object> summary = new LinkedHashMap<>();
            summary.put("run", run);
            summary.put("fields", total.fields);
            summary.put("pooled", total.pooled());
            summary.put("high_confidence_errors", total.highErrors);
            summary.put("reports", reports);
            JSON.writerWithDefaultPrettyPrinter().writeValue(directory.resolve("run-" + run + ".json").toFile(), summary);
            ExtractionScorer.Counts pooled = total.pooled();
            int measured = pooled.correct + pooled.wrong + pooled.missing + pooled.extra;
            assertTrue(measured > 0);
            assertTrue((double) pooled.correct / measured >= 0.90, "Extractor score below 0.90 in run " + run);
        }
    }
}
