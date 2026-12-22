package com.Page;

import java.util.List;

import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

// Sessions: a slider of event days, and the sessions of the chosen day
public class Sessions_Page {

    private final WebDriver driver;
    private final WaitUtils wait;

    // The day buttons ("15th Dec / Day 5"). Most are hidden by the slider.
    private final @NonNull By DAY_LABELS =
            By.xpath("//section[contains(@class,'wrapper')]//li[contains(@class,'carousel__slide')]//button/b");

    // Time of each session, for example "15th Dec, 2026 | 2:00 PM - 4:00 PM"
    private final @NonNull By SESSION_TIMES =
            By.xpath("//section[contains(@class,'wrapper')]//*[contains(text(),' | ') and contains(text(),'M - ')]");

    private final @NonNull By NO_DATA =
            By.xpath("//section[contains(@class,'wrapper')]//h3[normalize-space()='No Data Found!']");

    public Sessions_Page(WebDriver driver) {

        this.driver = driver;
        this.wait = new WaitUtils(driver);
    }

    public void open() {

        driver.get(ConfigReader.getPageUrl("/sessions"));

        wait.waitForPresence(DAY_LABELS);
    }

    public List<String> getDayLabels() {

        return driver.findElements(DAY_LABELS).stream()
                .map(e -> WaitUtils.attribute(e, "textContent").trim())
                .toList();
    }

    private @NonNull By dayButton(String day) {

        return By.xpath("//section[contains(@class,'wrapper')]//li[contains(@class,'carousel__slide')]//button[b[normalize-space()="
                + Module_Page.text(day) + "]]");
    }

    public void selectDay(String day) {

        wait.jsClick(dayButton(day));

        // Wait for the list of that day: sessions or "No Data Found!"
        try {
            wait.until(d -> isDaySelected(day) && (!d.findElements(SESSION_TIMES).isEmpty()
                    || !d.findElements(NO_DATA).isEmpty()));
            Thread.sleep(1500);
        } catch (Exception ignored) {
            // the checks in the test report what is wrong
        }
    }

    public boolean isDaySelected(String day) {

        List<WebElement> button = driver.findElements(dayButton(day));

        return !button.isEmpty() && (" " + button.get(0).getAttribute("class") + " ").contains(" active ");
    }

    public int getSessionCount() {

        return (int) driver.findElements(SESSION_TIMES).stream().filter(el -> el.isDisplayed()).count();
    }

    public boolean isNoDataShown() {

        return driver.findElements(NO_DATA).stream().anyMatch(el -> el.isDisplayed());
    }
}
