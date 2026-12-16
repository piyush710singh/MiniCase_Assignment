package minicase;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

class ExtractionScorer {
    static final String[] FIELDS = {"receipt_date", "reporter_type", "patient_age", "events.term", "events.serious", "events.onset_date"};

    static class Counts {
        public int correct;
        public int wrong;
        public int missing;
        public int extra;
        public int absent;

        public String getAccuracy() {
            int total = correct + wrong + missing + extra;
            return total == 0 ? "N/A" : String.format(java.util.Locale.ROOT, "%.3f", (double) correct / total);
        }

        void add(Counts other) {
            correct += other.correct;
            wrong += other.wrong;
            missing += other.missing;
            extra += other.extra;
            absent += other.absent;
        }
    }

    final Map<String, Counts> fields = new LinkedHashMap<>();
    final List<Map<String, Object>> highErrors = new ArrayList<>();

    ExtractionScorer() {
        for (String field : FIELDS) fields.put(field, new Counts());
    }

    void merge(ExtractionScorer other) {
        for (String field : FIELDS) fields.get(field).add(other.fields.get(field));
        highErrors.addAll(other.highErrors);
    }

    Counts pooled() {
        Counts pooled = new Counts();
        fields.values().forEach(pooled::add);
        return pooled;
    }

    void score(String report, JsonNode label, JsonNode output) {
        JsonNode predicted = output.path("fields");
        for (String field : new String[]{"receipt_date", "reporter_type", "patient_age"}) {
            compare(report, field, label.path(field), predicted.path(field).path("value"), predicted.path(field).path("confidence"));
        }
        List<JsonNode> labels = list(label.path("events"));
        List<JsonNode> predictions = list(predicted.path("events"));
        boolean[] used = new boolean[predictions.size()];
        for (JsonNode expected : labels) {
            int match = -1;
            for (int i = 0; i < predictions.size(); i++) {
                if (!used[i] && normalize(expected.path("term")).equals(normalize(predictions.get(i).path("term").path("value")))) {
                    match = i;
                    break;
                }
            }
            JsonNode actual = match < 0 ? null : predictions.get(match);
            if (match >= 0) used[match] = true;
            compareEvent(report, expected, actual);
        }
        for (int i = 0; i < predictions.size(); i++) {
            if (!used[i]) compareEvent(report, null, predictions.get(i));
        }
    }

    private void compareEvent(String report, JsonNode expected, JsonNode actual) {
        for (String field : new String[]{"term", "serious", "onset_date"}) {
            compare(report, "events." + field, expected == null ? null : expected.path(field),
                    actual == null ? null : actual.path(field).path("value"),
                    actual == null ? null : actual.path(field).path("confidence"));
        }
    }

    private void compare(String report, String field, JsonNode expected, JsonNode actual, JsonNode confidence) {
        Counts count = fields.get(field);
        boolean hasExpected = present(expected);
        boolean hasActual = present(actual);
        if (!hasExpected && !hasActual) count.absent++;
        else if (!hasExpected) count.extra++;
        else if (!hasActual) count.missing++;
        else if (expected.equals(actual)) count.correct++;
        else count.wrong++;
        if (hasActual && (!hasExpected || !expected.equals(actual)) && confidence != null && "High".equals(confidence.asText())) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("report", report);
            item.put("field", field);
            item.put("expected", hasExpected ? expected : null);
            item.put("actual", actual);
            highErrors.add(item);
        }
    }

    private static boolean present(JsonNode value) {
        return value != null && !value.isMissingNode() && !value.isNull();
    }

    private static String normalize(JsonNode value) {
        return present(value) ? value.asText().trim().replaceAll("\\s+", " ").toLowerCase(java.util.Locale.ROOT) : "";
    }

    private static List<JsonNode> list(JsonNode array) {
        List<JsonNode> values = new ArrayList<>();
        if (array.isArray()) array.forEach(values::add);
        return values;
    }
}
