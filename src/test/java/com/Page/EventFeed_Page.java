package com.Page;

import java.util.ArrayList;
import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

// Event Feed: posts from attendees, with likes and comments.
public class EventFeed_Page {

    private WebDriver driver;
    private WaitUtils wait;

    // ============================================================
    // LOCATORS
    // ============================================================

    // One box per post
    private final By POSTS =
            By.xpath("//section[contains(@class,'wrapper')]"
                    + "//div[contains(@class,'rounded-1x') and contains(@class,'bg-light')][.//h5]");

    // Inside a post
    private final By AUTHOR = By.xpath(".//h5");
    private final By DATE = By.xpath(".//small");
    private final By MENU_BUTTON = By.xpath(".//a[@data-bs-toggle='dropdown'][.//i[contains(@class,'three-dots')]]");
    private final By MENU_ITEMS = By.xpath(".//ul[contains(@class,'dropdown-menu')]//span");
    private final By COMMENT_LINK = By.xpath(".//a[normalize-space()='Comment']");

    // "What do you want to talk about?" opens the new-post panel
    private final By NEW_POST_OPENER =
            By.xpath("//section[contains(@class,'wrapper')]//a[normalize-space()='What do you want to talk about?']");

    private final By NEW_POST_PANEL =
            By.xpath("//div[contains(@class,'offcanvas')][.//textarea[@id='text']]");

    private final By NEW_POST_TEXT = By.id("text");

    private final By PUBLISH =
            By.xpath("//div[contains(@class,'offcanvas')]//button[normalize-space()='Publish']");

    // The comment panel that is open now. (The class must be exactly
    // "show": contains(@class,'show') would also match "showing".)
    private static final String OPEN_PANEL =
            "//div[contains(concat(' ', normalize-space(@class), ' '), ' offcanvas ')"
            + " and contains(concat(' ', normalize-space(@class), ' '), ' show ')]"
            + "[.//textarea[@id='content']]";

    private final By OPEN_COMMENT_PANEL = By.xpath(OPEN_PANEL);

    private final By COMMENT_TEXT = By.xpath(OPEN_PANEL + "//textarea[@id='content']");

    private final By SEND_COMMENT =
            By.xpath(OPEN_PANEL + "//form[contains(@class,'footer-comment-box')]//button[@type='submit']");

    // Comments listed in the open comment panel
    private final By COMMENTS_IN_PANEL =
            By.xpath(OPEN_PANEL + "//div[contains(@class,'offcanvas-body')]/*");

    private final By COMMENT_ERROR =
            By.xpath(OPEN_PANEL + "//*[contains(@class,'text-danger')]");

    // ============================================================
    // CONSTRUCTOR
    // ============================================================

    public EventFeed_Page(WebDriver driver) {

        this.driver = driver;
        this.wait = new WaitUtils(driver);
    }

    // ============================================================
    // POSTS
    // ============================================================

    public void openFeed() {

        driver.get(ConfigReader.getProperty("url").replace("/home", "/event-feeds"));

        wait.waitForVisible(NEW_POST_OPENER);
    }

    public List<WebElement> getPosts() {

        return wait.waitForAllVisible(POSTS);
    }

    public String getAuthor(WebElement post) {

        return post.findElement(AUTHOR).getText().trim();
    }

    public String getDate(WebElement post) {

        return post.findElement(DATE).getText().trim();
    }

    // Author and date of the newest post, e.g. "Mukesh Suthar | 17th Dec, 2026 | 4:02 PM"
    public String getNewestPostSignature() {

        WebElement first = getPosts().get(0);

        return getAuthor(first) + " | " + getDate(first);
    }

    // Opens the "..." menu on a post and returns its options
    public List<String> getPostMenuOptions(WebElement post) {

        wait.safeClick(post.findElement(MENU_BUTTON));

        List<String> options = new ArrayList<>();

        wait.until(d -> post.findElements(MENU_ITEMS).stream().anyMatch(WebElement::isDisplayed));

        for (WebElement item : post.findElements(MENU_ITEMS)) {

            if (item.isDisplayed()) {
                options.add(item.getText().trim());
            }
        }

        return options;
    }

    // ============================================================
    // NEW POST
    // ============================================================

    public void openNewPost() {

        wait.safeClick(NEW_POST_OPENER);

        wait.waitForVisible(NEW_POST_TEXT);
    }

    public void typePost(String text) {

        wait.clearAndType(NEW_POST_TEXT, text);
    }

    public void clickPublish() {

        wait.safeClick(PUBLISH);
    }

    public boolean isNewPostPanelOpen() {

        List<WebElement> panels = driver.findElements(NEW_POST_PANEL);

        return !panels.isEmpty() && panels.get(0).getAttribute("class").contains("show");
    }

    // ============================================================
    // COMMENTS
    // ============================================================

    public void openComments(WebElement post) {

        wait.safeClick(post.findElement(COMMENT_LINK));

        wait.waitForVisible(OPEN_COMMENT_PANEL);
    }

    public int getCommentCountInPanel() {

        return driver.findElements(COMMENTS_IN_PANEL).size();
    }

    // e.g. "The comment field is required."
    public String getCommentError() {

        return wait.getTextIfVisible(COMMENT_ERROR, 5);
    }

    public boolean isCommentPanelOpen() {

        return !driver.findElements(OPEN_COMMENT_PANEL).isEmpty();
    }

    public void sendComment(String text) {

        WebElement box = wait.waitForVisible(COMMENT_TEXT);

        box.clear();

        if (!text.isEmpty()) {
            box.sendKeys(text);
        }

        wait.safeClick(SEND_COMMENT);
    }
}
