package com.Page;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import com.Utils.WaitUtils;

public class Speakers_Page {

    private WebDriver driver;
    private WaitUtils wait;

    // ============================================================
    // LOCATORS
    // ============================================================

    private final @NonNull By SPEAKERS_MENU =
            By.xpath("//a[@href='/eapp/directory/speakers']");

    private final @NonNull By SEARCH_BOX =
            By.xpath("//main//input[@name='text']");

    // Names in the main list (Featured Speakers are not included)
    private final @NonNull By SPEAKER_NAMES =
            By.xpath("//main//h4[contains(@class,'text-capitalize')]");

    private final @NonNull By NO_DATA =
            By.xpath("//section[contains(@class,'wrapper')]//h3[normalize-space()='No Data Found!']");

    // ============================================================
    // CONSTRUCTOR
    // ============================================================

    public Speakers_Page(WebDriver driver) {

        this.driver = driver;
        this.wait = new WaitUtils(driver);
    }

    // ============================================================
    // ACTIONS
    // ============================================================

    public void openSpeakers() {

        wait.waitForPageLoad();
        wait.safeClick(SPEAKERS_MENU);
        wait.waitForAllVisible(SPEAKER_NAMES);
    }

    public List<String> getSpeakerNames() {

        List<String> names = new ArrayList<>();

        for (WebElement name : wait.waitForAllVisible(SPEAKER_NAMES)) {
            names.add(name.getText().trim());
        }

        return names;
    }

    public void searchSpeaker(String name) {

        wait.clearAndType(SEARCH_BOX, name);

        // The app searches only after Enter is pressed
        driver.findElement(SEARCH_BOX).sendKeys(Keys.ENTER);

        // Wait until the searched speaker is first in the list
        wait.waitForText(SPEAKER_NAMES, name);
    }

    // Searches for text that should match nothing,
    // then waits for the "No Data Found!" message.
    public boolean searchShowsNoData(String text) {

        wait.clearAndType(SEARCH_BOX, text);

        driver.findElement(SEARCH_BOX).sendKeys(Keys.ENTER);

        return wait.isVisible(NO_DATA);
    }

    // Number of names in the list right now (0 when nothing is found)
    public int getVisibleCount() {

        return (int) driver.findElements(SPEAKER_NAMES)
                .stream()
                .filter(el -> el.isDisplayed())
                .count();
    }
}
