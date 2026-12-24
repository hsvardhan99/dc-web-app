package com.Page;

import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

// My Profile -> gear icon -> Profile Settings
public class ProfileSettings_Page {

    private WebDriver driver;
    private WaitUtils wait;

    // ============================================================
    // LOCATORS
    // ============================================================

    private final @NonNull By MUTE_SWITCH =
            By.id("is_notification_mute");

    private final @NonNull By PRIVACY_PREFERENCE =
            By.xpath("//section[contains(@class,'wrapper')]//a[normalize-space()='Privacy Preference']");

    private final @NonNull By TIME_ZONE =
            By.xpath("//section[contains(@class,'wrapper')]//a[normalize-space()='Time Zone']");

    // ============================================================
    // CONSTRUCTOR
    // ============================================================

    public ProfileSettings_Page(WebDriver driver) {

        this.driver = driver;
        this.wait = new WaitUtils(driver);
    }

    // ============================================================
    // ACTIONS
    // ============================================================

    public void openSettings() {

        driver.get(ConfigReader.getPageUrl("/profile/settings"));

        wait.waitForPresence(MUTE_SWITCH);
    }

    public boolean isMuted() {

        return wait.waitForPresence(MUTE_SWITCH).isSelected();
    }

    // Clicks the switch and waits until it shows the new state
    public void toggleMute() {

        boolean before = isMuted();

        wait.safeClick(MUTE_SWITCH);

        wait.until(d -> isMuted() != before);

        // The switch changes at once; give the app time to save it
        App_Page.sleep(3000);
    }

    /*
     * Saves the wanted value. After a reload the switch always shows "off",
     * even when "on" is saved, so it cannot be trusted: when it already shows
     * the wanted value, it is clicked twice, so that the value really is sent.
     */
    public void setMuted(boolean muted) {

        if (isMuted() == muted) {
            toggleMute();
        }

        toggleMute();
    }

    public void openPrivacyPreference() {

        wait.safeClick(PRIVACY_PREFERENCE);

        wait.until(d -> WaitUtils.currentUrl(d).contains("/profile/privactyPreferences"));
    }

    public void openTimeZone() {

        wait.safeClick(TIME_ZONE);

        wait.until(d -> WaitUtils.currentUrl(d).contains("/profile/timezone"));
    }
}
