package com.Page;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import com.Utils.WaitUtils;

public class Favourites_Page {

    private WebDriver driver;
    private WaitUtils wait;

    // ============================================================
    // LOCATORS
    // ============================================================

    private final @NonNull By SPEAKER_NAMES =
            By.xpath("//main//h4[contains(@class,'text-capitalize')]");

    private @NonNull By speakerName(String name) {

        return By.xpath("//main//h4[normalize-space()=\"" + name + "\"]");
    }

    // Empty bookmark = not a favourite
    private @NonNull By emptyBookmark(String name) {

        return By.xpath(speakerCard(name)
                + "//i[contains(@class,'bi-bookmark') and not(contains(@class,'fill'))]");
    }

    // Yellow bookmark = favourite
    private @NonNull By filledBookmark(String name) {

        return By.xpath(speakerCard(name)
                + "//i[contains(@class,'bi-bookmark-fill')]");
    }

    private String speakerCard(String name) {

        return "//main//h4[normalize-space()=\"" + name + "\"]"
                + "/ancestor::div[contains(@class,'position-relative')][1]";
    }

    // ============================================================
    // CONSTRUCTOR
    // ============================================================

    public Favourites_Page(WebDriver driver) {

        this.driver = driver;
        this.wait = new WaitUtils(driver);
    }

    // ============================================================
    // ACTIONS (use these on the Speakers page)
    // ============================================================

    // Finds a speaker who is not a favourite yet
    public String findSpeakerToAdd() {

        List<String> names = new ArrayList<>();

        for (WebElement name : wait.waitForAllVisible(SPEAKER_NAMES)) {
            names.add(name.getText().trim());
        }

        for (String name : names) {

            // Skip repeated names, so we never click the wrong person
            boolean isUnique = Collections.frequency(names, name) == 1;

            if (isUnique && !driver.findElements(emptyBookmark(name)).isEmpty()) {
                return name;
            }
        }

        throw new IllegalStateException(
                "Every speaker on the page is already a favourite."
        );
    }

    public void addFavourite(String name) {

        wait.safeClick(emptyBookmark(name));
        wait.waitForVisible(filledBookmark(name));
    }

    // Does nothing if the speaker is not a favourite
    public void removeFavourite(String name) {

        if (wait.isVisible(filledBookmark(name))) {

            wait.safeClick(filledBookmark(name));
            wait.waitForVisible(emptyBookmark(name));
        }
    }

    // ============================================================
    // CHECK (use this on the Favourites page)
    // ============================================================

    // When the speaker is not there, this waits the full 20 seconds to be sure
    public boolean isInFavourites(String name) {

        return wait.isVisible(speakerName(name));
    }
}
