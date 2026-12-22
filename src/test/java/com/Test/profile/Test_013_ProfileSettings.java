package com.Test.profile;

import org.testng.Assert;
import org.testng.annotations.Test;

import com.Base.Base;
import com.Listeners.RetryAnalizer;
import com.Page.Login_Page;
import com.Page.Module_Page;
import com.Page.ProfileSettings_Page;
import com.Utils.ConfigReader;

public class Test_013_ProfileSettings extends Base {

    private ProfileSettings_Page openSettings() {

        new Login_Page(driver).login(
                ConfigReader.getProperty("username"),
                ConfigReader.getProperty("otp")
        );

        ProfileSettings_Page settingsPage = new ProfileSettings_Page(driver);

        settingsPage.openSettings();

        return settingsPage;
    }

    // Positive: Mute Notification is saved, then put back as it was
    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifyMuteNotificationIsSaved() {

        ProfileSettings_Page settingsPage = openSettings();

        boolean original = settingsPage.isMuted();

        try {

            settingsPage.toggleMute();

            // Reload: the new value must come back from the server
            settingsPage.openSettings();

            Assert.assertEquals(
                    settingsPage.isMuted(),
                    !original,
                    "Mute Notification was not saved."
            );

        } finally {

            settingsPage.openSettings();
            settingsPage.setMuted(original);
        }

        settingsPage.openSettings();

        Assert.assertEquals(settingsPage.isMuted(), original,
                "Mute Notification was not put back.");
    }

    // Positive: the setting pages open
    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifySettingsPagesOpen() {

        ProfileSettings_Page settingsPage = openSettings();

        Module_Page modulePage = new Module_Page(driver);

        Assert.assertTrue(modulePage.isTitleShown("Profile Settings"), "Profile Settings did not open.");

        settingsPage.openPrivacyPreference();

        Assert.assertFalse(modulePage.getPageText().isBlank(), "Privacy Preference page is empty.");

        settingsPage.openSettings();

        settingsPage.openTimeZone();

        Assert.assertFalse(modulePage.getPageText().isBlank(), "Time Zone page is empty.");
    }
}
