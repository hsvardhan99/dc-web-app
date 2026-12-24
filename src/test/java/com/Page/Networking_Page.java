package com.Page;

import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

// Networking (attendee list) and the "Attendee Profile" panel that opens
// when you click a person. From the panel you can Chat, Schedule 1-2-1 or Block.
public class Networking_Page {

    private final WebDriver driver;
    private final WaitUtils wait;

    // An open side panel. Matches the class "show" exactly, not "showing".
    public static final String OPEN_PANEL =
            "//*[contains(concat(' ', normalize-space(@class), ' '), ' offcanvas ')"
            + " and contains(concat(' ', normalize-space(@class), ' '), ' show ')]";

    // ============================================================
    // LOCATORS
    // ============================================================

    private final @NonNull By SEARCH_BOX =
            By.xpath("//section[contains(@class,'wrapper')]//input[@name='text']");

    // "Attendees (262)"
    private final @NonNull By RESULT_COUNT =
            By.xpath("//section[contains(@class,'wrapper')]//*[starts-with(normalize-space(),'Attendees (')]");

    // Names on the attendee cards
    private final @NonNull By CARD_NAMES =
            By.xpath("//section[contains(@class,'wrapper')]//div[contains(@class,'p-3') and contains(@class,'col')]//h4");

    // The list scrolls inside this box, and loads more people as you scroll
    public static final @NonNull By LIST_BOX =
            By.cssSelector("section.wrapper .p-3.col");

    private final @NonNull By NO_DATA =
            By.xpath("//section[contains(@class,'wrapper')]//h3[normalize-space()='No Data Found!']");

    private final @NonNull By PROFILE_PANEL =
            By.xpath(OPEN_PANEL + "[.//*[normalize-space()='Chat']]");

    private final @NonNull By NO_SLOTS =
            By.xpath(OPEN_PANEL + "//*[contains(text(),'No Slots Available')]");

    // ============================================================
    // CONSTRUCTOR
    // ============================================================

    public Networking_Page(WebDriver driver) {

        this.driver = driver;
        this.wait = new WaitUtils(driver);
    }

    // ============================================================
    // LIST
    // ============================================================

    public void open() {

        driver.get(ConfigReader.getPageUrl("/directory/networking"));

        wait.waitForVisible(RESULT_COUNT);
    }

    public void search(String text) {

        String before = getResultCountText();

        WebElement box = wait.waitForVisible(SEARCH_BOX);

        // Select all and delete with the keyboard: clear() alone does not tell
        // the app the text changed, so the old search would be sent again
        box.sendKeys(Keys.chord(Keys.COMMAND, "a"), Keys.chord(Keys.CONTROL, "a"), Keys.BACK_SPACE);
        box.sendKeys(text);

        // Keys pressed on the real keyboard also land in a visible window: type again if so
        for (int i = 0; i < 3 && !text.equals(box.getDomProperty("value")); i++) {
            box.sendKeys(Keys.chord(Keys.COMMAND, "a"), Keys.chord(Keys.CONTROL, "a"), Keys.BACK_SPACE);
            box.sendKeys(text);
        }

        box.sendKeys(Keys.ENTER);

        // Wait for the list to refresh (the count changes, or "No Data Found!")
        try {
            wait.until(d -> {
                String now = getResultCountText();
                return (!now.isEmpty() && !now.equals(before)) || isNoDataShown(0);
            });
        } catch (Exception ignored) {
            // The count can stay the same when the search matches everyone
        }
    }

    public String getResultCountText() {

        List<WebElement> found = driver.findElements(RESULT_COUNT);

        return found.isEmpty() ? "" : found.get(0).getText().trim();
    }

