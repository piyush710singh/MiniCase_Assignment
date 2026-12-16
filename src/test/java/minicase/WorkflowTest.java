package minicase;

import com.fasterxml.jackson.databind.JsonNode;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import static minicase.TestSupport.*;
import static org.testng.Assert.*;

public class WorkflowTest {
    private WebDriver browser;
    private WebDriverWait wait;

    @BeforeMethod
    public void open() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--window-size=1280,900");
        browser = new ChromeDriver(options);
        wait = new WebDriverWait(browser, Duration.ofSeconds(10));
        browser.get(BASE);
    }

    @AfterMethod(alwaysRun = true)
    public void close() {
        if (browser != null) browser.quit();
    }

    private WebElement find(String css) {
        return browser.findElement(By.cssSelector(css));
    }

    private void openCase(String id) {
        wait.until(d -> !d.findElements(By.cssSelector("#case-list tbody tr[data-case-id='" + id + "']")).isEmpty());
        find("#case-list tbody tr[data-case-id='" + id + "']").click();
        wait.until(d -> id.equals(find("#case-id").getText()));
    }

    private void save() {
        find("#save-btn").click();
        wait.until(d -> "Saved.".equals(find("#message").getText()));
    }

    @Test
    public void createFromReportAndSaveAgeAcrossReload() throws Exception {
        String report = Files.readString(Path.of("documents/doc-01.txt"));
        find("#report-text").sendKeys(report);
        find("#extract-btn").click();
        wait.until(d -> find("#create-btn").isEnabled());
        find("#create-btn").click();
        wait.until(d -> find("#case-id").getText().matches("MC-\\d{4}"));
        String id = find("#case-id").getText();
        JsonNode before = read(id);
        assertEquals(2, before.path("events").size());
        find("#patient_age").clear();
        find("#patient_age").sendKeys("55");
        save();
        browser.navigate().refresh();
        openCase(id);
        assertEquals("55", find("#patient_age").getAttribute("value"));
        JsonNode after = read(id);
        assertEquals(55, after.path("patient_age").asInt());
        assertEquals(before.path("receipt_date"), after.path("receipt_date"));
        assertEquals(before.path("events"), after.path("events"));
    }

    @Test
    public void addEventKeepsOriginalEvent() throws Exception {
        JsonNode created = seed(40, "[{\"term\":\"Headache\",\"serious\":false}]");
        String id = created.path("case_id").asText();
        int originalId = created.path("events").get(0).path("record_id").asInt();
        browser.navigate().refresh();
        openCase(id);
        find("#add-event").click();
        WebElement newRow = find("#events tbody tr[data-record-id='']");
        newRow.findElement(By.cssSelector("[aria-label='Reported Term']")).sendKeys("Nausea");
        save();
        browser.navigate().refresh();
        openCase(id);
        assertEquals(2, browser.findElements(By.cssSelector("#events tbody tr")).size());
        JsonNode events = read(id).path("events");
        assertEquals(2, events.size());
        assertEquals(originalId, events.get(0).path("record_id").asInt());
        assertEquals("Headache", events.get(0).path("term").asText());
        assertEquals("Nausea", events.get(1).path("term").asText());
    }

    @Test
    public void deleteEventKeepsSiblingById() throws Exception {
        JsonNode created = seed(40, "[{\"term\":\"Headache\",\"serious\":false},{\"term\":\"Nausea\",\"serious\":true}]");
        String id = created.path("case_id").asText();
        int deletedId = created.path("events").get(0).path("record_id").asInt();
        int survivingId = created.path("events").get(1).path("record_id").asInt();
        browser.navigate().refresh();
        openCase(id);
        find("#events tbody tr[data-record-id='" + deletedId + "'] button").click();
        save();
        browser.navigate().refresh();
        openCase(id);
        assertEquals(1, browser.findElements(By.cssSelector("#events tbody tr")).size());
        JsonNode events = read(id).path("events");
        assertEquals(1, events.size());
        assertEquals(survivingId, events.get(0).path("record_id").asInt());
        assertEquals("Nausea", events.get(0).path("term").asText());
    }
}
