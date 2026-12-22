package com.Test.networking;

import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.TwoUserBase;
import com.Page.App_Page;
import com.Page.Networking_Page;
import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

/*
 * Negative scenarios for Privacy Preferences, seen by the other user:
 * when user 1 turns off 1-on-1 Chat (or 1-2-1 Meeting), user 2 can no
 * longer chat with (or ask for a meeting with) user 1.
 *
 * The positive side is checked first (the button is there while the
 * setting is on). The setting is always put back at the end.
 */
public class Test_044_PrivacyBlocksOthers extends TwoUserBase {

    private void openPrivacy(WebDriver browser) {

        browser.get(ConfigReader.getPageUrl("/profile/privactyPreferences"));

        new WaitUtils(browser).waitForPresence(By.id("is_chat"));

        App_Page.sleep(2000); // the saved values fill in after the page opens
    }

    private boolean isOn(@NonNull String id) {

        return driver.findElement(By.id(id)).isSelected();
    }

    private void setSwitch(@NonNull String id, boolean on) {

        openPrivacy(driver);

        WebElement box = driver.findElement(By.id(id));

        if (box.isSelected() != on) {
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", box);
        }

        new WaitUtils(driver).safeClick(By.xpath(App_Page.PAGE + "//button[normalize-space()='Save Changes']"));

        App_Page.sleep(2500);
    }

    // What user 2 sees on user 1's profile panel
    private boolean user2SeesButton(String label) {

        Networking_Page net2 = new Networking_Page(driver2);

        App_Page app2 = new App_Page(driver2);

        // Opened by hand: Networking_Page.openProfile waits for a Chat button,
        // which is exactly what this test expects to be missing
        net2.open();
        net2.search(user1Name);

        new WaitUtils(driver2).jsClick(By.xpath(App_Page.PAGE + "//h4[normalize-space()='" + user1Name + "']"));

        Assert.assertTrue(app2.waitForPanelText(" Profile", 15), "User 2 could not open user 1's profile.");
        App_Page.sleep(1500);

        boolean shown = net2.isProfileButtonShown(label);

        System.out.println("User 2 sees '" + label + "' on user 1: " + shown + " | " + app2.openPanelText());

        app2.closePanel();

        return shown;
    }

    private void check(@NonNull String switchId, String button) {

        openPrivacy(driver);

        boolean original = isOn(switchId);

        SoftAssert softAssert = new SoftAssert();

        try {
            // Positive: with the setting on, user 2 has the button
            setSwitch(switchId, true);

            softAssert.assertTrue(user2SeesButton(button),
                    "With " + switchId + " on, user 2 has no '" + button + "' for user 1.");

            // Negative: with the setting off, the button is gone
            setSwitch(switchId, false);

            openPrivacy(driver);
            Assert.assertFalse(isOn(switchId), switchId + " could not be turned off.");

            softAssert.assertFalse(user2SeesButton(button),
                    "With " + switchId + " off, user 2 can still use '" + button + "' on user 1.");

        } finally {
            setSwitch(switchId, original);
        }

        openPrivacy(driver);

        softAssert.assertEquals(isOn(switchId), original, switchId + " was not put back.");

        softAssert.assertAll();
    }

    // Negative: 1-on-1 Chat off means nobody can start a chat with the user
    @Test
    public void verifyChatOffRemovesChatForOthers() {

        check("is_chat", "Chat");
    }

    // Negative: 1-2-1 Meeting off means nobody can ask the user for a meeting
    @Test
    public void verifyMeetingOffRemovesScheduleForOthers() {

        check("is_meeting", "Schedule 1-2-1");
    }
}
