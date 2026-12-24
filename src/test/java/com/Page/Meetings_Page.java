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
        waitForList();
    }

    // "Total 0 Found" is shown while the list is still loading: wait for a meeting or the empty message
    private void waitForList() {

        wait.isVisible(By.xpath(PAGE + "//h5[normalize-space()] | " + PAGE + "//h3[normalize-space()='No Data Found!']"), 10);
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
            Thread.sleep(1500);
            waitForList();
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

    private static final String SCHEDULE_PANEL =
            Networking_Page.OPEN_PANEL + "[.//button[normalize-space()='Confirm Meeting'] or .//select]";

    // Free time slots in the open Schedule 1-2-1 panel (taken ones say "Not available")
    public List<WebElement> getSlots() {

        By slots = By.xpath(SCHEDULE_PANEL + "//button[(contains(normalize-space(),' AM') or contains(normalize-space(),' PM'))"
                + " and not(contains(normalize-space(),'Not available'))]");

        wait.isVisible(slots, 15);

        return driver.findElements(slots).stream().filter(el -> el.isDisplayed()).toList();
    }

    // True when this time, e.g. "9:05 AM", is shown as taken
    public boolean isSlotTaken(String time) {

        return wait.isVisible(By.xpath(SCHEDULE_PANEL + "//button[starts-with(normalize-space()," + Module_Page.text(time)
                + ") and contains(normalize-space(),'Not available')]"), 10);
    }

    /*
     * Picks the first free slot in the open Schedule 1-2-1 panel and sends the
     * request (or the new time, after Reschedule). Returns the slot, e.g. "9:05 AM".
     */
    public String requestFirstSlot(String message) {

        WebElement slot = getSlots().get(0);

        String time = slot.getText().trim();

        wait.safeClick(slot);

        wait.waitForVisible(By.xpath(SCHEDULE_PANEL + "//input[@name='message']")).sendKeys(message);

        wait.jsClick(By.xpath(SCHEDULE_PANEL + "//button[normalize-space()='Confirm Meeting']"));

        // The panel closes and the app opens Invites > Invitation Sent
        wait.until(d -> WaitUtils.currentUrl(d).contains("status=sent"));

        pause(2000);

        return time;
    }

    // ============================================================
    // ANSWERING, CANCELLING, RESCHEDULING
    // ============================================================

    private static String card(String person) {

        return PAGE + "//h5[normalize-space()=" + Module_Page.text(person) + "]/ancestor::div[.//button or .//a][.//*[contains(text(),' - ')]][1]";
    }

    public boolean isMeetingShown(String person) {

        return wait.isVisible(By.xpath(PAGE + "//h5[normalize-space()=" + Module_Page.text(person) + "]"), 8);
    }

    // Everything on the card of the meeting with this person: time, name, place and buttons
    public String getMeetingCard(String person) {

        return isMeetingShown(person)
                ? driver.findElement(By.xpath(card(person))).getText().replaceAll("\\s+", " ").trim() : "";
    }

    // Clicks Accept, Reject, Cancel or Revoke Request, and leaves the "Are you sure?" dialog open
    public String askFor(String person, String button) {

        wait.jsClick(By.xpath("(" + PAGE + "//h5[normalize-space()=" + Module_Page.text(person)
                + "]/ancestor::div[.//*[self::a or self::button][normalize-space()=" + Module_Page.text(button) + "]][1]"
                + "//*[self::a or self::button][normalize-space()=" + Module_Page.text(button) + "])[1]"));

        return wait.waitForVisible(By.xpath(OPEN_MODAL)).getText().replaceAll("\\s+", " ").trim();
    }

    // The dialog's "Yes, ..." button, or the other one. Returns the message the app shows.
    public String answer(boolean yes) {

        wait.jsClick(By.xpath(OPEN_MODAL + "//button[" + (yes ? "starts-with(normalize-space(),'Yes')"
                : "normalize-space()='Go Back' or normalize-space()='Cancel'") + "]"));

        String message = yes ? wait.getTextIfVisible(
                By.xpath("//div[contains(@class,'toast')][string-length(normalize-space()) > 0]"), 8) : "";

        pause(2500);

        return message.replaceAll("\\s+", " ").trim();
    }

    // Clicks Accept, Reject, Cancel or Revoke Request on the meeting with this person and confirms
    public String clickOnMeetingWith(String person, String button) {

        askFor(person, button);

        return answer(true);
    }

    // Opens the Schedule 1-2-1 panel of a confirmed meeting, to pick another time
    public void openReschedule(String person) {

        wait.jsClick(By.xpath("(" + PAGE + "//h5[normalize-space()=" + Module_Page.text(person)
                + "]/ancestor::div[.//a[normalize-space()='Reschedule']][1]//a[normalize-space()='Reschedule'])[1]"));
    }

    // Opens the page of the meeting with the arrow on its card
    public void openDetails(String person) {

        wait.jsClick(By.xpath("(" + PAGE + "//h5[normalize-space()=" + Module_Page.text(person)
                + "]/ancestor::div[./a][1]/a)[1]"));

        wait.until(d -> WaitUtils.currentUrl(d).contains("/meeting/"));
        pause(2500);
    }

    // Leaves nothing between this user and the person: cancels, revokes or rejects whatever is there
    public void clearMeetingsWith(String person) {

        String[][] lists = {{"confirmed", "All Meetings", "Cancel"}, {"invites", "Invitation Sent", "Revoke Request"},
                {"invites", "Invitation Received", "Reject"}};

        for (String[] list : lists) {

            for (int i = 0; i < 6; i++) {

                open(list[0]);
                chooseFilter(list[1]);

                if (getTotal() < 1 || !getMeetingCard(person).contains(list[2].split(" ")[0])) {
                    break;
                }

                clickOnMeetingWith(person, list[2]);
            }
        }
    }

    private static void pause(long ms) {

        App_Page.sleep(ms);
    }
}
