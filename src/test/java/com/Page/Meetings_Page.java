package com.Page;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

/*
 * My Meetings. Two tabs, each with a drop-down filter:
 *   Confirmed   All Meetings | Upcoming
 *   Invites     Invitation Received | Invitation Sent
 * Each shows "Total N Found", then meeting cards or "No Data Found!".
 *
 * Meetings are booked from a person's profile (Schedule 1-2-1), in time
 * slots the organiser sets up.
 */
public class Meetings_Page {

    public static final String[] CONFIRMED_FILTERS = {"All Meetings", "Upcoming"};
    public static final String[] INVITE_FILTERS = {"Invitation Received", "Invitation Sent"};

    private final WebDriver driver;
    private final WaitUtils wait;

    private static final String PAGE = "//section[contains(@class,'wrapper')]";

    private static final String OPEN_MODAL =
            "//div[contains(concat(' ', normalize-space(@class), ' '), ' modal ')"
            + " and contains(concat(' ', normalize-space(@class), ' '), ' show ')]";

    private final @NonNull By FILTER_BUTTON = By.xpath(PAGE + "//a[@data-bs-toggle='dropdown' and contains(@class,'mw-130')]");

    private final @NonNull By TOTAL = By.xpath(PAGE + "//h3[starts-with(normalize-space(),'Total ')]");

    public Meetings_Page(WebDriver driver) {

        this.driver = driver;
        this.wait = new WaitUtils(driver);
    }

    // "confirmed" or "invites"
    public void open(String tab) {

        driver.get(ConfigReader.getPageUrl("/my-meetings/" + tab));

        wait.waitForVisible(TOTAL);
    }

    // The button gets its text a moment after the page appears
    public String getFilter() {

        try {
            return wait.until(d -> {
                String text = d.findElement(FILTER_BUTTON).getText().trim();
                return text.isEmpty() ? null : text;
            });
        } catch (Exception e) {
            return "";
        }
    }

    public List<String> getFilterChoices() {

        wait.jsClick(FILTER_BUTTON);

        By options = By.xpath(PAGE + "//ul[contains(@class,'dropdown-menu')]//a");

        wait.isVisibleCount(options, 1, 5);

        List<String> choices = driver.findElements(options).stream()
                .map(e -> WaitUtils.attribute(e, "textContent").trim()).toList();

        wait.jsClick(FILTER_BUTTON);

        return choices;
    }

    public void chooseFilter(String choice) {

        wait.jsClick(FILTER_BUTTON);

        wait.jsClick(By.xpath(PAGE + "//ul[contains(@class,'dropdown-menu')]//a[normalize-space()="
                + Module_Page.text(choice) + "]"));

        try {
            wait.until(d -> getFilter().equals(choice));
            Thread.sleep(2000);
        } catch (Exception ignored) {
            // the test checks getFilter()
        }
    }

    public int getTotal() {

        Matcher m = Pattern.compile("Total (\\d+) Found").matcher(wait.getTextIfVisible(TOTAL, 10));

        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    public boolean isNoDataShown() {

        return wait.isVisible(By.xpath(PAGE + "//h3[normalize-space()='No Data Found!']"), 5);
    }

    public String getPageText() {

        return wait.waitForVisible(By.xpath(PAGE)).getText().replaceAll("\\s+", " ").trim();
    }

    // ============================================================
    // BOOKING (only possible when the organiser has set up slots)
    // ============================================================

    // Time slots offered in the open Schedule 1-2-1 panel
    public List<WebElement> getSlots() {

        return driver.findElements(By.xpath(Networking_Page.OPEN_PANEL
                + "//*[self::button or self::a or self::label][contains(normalize-space(),' AM') or contains(normalize-space(),' PM')]"))
                .stream().filter(el -> el.isDisplayed()).toList();
    }

    // Picks the first slot and sends the request. Returns the message shown.
    public String requestFirstSlot(String message) {

        wait.safeClick(getSlots().get(0));

        List<WebElement> note = driver.findElements(By.xpath(Networking_Page.OPEN_PANEL + "//textarea"));

        if (!note.isEmpty() && note.get(0).isDisplayed()) {
            note.get(0).sendKeys(message);
        }

        wait.jsClick(By.xpath("(" + Networking_Page.OPEN_PANEL + "//button[contains(normalize-space(),'Send')"
                + " or contains(normalize-space(),'Request') or contains(normalize-space(),'Book')"
                + " or contains(normalize-space(),'Submit') or contains(normalize-space(),'Schedule')])[last()]"));

        return wait.getTextIfVisible(By.xpath("//div[contains(@class,'toast')][string-length(normalize-space()) > 0]"), 15);
    }

    // Clicks a button (Accept, Decline, Cancel, ...) on the meeting card that names this person
    public void clickOnMeetingWith(String person, String button) {

        wait.jsClick(By.xpath("(" + PAGE + "//*[normalize-space()=" + Module_Page.text(person)
                + "]/ancestor::div[.//*[self::a or self::button][normalize-space()=" + Module_Page.text(button) + "]][1]"
                + "//*[self::a or self::button][normalize-space()=" + Module_Page.text(button) + "])[1]"));

        // Confirm if the app asks
        if (wait.isVisible(By.xpath(OPEN_MODAL), 3)) {
            wait.jsClick(By.xpath(OPEN_MODAL + "//button[normalize-space()='Confirm' or normalize-space()='Yes'"
                    + " or normalize-space()='Submit' or normalize-space()=" + Module_Page.text(button) + "]"));
        }

        try {
            Thread.sleep(3000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
