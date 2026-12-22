package com.Page;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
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
    private final @NonNull By POSTS =
            By.xpath("//section[contains(@class,'wrapper')]"
                    + "//div[contains(@class,'rounded-1x') and contains(@class,'bg-light')][.//h5]");

    // Inside a post
    private final @NonNull By AUTHOR = By.xpath(".//h5");
    private final @NonNull By DATE = By.xpath(".//small");
    private final @NonNull By MENU_BUTTON = By.xpath(".//a[@data-bs-toggle='dropdown'][.//i[contains(@class,'three-dots')]]");
    private final @NonNull By MENU_ITEMS = By.xpath(".//ul[contains(@class,'dropdown-menu')]//span");
    private final @NonNull By COMMENT_LINK = By.xpath(".//a[normalize-space()='Comment']");

    // "What do you want to talk about?" opens the new-post panel
    private final @NonNull By NEW_POST_OPENER =
            By.xpath("//section[contains(@class,'wrapper')]//a[normalize-space()='What do you want to talk about?']");

    private final @NonNull By NEW_POST_PANEL =
            By.xpath("//div[contains(@class,'offcanvas')][.//textarea[@id='text']]");

    private final @NonNull By NEW_POST_TEXT = By.id("text");

    private final @NonNull By PUBLISH =
            By.xpath("//div[contains(@class,'offcanvas')]//button[normalize-space()='Publish']");

    // The comment panel that is open now. (The class must be exactly
    // "show": contains(@class,'show') would also match "showing".)
    private static final String OPEN_PANEL =
            "//div[contains(concat(' ', normalize-space(@class), ' '), ' offcanvas ')"
            + " and contains(concat(' ', normalize-space(@class), ' '), ' show ')]"
            + "[.//textarea[@id='content']]";

    private final @NonNull By OPEN_COMMENT_PANEL = By.xpath(OPEN_PANEL);

    private final @NonNull By COMMENT_TEXT = By.xpath(OPEN_PANEL + "//textarea[@id='content']");

    private final @NonNull By SEND_COMMENT =
            By.xpath(OPEN_PANEL + "//form[contains(@class,'footer-comment-box')]//button[@type='submit']");

    // Comments listed in the open comment panel
    private final @NonNull By COMMENTS_IN_PANEL =
            By.xpath(OPEN_PANEL + "//div[contains(@class,'offcanvas-body')]/*");

    private final @NonNull By COMMENT_ERROR =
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

        driver.get(ConfigReader.getPageUrl("/event-feeds"));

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

        wait.until(d -> post.findElements(MENU_ITEMS).stream().anyMatch(el -> el.isDisplayed()));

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

        return !panels.isEmpty() && WaitUtils.attribute(panels.get(0), "class").contains("show");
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

    // ============================================================
    // ONE POST, FOUND BY ITS TEXT
    // ============================================================
    //
    // The tests publish posts with a unique text, and then find the post
    // by that text. The post is looked up again each time, because the
    // feed re-draws itself after every action.

    // Reactions in the order the app shows them
    public static final String[] REACTIONS = {"Like", "Love", "Care", "Haha", "Wow"};

    private static final String OPEN_MODAL =
            "//div[contains(concat(' ', normalize-space(@class), ' '), ' modal ')"
            + " and contains(concat(' ', normalize-space(@class), ' '), ' show ')]";

    private final @NonNull By NEW_POST_PHOTOS = By.xpath("//div[contains(@class,'offcanvas')][.//textarea[@id='text']]//input[@name='media']");

    private final @NonNull By NEW_POST_PHOTO_PREVIEWS =
            By.xpath("//div[contains(@class,'offcanvas')][.//textarea[@id='text']]//img[starts-with(@src,'blob:')]");

    private final @NonNull By NEW_POST_PHOTO_COUNT =
            By.xpath("//div[contains(@class,'offcanvas')][.//textarea[@id='text']]//small[contains(normalize-space(),'photos')]");

    private final @NonNull By NEW_POST_REMOVE_PHOTO =
            By.xpath("//div[contains(@class,'offcanvas')][.//textarea[@id='text']]//a[@aria-label='Remove photo']");

    private @NonNull By post(String text) {

        return By.xpath("(" + POSTS_XPATH + "[.//p[contains(normalize-space(), " + Module_Page.text(text) + ")]])[1]");
    }

    private static final String POSTS_XPATH =
            "//section[contains(@class,'wrapper')]"
            + "//div[contains(@class,'rounded-1x') and contains(@class,'bg-light')][.//h5]";

    public boolean isPostShown(String text, int seconds) {

        return wait.isVisible(post(text), seconds);
    }

    // Waits until the post is gone, after the feed is reloaded
    public boolean isPostGone(String text) {

        openFeed();

        return !wait.isVisible(post(text), 5);
    }

    public WebElement findPost(String text) {

        return wait.waitForVisible(post(text));
    }

    // Photos chosen in the new-post panel ("1/5 photos")
    public void attachPhotos(Path... photos) {

        WebElement input = driver.findElement(NEW_POST_PHOTOS);

        for (Path photo : photos) {
            input.sendKeys(photo.toAbsolutePath().toString());
        }

        wait.isVisibleCount(NEW_POST_PHOTO_PREVIEWS, photos.length, 10);
    }

    public int getAttachedPhotoCount() {

        return (int) driver.findElements(NEW_POST_PHOTO_PREVIEWS).stream().filter(el -> el.isDisplayed()).count();
    }

    // e.g. "1/5 photos", or "" when no photo is attached
    public String getPhotoCountText() {

        return wait.getTextIfVisible(NEW_POST_PHOTO_COUNT, 3);
    }

    public void removeFirstAttachedPhoto() {

        int before = getAttachedPhotoCount();

        wait.jsClick(NEW_POST_REMOVE_PHOTO);

        wait.until(d -> getAttachedPhotoCount() < before);
    }

    // Writes and publishes a post, then waits for "Posted Successfully!"
    public String publishPost(String text, Path... photos) {

        openNewPost();

        typePost(text);

        if (photos.length > 0) {
            attachPhotos(photos);
        }

        clickPublish();

        return getToast(20);
    }

    public String getAuthorOf(String postText) {

        return findPost(postText).findElement(AUTHOR).getText().trim();
    }

    // Number of photos shown in the published post
    public int getPhotoCountOf(String postText) {

        // Photos load lazily, so count them whether or not they are on screen yet
        return findPost(postText).findElements(By.xpath(".//img[contains(@src,'/posts/')]")).size();
    }

    /*
     * Right after the feed loads, the app has not yet worked out which
     * posts are the user's own, and every post briefly offers "Report
     * Post". This waits until the post offers "Delete Post", for up to the
     * given seconds, and says whether it did.
     */
    public boolean waitUntilOwnPost(String postText, int seconds) {

        try {
            new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(seconds))
                    .ignoring(org.openqa.selenium.StaleElementReferenceException.class)
                    .until(d -> !findPost(postText).findElements(DELETE_POST).isEmpty());
            return true;
        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    // "Delete Post" sits in a <div>, "Share Post" in a link, so match any parent
    private final @NonNull By DELETE_POST = By.xpath(".//span[normalize-space()='Delete Post']/parent::*");

    // Options of the "..." menu of the post: "Share Post", "Delete Post", "Report Post"
    public List<String> getMenuOptionsOf(String postText) {

        waitUntilOwnPost(postText, 8);

        WebElement found = findPost(postText);

        js("arguments[0].click();", found.findElement(MENU_BUTTON));

        wait.until(d -> found.findElements(MENU_ITEMS).stream().anyMatch(el -> el.isDisplayed()));

        List<String> options = found.findElements(MENU_ITEMS).stream()
                .filter(el -> el.isDisplayed()).map(e -> e.getText().trim()).toList();

        js("arguments[0].click();", found.findElement(MENU_BUTTON)); // close the menu

        return options;
    }

    // Picks a reaction (Like, Love, Care, Haha, Wow). Picking the one already
    // chosen takes the reaction away again.
    public void react(String postText, String reaction) {

        WebElement found = findPost(postText);

        String before = getReactionLabel(postText);

        js("arguments[0].click();", found.findElement(By.xpath(".//div[contains(@class,'like')]/a")));

        js("arguments[0].click();", found.findElement(By.xpath(".//div[contains(@class,'like')]//a[@title="
                + Module_Page.text(reaction) + "]")));

        try {
            wait.until(d -> !getReactionLabel(postText).equals(before) || before.equals(reaction));
            Thread.sleep(1500); // let the count update
        } catch (Exception ignored) {
            // the test checks the result
        }
    }

    // The text of the reaction button: "Like" when none is chosen, or the chosen one
    public String getReactionLabel(String postText) {

        return findPost(postText).findElement(By.xpath(".//div[contains(@class,'like')]/a")).getText().trim();
    }

    // Number of reactions shown under the post (0 when none)
    public int getReactionCount(String postText) {

        List<WebElement> count = findPost(postText).findElements(
                By.xpath(".//div[contains(@class,'border-bottom')]/div[contains(@class,'col')]//small"));

        if (count.isEmpty() || count.get(0).getText().isBlank()) {
            return 0;
        }

        return Integer.parseInt(count.get(0).getText().replaceAll("\\D", ""));
    }

    // Number in "2 Comments" under the post (0 when none)
    public int getCommentCount(String postText) {

        List<WebElement> count = findPost(postText).findElements(
                By.xpath(".//div[contains(@class,'border-bottom')]//small[contains(normalize-space(),'Comment')]"));

        if (count.isEmpty()) {
            return 0;
        }

        String digits = count.get(0).getText().replaceAll("\\D", "");

        return digits.isEmpty() ? 0 : Integer.parseInt(digits);
    }

    // Opens the list of who reacted and returns its text,
    // e.g. "Reactions All(2) 1 1 Avinash Sain ... Mukesh Suthar ..."
    public String openReactionsList(String postText) {

        // The small reaction icons next to the count open the list
        js("arguments[0].click();", findPost(postText).findElement(
                By.xpath(".//div[contains(@class,'border-bottom')]//div[contains(@class,'circle-sm')]")));

        By panel = By.xpath(Networking_Page.OPEN_PANEL + "[.//*[normalize-space()='Reactions']]");

        // "All" and "(2)" can be separate pieces of text, so ignore spaces
        wait.until(d -> !d.findElements(panel).isEmpty()
                && WaitUtils.attribute(d.findElement(panel), "textContent").replaceAll("\\s+", "").contains("All("));

        return WaitUtils.attribute(driver.findElement(panel), "textContent").replaceAll("\\s+", " ")
                .replaceAll("All \\(", "All(").replaceAll("\\( ", "(").replaceAll(" \\)", ")").trim();
    }

    public void openCommentsOf(String postText) {

        openComments(findPost(postText));
    }

    // "Total 2 Comments"
    public String getCommentPanelTitle() {

        return wait.waitForVisible(By.xpath(OPEN_PANEL + "//div[contains(@class,'offcanvas-header')]"))
                .getText().replaceAll("\\s+", " ").trim();
    }

    private @NonNull By commentBy(String author, String text) {

        return By.xpath(OPEN_PANEL + "//div[contains(@class,'offcanvas-body')]/div[.//span[normalize-space()="
                + Module_Page.text(author) + "] and .//p[normalize-space()=" + Module_Page.text(text) + "]]");
    }

    public boolean isCommentShown(String author, String text, int seconds) {

        return wait.isVisible(commentBy(author, text), seconds);
    }

    // Options in the "..." menu of a comment: "Delete" (own) or "Report" (someone else's)
    public List<String> getCommentMenuOptions(String author, String text) {

        WebElement comment = wait.waitForVisible(commentBy(author, text));

        return comment.findElements(By.xpath(".//ul[contains(@class,'dropdown-menu')]//span")).stream()
                .map(e -> WaitUtils.attribute(e, "textContent").trim()).toList();
    }

    /*
     * Deletes a comment through its "..." menu. Returns the text of the
     * confirmation dialog. With confirm=false the dialog is cancelled.
     */
    public String deleteComment(String author, String text, boolean confirm) {

        WebElement comment = wait.waitForVisible(commentBy(author, text));

        js("arguments[0].click();", comment.findElement(By.xpath(".//a[@data-bs-toggle='dropdown']")));

        js("arguments[0].click();", comment.findElement(By.xpath(".//span[normalize-space()='Delete']/parent::*")));

        return answerDialog(confirm);
    }

    /*
     * Deletes a post through its "..." menu. Returns the text of the
     * confirmation dialog. With confirm=false the dialog is cancelled.
     */
    public String deletePost(String postText, boolean confirm) {

        if (!waitUntilOwnPost(postText, 20)) {
            throw new AssertionError("The post never offered Delete Post: " + postText);
        }

        WebElement found = findPost(postText);

        js("arguments[0].click();", found.findElement(MENU_BUTTON));

        js("arguments[0].click();", found.findElement(DELETE_POST));

        return answerDialog(confirm);
    }

    /*
     * Safety net: deletes every post of this user that starts with
     * "[Automation test]", in case a test stopped before its own clean-up.
     * Returns how many were deleted.
     */
    public int deleteOwnTestPosts() {

        int deleted = 0;

        for (int i = 0; i < 20; i++) {

            openFeed();

            wait.isVisible(POSTS, 10);

            List<WebElement> own = driver.findElements(By.xpath(POSTS_XPATH
                    + "[.//p[starts-with(normalize-space(),'[Automation test]')]][.//span[normalize-space()='Delete Post']]"));

            if (own.isEmpty()) {

                // The menu may not be ready yet: look once more after a moment
                try {
                    Thread.sleep(3000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }

                own = driver.findElements(By.xpath(POSTS_XPATH
                        + "[.//p[starts-with(normalize-space(),'[Automation test]')]][.//span[normalize-space()='Delete Post']]"));

                if (own.isEmpty()) {
                    return deleted;
                }
            }

            String text = own.get(0).findElement(By.xpath(".//p[starts-with(normalize-space(),'[Automation test]')]")).getText().trim();

            deletePost(text.length() > 60 ? text.substring(0, 60) : text, true);

            System.out.println("Deleted a leftover test post: " + text);

            deleted++;
        }

        return deleted;
    }

    // Clicks Share Post. Returns the message shown, or "" when the
    // browser opened its own share window instead.
    public String sharePost(String postText) {

        WebElement found = findPost(postText);

        js("arguments[0].click();", found.findElement(MENU_BUTTON));

        js("arguments[0].click();", found.findElement(By.xpath(".//span[normalize-space()='Share Post']/parent::*")));

        return getToast(5);
    }

    private String answerDialog(boolean confirm) {

        By dialog = By.xpath(OPEN_MODAL);

        String message = wait.waitForVisible(dialog).getText().replaceAll("\\s+", " ").trim();

        wait.jsClick(By.xpath(OPEN_MODAL + "//button[normalize-space()=" + (confirm ? "'Confirm'" : "'Cancel'") + "]"));

        wait.waitForInvisible(dialog);

        return message;
    }

    // The message in the pop-up at the top ("Posted Successfully!"), read
    // straight from the page because it only shows for a few seconds
    public String getToast(int seconds) {

        for (int i = 0; i < seconds * 2; i++) {

            Object text = js("return [...document.querySelectorAll('[class*=toast]')].map(e => e.textContent.trim())"
                    + ".find(t => t.length > 0) || '';");

            if (text != null && !String.valueOf(text).isEmpty()) {
                return String.valueOf(text).replaceAll("\\s+", " ").trim();
            }

            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        return "";
    }

    private Object js(@NonNull String script, @Nullable Object @NonNull ... args) {

        return ((JavascriptExecutor) driver).executeScript(script, args);
    }
}
