package com.Utils;

import java.time.Duration;
import java.util.List;
import java.util.function.Function;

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

    public WebElement waitForVisible(By locator) {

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

    public WebElement waitForPresence(By locator) {

        return wait.until(
                ExpectedConditions.presenceOfElementLocated(locator)
        );
    }

    // ============================================================
    // CLICKABLE
    // ============================================================

    public WebElement waitForClickable(By locator) {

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

    public List<WebElement> waitForAllVisible(By locator) {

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
    public List<WebElement> waitForVisibleCount(By locator, int minCount) {

        return wait.until(d -> {

            List<WebElement> visible = d.findElements(locator)
                    .stream()
                    .filter(WebElement::isDisplayed)
                    .toList();

            return visible.size() >= minCount ? visible : null;
        });
    }

    // Same as above, but only waits the given seconds and returns
    // true or false instead of failing.
    public boolean isVisibleCount(By locator, int minCount, int seconds) {

        try {

            new WebDriverWait(driver, Duration.ofSeconds(seconds))
                    .ignoring(StaleElementReferenceException.class)
                    .until(d -> d.findElements(locator)
                            .stream()
                            .filter(WebElement::isDisplayed)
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

    public boolean waitForInvisible(By locator) {

        return wait.until(
                ExpectedConditions.invisibilityOfElementLocated(locator)
        );
    }

    // ============================================================
    // TEXT
    // ============================================================

    public boolean waitForText(By locator, String text) {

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
            By locator,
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
                ((JavascriptExecutor) webDriver)
                        .executeScript("return document.readyState")
                        .equals("complete")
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

    // ============================================================
    // SAFE CLICK
    // ============================================================

    public void safeClick(By locator) {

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
            By locator,
            String value) {

        WebElement element = waitForVisible(locator);

        scrollIntoView(element);

        waitForClickable(element);

        element.clear();

        element.sendKeys(value);
    }

    // ============================================================
    // OPTIONAL WAIT
    // ============================================================

    public boolean isVisible(By locator) {

        try {

            return waitForVisible(locator).isDisplayed();

        } catch (TimeoutException e) {

            return false;
        }
    }

    // Like isVisible, but waits only the given seconds
    public boolean isVisible(By locator, int seconds) {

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
    public String getTextIfVisible(By locator, int seconds) {

        return isVisible(locator, seconds)
                ? driver.findElement(locator).getText().trim()
                : "";
    }
}