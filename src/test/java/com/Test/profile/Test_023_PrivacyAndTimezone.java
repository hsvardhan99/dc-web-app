package com.Test.profile;

import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebElement;
import org.testng.Assert;
import org.testng.annotations.Test;

import com.Base.Base;
import com.Page.Login_Page;
import com.Page.Module_Page;
import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

/*
 * Profile Settings > Privacy Preferences and Time Zone.
 * Any setting changed here is put back at the end.
 */
public class Test_023_PrivacyAndTimezone extends Base {

    private final @NonNull By SAVE = By.xpath("//section[contains(@class,'wrapper')]//button[normalize-space()='Save Changes']");

    private final @NonNull By TIMEZONE_SEARCH = By.xpath("//input[@placeholder='Search Timezone']");

    private final @NonNull By TIMEZONE_OPTIONS = By.xpath("//section[contains(@class,'wrapper')]//input[@name='formFields.value']/following-sibling::label");

    private Module_Page page;
    private WaitUtils wait;

    private void open(String module) {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        page = new Module_Page(driver);
        wait = new WaitUtils(driver);

        page.openModule(module);
    }

    private boolean isOn(@NonNull String id) {

        return wait.waitForPresence(By.id(id)).isSelected();
    }

    private void setSwitch(@NonNull String id, boolean on) throws InterruptedException {

        WebElement box = wait.waitForPresence(By.id(id));

        if (box.isSelected() != on) {
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", box);
        }

        wait.safeClick(SAVE);
        Thread.sleep(2500);
    }

    private void reopenPrivacy() throws InterruptedException {

        page.openModule("profile/privactyPreferences");
        wait.waitForPresence(By.id("is_chat"));
        Thread.sleep(2000); // the saved values fill in after the page opens
    }

    // All three privacy switches are shown with their descriptions
    @Test
    public void verifyPrivacyOptionsShown() {

        open("profile/privactyPreferences");

        Assert.assertTrue(page.isTitleShown("Privacy Preferences"), "Privacy Preferences did not open.");

        for (@NonNull String id : new @NonNull String[]{"is_chat", "is_meeting", "is_public_profile"}) {
            Assert.assertNotNull(wait.waitForPresence(By.id(id)), "Switch missing: " + id);
        }

        Assert.assertTrue(page.isAnyTextShown(5, "1-on-1 Chat"), "1-on-1 Chat option missing.");
        Assert.assertTrue(page.isAnyTextShown(5, "1-2-1 Meeting"), "1-2-1 Meeting option missing.");
        Assert.assertTrue(page.isAnyTextShown(5, "Make profile public"), "Public profile option missing.");
    }

    // Turning 1-on-1 Chat off is saved, then it is turned back on
    @Test
    public void verifyPrivacyChangeIsSaved() throws InterruptedException {

        open("profile/privactyPreferences");

        reopenPrivacy();

        boolean original = isOn("is_chat");

        try {

            setSwitch("is_chat", !original);

            reopenPrivacy();

            Assert.assertEquals(isOn("is_chat"), !original, "The 1-on-1 Chat change was not saved.");

        } finally {

            reopenPrivacy();
            setSwitch("is_chat", original);
        }

        reopenPrivacy();

        Assert.assertEquals(isOn("is_chat"), original, "1-on-1 Chat was not put back.");
    }

    // Positive: searching a city finds its time zone
    @Test
    public void verifyTimezoneSearchFindsCity() throws InterruptedException {

        open("profile/timezone");

        Assert.assertTrue(page.isAnyTextShown(15, "Selected Timezone"), "The selected time zone is not shown.");

        int all = wait.waitForVisibleCount(TIMEZONE_OPTIONS, 10).size();

        wait.clearAndType(TIMEZONE_SEARCH, "Tokyo");
        Thread.sleep(1500);

        long matches = driver.findElements(TIMEZONE_OPTIONS).stream().filter(el -> el.isDisplayed()).count();

        System.out.println("Time zones: " + all + " in total, " + matches + " for 'Tokyo'");

        Assert.assertTrue(matches >= 1 && matches < all, "Search did not narrow the list.");
        Assert.assertTrue(page.isAnyTextShown(5, "Japan Standard Time"), "Tokyo did not find Japan Standard Time.");
    }

    // Negative: a search with no match shows no time zones
    @Test
    public void verifyTimezoneSearchNoMatch() throws InterruptedException {

        open("profile/timezone");

        wait.waitForVisibleCount(TIMEZONE_OPTIONS, 10);

        wait.clearAndType(TIMEZONE_SEARCH, "zzqqxx");
        Thread.sleep(1500);

        long matches = driver.findElements(TIMEZONE_OPTIONS).stream().filter(el -> el.isDisplayed()).count();

        Assert.assertEquals(matches, 0L, "Time zones are shown for a search with no match.");

        // The chosen time zone must stay as it was
        Assert.assertTrue(page.isAnyTextShown(5, "Selected Timezone"), "The selected time zone disappeared.");
    }
}