    // The number in "Attendees (262)", or -1 if it is not shown
    public int getResultCount() {

        Matcher m = Pattern.compile("\\((\\d+)\\)").matcher(getResultCountText());

        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    public List<String> getVisibleNames() {

        return driver.findElements(CARD_NAMES).stream()
                .filter(el -> el.isDisplayed())
                .map(e -> e.getText().trim())
                .toList();
    }

    /*
     * Job titles of the test users, by name. The event can have two people with
     * the same name (staging has two called Yash Chaturvedi), so a test user is
     * recognised by name and job title together.
     */
    private static final Map<String, String> JOB_TITLES = new HashMap<>();

    public static void rememberJobTitle(String name, String jobTitle) {

        JOB_TITLES.put(name, jobTitle);
    }

    private By personCard(String name) {

        String jobTitle = JOB_TITLES.getOrDefault(name, "");

        return By.xpath("//section[contains(@class,'wrapper')]//h4[normalize-space()=" + Module_Page.text(name) + "]"
                + (jobTitle.isEmpty() ? "" : "[following-sibling::p[normalize-space()=" + Module_Page.text(jobTitle) + "]]"));
    }

    // True when exactly this person is in the list now, not somebody with the same name
    public boolean isPersonShown(String name) {

        return driver.findElements(personCard(name)).stream().anyMatch(el -> el.isDisplayed());
    }

    public void clickPerson(String name) {

        wait.jsClick(personCard(name));
    }

    public boolean isNoDataShown(int seconds) {

        return wait.isVisible(NO_DATA, seconds);
    }

    // Scrolls the list down. More people load while it scrolls.
    public long scrollList(int steps) {

        return wait.scrollInside(LIST_BOX, steps);
    }

    // ============================================================
    // FILTERS
    // ============================================================

    // The funnel button next to the search box
    private final @NonNull By FILTER_BUTTON =
            By.xpath("//section[contains(@class,'wrapper')]//form//button[@type='button' and contains(@class,'bg-transparent')]");

    private final @NonNull By FILTER_PANEL =
            By.xpath(OPEN_PANEL + "[.//*[@id='filterAccordion']]");

    private final @NonNull By APPLY_FILTERS =
            By.xpath(OPEN_PANEL + "//button[normalize-space()='Apply Filters']");

    public void openFilters() {

        wait.safeClick(FILTER_BUTTON);

        wait.waitForVisible(FILTER_PANEL);
    }

    public boolean isFilterOptionShown(String label) {

        return wait.isVisible(By.xpath(OPEN_PANEL + "//label[normalize-space()=" + Module_Page.text(label) + "]"), 5);
    }

    // "A-Z", "Z-A" or "Randomize"
    public void applySort(String label) {

        openFilters();

        wait.safeClick(By.xpath(OPEN_PANEL + "//label[normalize-space()=" + Module_Page.text(label) + "]"));

        List<String> before = getVisibleNames();

        wait.safeClick(APPLY_FILTERS);

        try {
            wait.until(d -> driver.findElements(FILTER_PANEL).isEmpty());
            wait.until(d -> !getVisibleNames().isEmpty() && !getVisibleNames().equals(before));
        } catch (Exception ignored) {
            // the order may already be the one asked for
        }
    }

    // ============================================================
    // PROFILE PANEL
    // ============================================================

    // Searches for the person and opens their profile panel
    public void openProfile(String name) {

        if (!WaitUtils.currentUrl(driver).contains("/directory/networking")) {
            open();
        }

        search(name);

        clickPerson(name);

        wait.waitForVisible(PROFILE_PANEL);
    }

    public boolean isProfileOpenFor(String name) {

        return wait.isVisible(By.xpath(OPEN_PANEL + "//*[normalize-space()=" + Module_Page.text(name) + "]"), 10);
    }

    // "Chat", "Schedule 1-2-1" or "Block"
    public boolean isProfileButtonShown(String label) {

        return wait.isVisible(profileButton(label), 10);
    }

    public void clickProfileButton(String label) {

        wait.safeClick(profileButton(label));
    }

    private @NonNull By profileButton(String label) {

        return By.xpath(OPEN_PANEL + "//*[self::a or self::button][normalize-space()=" + Module_Page.text(label) + "]");
    }

    private static final String CONNECT_DIALOG = "//div[contains(@class,'modal') and contains(@class,'show')]"
            + "[.//button[normalize-space()='Connect']]";

    /*
     * Two people who never chatted must connect first: Chat asks for a message,
     * and the other person has to accept it (Chats_Page.acceptRequestFrom).
     * Sends that request when it is needed. False when they are connected already.
     */
    public boolean requestChatIfNeeded(String name, String message) {

        openProfile(name);

        if (wait.isVisible(By.xpath(OPEN_PANEL + "//*[contains(normalize-space(),'Request Pending')]"), 2)) {
            return true;
        }

        clickProfileButton("Chat");

        By box = By.xpath(CONNECT_DIALOG + "//textarea");

        if (!wait.isVisible(box, 4)) {
            return false;
        }

        wait.waitForVisible(box).sendKeys(message);
        wait.safeClick(By.xpath(CONNECT_DIALOG + "//button[normalize-space()='Connect']"));
        wait.waitForInvisible(By.xpath(CONNECT_DIALOG));

        return true;
    }

    // Opens the chat with this person
    public Chat_Panel openChatWith(String name) {

        openProfile(name);

        clickProfileButton("Chat");

        Chat_Panel chat = new Chat_Panel(driver);

        chat.waitUntilOpenWith(name);

        return chat;
    }

    // ============================================================
    // SCHEDULE 1-2-1
    // ============================================================

    public void openScheduleMeetingWith(String name) {

        openProfile(name);

        clickProfileButton("Schedule 1-2-1");
    }

    // The schedule panel says no meeting times are available
    public boolean isNoSlotsShown() {

        return wait.isVisible(NO_SLOTS, 15);
    }

    // Text of the panel that is open on top
    public String getTopPanelText() {

        List<WebElement> panels = driver.findElements(By.xpath(OPEN_PANEL));

        return panels.isEmpty() ? "" : panels.get(panels.size() - 1).getText().trim();
    }
}
