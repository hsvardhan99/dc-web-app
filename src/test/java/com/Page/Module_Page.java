package com.Page;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

// Simple checks that work on any module page (My Badge, Leaderboard, ...)
public class Module_Page {

    private WebDriver driver;
    private WaitUtils wait;

    // ============================================================
    // LOCATORS
    // ============================================================

    private final @NonNull By LOGIN_REQUIRED_POPUP =
            By.xpath("//h3[normalize-space()='Login Required']");

    private final @NonNull By BADGE_IMAGE =
            By.xpath("//section[contains(@class,'wrapper')]//img[contains(@class,'img-fluid')]");

    // Empty-state message used by every list in the app
    private final @NonNull By NO_DATA =
            By.xpath("//section[contains(@class,'wrapper')]//h3[normalize-space()='No Data Found!']");

    private final @NonNull By PAGE_CONTENT =
            By.xpath("//section[contains(@class,'wrapper')]");

    // Points from rank 4 downwards (the top 3 and the "You" row are not included).
    // The last row has no bottom border, so rows are matched by their two <strong>s.
    private final @NonNull By LEADERBOARD_POINTS =
            By.xpath("//div[@id='ranking']/ul[not(contains(@class,'ranking-crown'))]/li[strong[2]]/strong[2]");

    // ============================================================
    // CONSTRUCTOR
    // ============================================================

    public Module_Page(WebDriver driver) {

        this.driver = driver;
        this.wait = new WaitUtils(driver);
    }

    // ============================================================
    // ACTIONS
    // ============================================================

    // Example: "quiz" opens https://.../eapp/quiz
    public void openModule(String module) {

        driver.get(ConfigReader.getPageUrl("/" + module));
    }

    // ============================================================
    // CHECKS
    // ============================================================

    public boolean isLoginRequiredShown() {

        return wait.isVisible(LOGIN_REQUIRED_POPUP);
    }

    public boolean isTitleShown(String title) {

        return wait.isVisible(
                By.xpath("//main//h1[normalize-space()=" + text(title) + "]")
        );
    }

    public boolean isTabShown(String tab) {

        return wait.isVisible(
                By.xpath("//section[contains(@class,'wrapper')]//a[normalize-space()=" + text(tab) + "]")
        );
    }

    // Types into the page's own search box and presses Enter
    public void searchOnPage(String text) {

        By searchBox = By.xpath("//section[contains(@class,'wrapper')]"
                + "//input[@name='search_text' or @name='text' or @name='search']");

        wait.clearAndType(searchBox, text);

        driver.findElement(searchBox).sendKeys(org.openqa.selenium.Keys.ENTER);
    }

    // Clicks a tab (sub-module) at the top of the page
    public void clickTab(String tab) {

        wait.jsClick(By.xpath("//section[contains(@class,'wrapper')]//a[normalize-space()=" + text(tab) + "]"));
    }

    public boolean isTabActive(String tab) {

        return wait.isVisible(By.xpath("//section[contains(@class,'wrapper')]//a[normalize-space()="
                + text(tab) + "][contains(concat(' ', normalize-space(@class), ' '), ' active ')]"), 10);
    }

    // Waits until the address contains this text
    public boolean isUrlContaining(String part) {

        try {
            wait.until(d -> WaitUtils.currentUrl(d).contains(part));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // Empty-state messages the app shows when a list has nothing in it
    public static final String[] EMPTY_MESSAGES = {
            "No Data Found!", "No Details Found!", "Sorry, no data available",
            "No Active Poll Yet!", "already submitted your answer", "hasn't started yet", "No Slots Available"
    };

    // True when any of the texts is shown, waiting up to the given seconds
    public boolean isAnyTextShown(int seconds, String... texts) {

        StringBuilder xpath = new StringBuilder("//section[contains(@class,'wrapper')]//*[");

        for (int i = 0; i < texts.length; i++) {
            xpath.append(i == 0 ? "" : " or ").append("contains(normalize-space(),").append(text(texts[i])).append(")");
        }

        return wait.isVisible(By.xpath(xpath + "]"), seconds);
    }

    // Which empty-state message is shown, or "" when the page has content
    public String getEmptyMessage() {

        String page = getPageText();

        for (String message : EMPTY_MESSAGES) {
            if (page.contains(message)) {
                return message;
            }
        }

        return "";
    }

    public boolean isNoDataShown() {

        return wait.isVisible(NO_DATA);
    }

    // True when the page shows the given text anywhere in its content
    public boolean isTextShown(String text) {

        return wait.isVisible(
                By.xpath("//section[contains(@class,'wrapper')]//*[contains(normalize-space(),"
                        + text(text) + ")]")
        );
    }

    public String getPageText() {

        return wait.waitForVisible(PAGE_CONTENT).getText();
    }

    public String getCurrentUrl() {

        return driver.getCurrentUrl();
    }

    /*
     * Puts text inside an XPath expression safely, even when it
     * contains an apostrophe (for example "Do's & Don'ts").
     */
    public static String text(String value) {

        if (!value.contains("'")) {
            return "'" + value + "'";
        }

        return "concat('" + value.replace("'", "', \"'\", '") + "')";
    }

    public boolean isBadgeImageShown() {

        return wait.isVisible(BADGE_IMAGE);
    }

    public List<Integer> getLeaderboardPoints() {

        List<Integer> points = new ArrayList<>();

        for (WebElement point : wait.waitForAllVisible(LEADERBOARD_POINTS)) {
            points.add(Integer.parseInt(point.getText().trim()));
        }

        return points;
    }
}
