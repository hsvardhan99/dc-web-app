package com.Page;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import com.Utils.AppNames;
import com.Utils.WaitUtils;

public class Exhibitors_Page {

    private WebDriver driver;
    private WaitUtils wait;

    // ============================================================
    // LOCATORS
    // ============================================================

    private final @NonNull By SEARCH_BOX =
            By.xpath("//main//input[@name='text']");

    // The heading with the total, for example "Partners (29)"
    private static final String HEADING =
            "//main//h3[starts-with(normalize-space(),'" + AppNames.EXHIBITORS + " (')]";

    // Names below that heading (Featured are not included)
    private final @NonNull By EXHIBITOR_NAMES =
            By.xpath(HEADING + "/following::h5[contains(@class,'text-capitalize')]");

    private final @NonNull By NO_DATA =
            By.xpath("//section[contains(@class,'wrapper')]//h3[normalize-space()='No Data Found!']");

    // ============================================================
    // CONSTRUCTOR
    // ============================================================

    public Exhibitors_Page(WebDriver driver) {

        this.driver = driver;
        this.wait = new WaitUtils(driver);
    }

    // ============================================================
    // ACTIONS
    // ============================================================

    public List<String> getExhibitorNames() {

        List<String> names = new ArrayList<>();

        for (WebElement name : wait.waitForAllVisible(EXHIBITOR_NAMES)) {
            names.add(name.getText().trim());
        }

        return names;
    }

    public void searchExhibitor(String name) {

        wait.clearAndType(SEARCH_BOX, name);

        // The app searches only after Enter is pressed
        driver.findElement(SEARCH_BOX).sendKeys(Keys.ENTER);

        // Wait until the searched exhibitor is first in the list
        wait.waitForText(EXHIBITOR_NAMES, name);
    }

    // Searches for text that should match nothing,
    // then waits for the "No Data Found!" message.
    public boolean searchShowsNoData(String text) {

        wait.clearAndType(SEARCH_BOX, text);

        driver.findElement(SEARCH_BOX).sendKeys(Keys.ENTER);

        return wait.isVisible(NO_DATA);
    }

    // The number in the heading, for example 29 in "Partners (29)" (-1 when not shown)
    public int getTotalCount() {

        String heading = wait.waitForVisible(By.xpath(HEADING)).getText();

        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\((\\d+)\\)").matcher(heading);

        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    // Number of names in the list right now (0 when nothing is found)
    public int getVisibleCount() {

        return (int) driver.findElements(EXHIBITOR_NAMES)
                .stream()
                .filter(el -> el.isDisplayed())
                .count();
    }
}
