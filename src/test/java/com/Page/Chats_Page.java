package com.Page;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

/*
 * Chats (/chat/users). A drop-down at the top switches between three lists:
 *   Active Chats       conversations you have
 *   Request Received   people who asked to chat with you
 *   Requested Chats    people you asked to chat with
 * Each list shows "Total N Found", then the people or "No Data Found!".
 */
public class Chats_Page {

    public static final String[] LISTS = {"Active Chats", "Request Received", "Requested Chats"};

    private final WebDriver driver;
    private final WaitUtils wait;

    private static final String PAGE = "//section[contains(@class,'wrapper')]";

    // The drop-down button shows the name of the list that is open
    private final @NonNull By LIST_BUTTON = By.xpath(PAGE + "//a[@data-bs-toggle='dropdown' and contains(@class,'mw-150')]");

    private final @NonNull By LIST_OPTIONS = By.xpath(PAGE + "//ul[contains(@class,'dropdown-menu')]//a");

    private final @NonNull By TOTAL = By.xpath(PAGE + "//h3[starts-with(normalize-space(),'Total ')]");

    private final @NonNull By NO_DATA = By.xpath(PAGE + "//h3[normalize-space()='No Data Found!']");

    private final @NonNull By SEARCH = By.xpath(PAGE + "//input[@placeholder='Search Here']");

    // Names of the people in the list
    private final @NonNull By NAMES = By.xpath(PAGE + "//*[self::h4 or self::h5 or self::h6][normalize-space()]");

    public Chats_Page(WebDriver driver) {

        this.driver = driver;
        this.wait = new WaitUtils(driver);
    }

    public void open() {

        driver.get(ConfigReader.getPageUrl("/chat/users"));

        wait.waitForVisible(TOTAL);

        // The page says "Total 0 Found" while the list is still loading
        for (int i = 0; i < 16 && getTotal() == 0; i++) {
            App_Page.sleep(500);
        }
    }

    // The name on the drop-down button, e.g. "Active Chats"
    public String getOpenList() {

        return wait.waitForVisible(LIST_BUTTON).getText().trim();
    }

    // Opens the drop-down and returns its choices
    public List<String> getListChoices() {

        wait.jsClick(LIST_BUTTON);

        wait.isVisibleCount(LIST_OPTIONS, 1, 5);

        List<String> choices = driver.findElements(LIST_OPTIONS).stream()
                .map(e -> WaitUtils.attribute(e, "textContent").trim()).toList();

        wait.jsClick(LIST_BUTTON); // close it again

        return choices;
    }

    public void showList(String list) {

        wait.jsClick(LIST_BUTTON);

        wait.jsClick(By.xpath(PAGE + "//ul[contains(@class,'dropdown-menu')]//a[normalize-space()="
                + Module_Page.text(list) + "]"));

        try {
            wait.until(d -> getOpenList().equals(list));
            Thread.sleep(2000); // the list reloads
        } catch (Exception ignored) {
            // the test checks getOpenList()
        }
    }

    // The N in "Total N Found", or -1 when it is not shown
    public int getTotal() {

        Matcher m = Pattern.compile("Total (\\d+) Found").matcher(wait.getTextIfVisible(TOTAL, 10));

        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    public boolean isNoDataShown() {

        return wait.isVisible(NO_DATA, 5);
    }

    public List<String> getNames() {

        return driver.findElements(NAMES).stream()
                .filter(el -> el.isDisplayed())
                .map(e -> e.getText().trim())
                .filter(n -> !n.startsWith("Total ") && !n.equals("No Data Found!"))
                .toList();
    }

    // Accepts this person's chat request
    public void acceptRequestFrom(String name) {

        open();
        showList("Request Received");

        wait.jsClick(By.xpath(PAGE + "//h4[normalize-space()=" + Module_Page.text(name) + "]"));

        By accept = By.xpath(Networking_Page.OPEN_PANEL + "//button[normalize-space()='Accept']");

        wait.safeClick(accept);

        wait.until(d -> d.findElements(By.xpath(Networking_Page.OPEN_PANEL
                + "//*[contains(text(),'please accept request')]")).isEmpty());
    }

    public void search(String text) {

        WebElement box = wait.waitForVisible(SEARCH);

        box.sendKeys(Keys.chord(Keys.COMMAND, "a"), Keys.chord(Keys.CONTROL, "a"), Keys.BACK_SPACE);
        box.sendKeys(text);
        box.sendKeys(Keys.ENTER);

        try {
            Thread.sleep(2500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public String getPageText() {

        return wait.waitForVisible(By.xpath(PAGE)).getText().replaceAll("\\s+", " ").trim();
    }
}
