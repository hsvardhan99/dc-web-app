package com.Utils;

import java.util.Objects;
import java.time.Duration;
import java.util.List;
import java.util.function.Function;

import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WaitUtils {

    private final WebDriver driver;
    private final WebDriverWait wait;

    private static final int DEFAULT_TIMEOUT = 20;

    public WaitUtils(WebDriver driver) {

        this.driver = driver;

        this.wait = new WebDriverWait(
                driver,
                Duration.ofSeconds(DEFAULT_TIMEOUT)
        );

        /*
         * Ignore stale elements during polling.
         * Selenium will retry the condition instead of immediately failing.
         */
        this.wait.ignoring(
                StaleElementReferenceException.class
        );
    }

    // ============================================================
    // VISIBLE
    // ============================================================

    public WebElement waitForVisible(@NonNull By locator) {

        return wait.until(
                ExpectedConditions.visibilityOfElementLocated(locator)
        );
    }

    public WebElement waitForVisible(WebElement element) {

        return wait.until(
                ExpectedConditions.visibilityOf(element)
        );
    }

    // ============================================================
    // PRESENT
    // ============================================================

    public WebElement waitForPresence(@NonNull By locator) {

        return wait.until(
                ExpectedConditions.presenceOfElementLocated(locator)
        );
    }

    // ============================================================
    // CLICKABLE
    // ============================================================

    public WebElement waitForClickable(@NonNull By locator) {

        return wait.until(
                ExpectedConditions.elementToBeClickable(locator)
        );
    }

    public WebElement waitForClickable(WebElement element) {

        return wait.until(
                ExpectedConditions.elementToBeClickable(element)
        );
    }

    // ============================================================
    // ALL VISIBLE
    // ============================================================

    public List<WebElement> waitForAllVisible(@NonNull By locator) {

        return wait.until(
                ExpectedConditions.visibilityOfAllElementsLocatedBy(locator)
        );
    }

    /*
     * Waits until at least minCount elements matching the locator
     * are visible, and returns only the visible ones. Unlike
     * waitForAllVisible, hidden matches on the page do not make
     * this wait time out.
     */
    public List<WebElement> waitForVisibleCount(@NonNull By locator, int minCount) {

        return wait.until(d -> {

            List<WebElement> visible = d.findElements(locator)
                    .stream()
                    .filter(el -> el.isDisplayed())
                    .toList();

            return visible.size() >= minCount ? visible : null;
        });
    }

    // Same as above, but only waits the given seconds and returns
    // true or false instead of failing.
    public boolean isVisibleCount(@NonNull By locator, int minCount, int seconds) {

        try {

            new WebDriverWait(driver, Duration.ofSeconds(seconds))
                    .ignoring(StaleElementReferenceException.class)
                    .until(d -> d.findElements(locator)
                            .stream()
                            .filter(el -> el.isDisplayed())
                            .count() >= minCount);

            return true;

        } catch (TimeoutException e) {

            return false;
        }
    }

    // ============================================================
    // ANY CONDITION
    // ============================================================

    // Waits until the condition returns true (or a non-null value)
    public <T> T until(Function<WebDriver, T> condition) {

        return wait.until(condition);
    }

    // ============================================================
    // INVISIBLE
    // ============================================================

    public boolean waitForInvisible(@NonNull By locator) {

        return wait.until(
                ExpectedConditions.invisibilityOfElementLocated(locator)
        );
    }

    // ============================================================
    // TEXT
    // ============================================================

    public boolean waitForText(@NonNull By locator, String text) {

        return wait.until(
                ExpectedConditions.textToBePresentInElementLocated(
                        locator,
                        text
                )
        );
    }

    // ============================================================
    // ATTRIBUTE
    // ============================================================

    public boolean waitForAttribute(
            @NonNull By locator,
            String attribute,
            String value) {

        return wait.until(
                ExpectedConditions.attributeToBe(
                        locator,
                        attribute,
                        value
                )
        );
    }

    // ============================================================
    // PAGE LOAD
    // ============================================================

    public void waitForPageLoad() {

        new WebDriverWait(
                driver,
                Duration.ofSeconds(DEFAULT_TIMEOUT)
        ).until(webDriver ->
                "complete".equals(((JavascriptExecutor) webDriver)
                        .executeScript("return document.readyState"))
        );
    }

    // ============================================================
    // SCROLL
    // ============================================================

    public void scrollIntoView(WebElement element) {

        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block:'center', inline:'nearest'});",
                element
        );
    }

    /*
     * Scrolls the whole page down in steps, so that parts that load
     * while scrolling (lazy images, more items) get a chance to load.
     * Returns how far down the page is now, in pixels.
     */
    public long scrollToBottom() {

        JavascriptExecutor js = (JavascriptExecutor) driver;

        for (int step = 0; step < 60; step++) {

            Boolean atBottom = (Boolean) js.executeScript(
                    "window.scrollBy(0, window.innerHeight * 0.9);"
                    + "return Math.ceil(window.scrollY + window.innerHeight)"
                    + " >= document.documentElement.scrollHeight - 2;");

            pause(250);

            if (Boolean.TRUE.equals(atBottom)) {
                break;
            }
        }

        return getPageScrollY();
    }

    public void scrollToTop() {

        ((JavascriptExecutor) driver).executeScript("window.scrollTo(0, 0);");
    }

    public long getPageScrollY() {

        return ((Number) Objects.requireNonNull(((JavascriptExecutor) driver)
                .executeScript("return Math.round(window.scrollY);"), "No scroll position")).longValue();
    }

    // True when the page is taller than the window (so it needs scrolling)
    public boolean isPageScrollable() {

        return Boolean.TRUE.equals(((JavascriptExecutor) driver).executeScript(
                "return document.documentElement.scrollHeight > window.innerHeight + 10;"));
    }

    /*
     * Some lists scroll inside their own box instead of the page
     * (Networking, Leaderboard, Time Zone, ...). This scrolls that box
     * down in steps and returns how far down it is now, in pixels.
     */
    public long scrollInside(@NonNull By container, int steps) {

        JavascriptExecutor js = (JavascriptExecutor) driver;

        long top = 0;
        int retries = 0;

        for (int step = 0; step < steps; step++) {

            // Find the box again each time: lists are often redrawn while loading
            WebElement box = waitForPresence(container);

            try {
                top = ((Number) Objects.requireNonNull(js.executeScript(
                        "arguments[0].scrollTop += arguments[0].clientHeight * 0.9;"
                        + "return Math.round(arguments[0].scrollTop);", box), "No scroll position")).longValue();
            } catch (StaleElementReferenceException e) {
                if (++retries <= 5) {
                    step--; // redrawn just now, try this step again
                }
                continue;
            }

            pause(300);
        }

        return top;
    }

    public void scrollInsideToTop(@NonNull By container) {

        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollTop = 0;", waitForPresence(container));
    }

    private static void pause(long millis) {

        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ============================================================
    // SAFE CLICK
    // ============================================================

    public void safeClick(@NonNull By locator) {

        WebElement element = waitForClickable(locator);

        scrollIntoView(element);

        try {

            element.click();

        } catch (Exception e) {

            /*
             * Normal Selenium click failed.
             * Use JavaScript as a fallback only.
             */

            ((JavascriptExecutor) driver).executeScript(
                    "arguments[0].click();",
                    element
            );
        }
    }

    /*
     * Clicks with JavaScript. For items that are present but hidden
     * by a slider (for example the day buttons on Sessions).
     */
    public void jsClick(@NonNull By locator) {

        WebElement element = waitForPresence(locator);

        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block:'center', inline:'center'});"
                + "arguments[0].click();", element);
    }

    public void safeClick(WebElement element) {

        waitForClickable(element);

        scrollIntoView(element);

        try {

            element.click();

        } catch (Exception e) {

            ((JavascriptExecutor) driver).executeScript(
                    "arguments[0].click();",
                    element
            );
        }
    }

    // ============================================================
    // SAFE TYPE
    // ============================================================

    public void clearAndType(
            @NonNull By locator,
            String value) {

        WebElement element = waitForVisible(locator);

        scrollIntoView(element);

        waitForClickable(element);

        element.clear();

        element.sendKeys(value);
    }

    // ============================================================
    // NULL-SAFE READS
    // ============================================================

    // The browser's address, or "" when Selenium cannot tell (getCurrentUrl() may return null)
    public static @NonNull String currentUrl(WebDriver driver) {

        String url = driver.getCurrentUrl();

        return url == null ? "" : url;
    }

    // The attribute's value, or "" when the element does not have it (getAttribute() returns null then)
    public static @NonNull String attribute(WebElement element, @NonNull String name) {

        String value = element.getAttribute(name);

        return value == null ? "" : value;
    }

    // ============================================================
    // OPTIONAL WAIT
    // ============================================================

    public boolean isVisible(@NonNull By locator) {

        try {

            return waitForVisible(locator).isDisplayed();

        } catch (TimeoutException e) {

            return false;
        }
    }

    // Like isVisible, but waits only the given seconds
    public boolean isVisible(@NonNull By locator, int seconds) {

        try {

            new WebDriverWait(driver, Duration.ofSeconds(seconds))
                    .ignoring(StaleElementReferenceException.class)
                    .until(ExpectedConditions.visibilityOfElementLocated(locator));

            return true;

        } catch (TimeoutException e) {

            return false;
        }
    }

    // Visible text of the element, or "" if it does not appear
    public String getTextIfVisible(@NonNull By locator, int seconds) {

        return isVisible(locator, seconds)
                ? driver.findElement(locator).getText().trim()
                : "";
    }
}