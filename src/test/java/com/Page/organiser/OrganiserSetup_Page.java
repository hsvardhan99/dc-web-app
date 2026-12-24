package com.Page.organiser;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import com.Page.App_Page;

// What the organiser has set up for the web app: people, sessions, menu, rules, slots ...
public class OrganiserSetup_Page extends Organiser_Page {

    // One line of Engagement Center > Meeting Slots
    public record SlotPlan(LocalDate day, String from, String to) {}

    // Somebody in the list of attendees
    public record Person(String name, String jobTitle) {}

    public OrganiserSetup_Page(WebDriver driver) {

        super(driver);
    }

    public List<String> speakers() {

        return activeNames("webinar-hub/speakers", "Name", "Status", "Active");
    }

    public List<String> sponsors() {

        return activeNames("user-hub/sponsors/all", "Name", "Status", "Active");
    }

    public List<String> exhibitors() {

        return activeNames("exhibitor-hub/exhibitors", "Exihibition(Brand)", "Profile Status", "Approved");
    }

    private List<String> activeNames(String page, String column, String statusColumn, String status) {

        open(page);

        return allRows().stream()
                .filter(row -> row.getOrDefault(statusColumn, "").contains(status))
                .map(row -> firstLine(row.get(column)))
                .toList();
    }

    // Sessions the web app may show (everything but Disabled and Archive)
    public List<String> sessions() {

        open("webinar-hub/auditorium/sessions");

        return allRows().stream()
                .filter(row -> !row.getOrDefault("Status", "").matches("(?s).*(Disabled|Archive).*"))
                .map(row -> firstLine(row.get("Name")))
                .filter(name -> !name.isEmpty())
                .toList();
    }

    // Entries with status Active of a list, e.g. FAQs or the gallery
    public List<String> activeTitles(String page) {

        return activeNames(page, "Title", "Status", "Active");
    }

    // Labels of one part of the web app's menu, e.g. "Hub: Main" (the side menu)
    public List<String> menu(String part) {

        open("event/app-navigation");

        wait.jsClick(By.xpath("//button[contains(@class,'rounded-pill')][starts-with(normalize-space(),'" + part + "')]"));
        App_Page.sleep(1500);

        return driver.findElements(By.cssSelector(".placement-item .fw-medium")).stream()
                .map(item -> item.getText().trim()).toList();
    }

    // Leaderboard rules: sentence -> points
    @SuppressWarnings("unchecked")
    public Map<String, Integer> leaderboardRules() {

        open("engagement-hub/leaderboard-config");

        Map<String, Integer> rules = new LinkedHashMap<>();

        for (List<String> rule : (List<List<String>>) js("return [...document.querySelectorAll('tbody tr')]"
                + ".map(r => [...r.querySelectorAll('input[type=text]')].map(i => i.value.trim())).filter(v => v.length > 1);")) {

            rules.put(rule.get(0), Integer.parseInt(rule.get(1)));
        }

        return rules;
    }

    public List<SlotPlan> meetingSlots() {

        open("engagement-hub/b2b-meeting-slots");

        List<SlotPlan> plans = new ArrayList<>();

        for (List<String> cells : cells()) {
            if (cells.get(0).matches("\\d{4}-\\d\\d-\\d\\d")) {
                plans.add(new SlotPlan(LocalDate.parse(cells.get(0)), cells.get(1), cells.get(2)));
            }
        }

        return plans;
    }

    // The attendee with this email (null when there is none)
    public Person attendee(String email) {

        open("user-hub/attendees");

        for (Map<String, String> row : allRows()) {
            if (List.of(row.getOrDefault("Contacts", "").split("\\R")).contains(email)) {
                return new Person(firstLine(row.get("Name")), firstLine(row.get("Designation")));
            }
        }

        return null;
    }
}
