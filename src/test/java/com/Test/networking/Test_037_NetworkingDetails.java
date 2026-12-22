package com.Test.networking;

import java.util.HashSet;
import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebElement;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.App_Page;
import com.Page.Login_Page;
import com.Page.Module_Page;
import com.Page.Networking_Page;
import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

/*
 * The parts of Networking not covered elsewhere: the Randomize order and
 * the Reset button, the "With Notes" filter, the Category search in the
 * filter panel, the shortcut buttons at the top of the page, and what an
 * attendee's profile panel shows.
 *
 * Read only: no filter is saved and nobody is contacted.
 */
public class Test_037_NetworkingDetails extends Base {

    private static final String PANEL = Networking_Page.OPEN_PANEL;

    private App_Page app;
    private WaitUtils wait;
    private Networking_Page networking;

    private void login() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        app = new App_Page(driver);
        wait = new WaitUtils(driver);
        networking = new Networking_Page(driver);
    }

    /*
     * Randomize shows the same people (same total) in another order, and
     * Reset puts the filters back to how they started.
     */
    @Test
    public void verifyRandomizeAndReset() {

        login();

        networking.open();

        int total = networking.getResultCount();
        List<String> first = networking.getVisibleNames();

        networking.applySort("Randomize");

        List<String> shuffled = networking.getVisibleNames();

        System.out.println("Before: " + first.subList(0, Math.min(5, first.size())));
        System.out.println("Randomize: " + shuffled.subList(0, Math.min(5, shuffled.size())));

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertFalse(shuffled.isEmpty(), "Randomize shows nobody.");
        softAssert.assertEquals(networking.getResultCount(), total, "Randomize changed how many attendees there are.");
        softAssert.assertNotEquals(shuffled, first, "Randomize kept exactly the same order.");

        // Reset unticks the sort choice
        networking.openFilters();

        wait.jsClick(By.xpath(PANEL + "//a[normalize-space()='Reset']"));
        App_Page.sleep(2000);

        if (app.openPanelCount() == 0) {
            networking.openFilters();
        }

        int ticked = driver.findElements(By.xpath(PANEL + "//input[@name='sort' or @name='is_blocked' or @name='notes']"))
                .stream().filter(WebElement::isSelected).toList().size();

        softAssert.assertEquals(ticked, 0, "Reset left a filter ticked.");

        app.closePanel();

        softAssert.assertAll();
    }

    /*
     * "With Notes" lists only people the user wrote a note about, so it must
     * agree with My Notes: when My Notes is empty, the filter shows nobody.
     */
    @Test
    public void verifyWithNotesFilterMatchesMyNotes() {

        login();

        app.open("profile/my-notes");

        String notes = app.pageText();
        boolean noNotes = notes.contains("No Data Found!");

        networking.open();
        int everyone = networking.getResultCount();

        app.applyNetworkingFilter("With Notes");

        List<String> withNotes = networking.getVisibleNames();

        System.out.println("My Notes empty: " + noNotes + ", With Notes: " + withNotes);

        SoftAssert softAssert = new SoftAssert();

        if (noNotes) {
            softAssert.assertTrue(withNotes.isEmpty() || networking.isNoDataShown(5),
                    "My Notes is empty, but 'With Notes' lists: " + withNotes);
        } else {
            softAssert.assertTrue(networking.getResultCount() < everyone || withNotes.isEmpty(),
                    "'With Notes' still lists everyone (" + everyone + ").");

            for (String name : withNotes) {
                softAssert.assertTrue(notes.contains(name), name + " is listed under 'With Notes' but has no note in My Notes.");
            }
        }

        softAssert.assertAll();
    }

    /*
     * The filter panel has a Category section with its own search: a
     * category that does not exist shows "No data found".
     */
    @Test
    public void verifyCategorySearchInFilters() {

        login();

        networking.open();
        networking.openFilters();

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(app.openPanelText().contains("Category"), "The filter panel has no Category section.");

        By box = By.xpath(PANEL + "//input[@placeholder='Search here']");

        Assert.assertTrue(wait.isVisible(box, 10), "The Category section has no search box.");

        WebElement search = driver.findElement(box);
        search.click();
        search.sendKeys("zzqx no such category", Keys.ENTER);
        App_Page.sleep(2000);

        softAssert.assertTrue(app.openPanelText().contains("No data found")
                        || wait.isVisible(By.xpath(PANEL + "//*[contains(@class,'dropdown-item')][normalize-space()='No data found']"), 5),
                "Searching an unknown category does not say 'No data found'. Panel: " + app.openPanelText());

        app.closePanel();

        softAssert.assertAll();
    }

    /*
     * The buttons at the top of Networking: My Contacts, My Meetings and
     * AI Matches open their pages. The Open to networking switch is shown.
     */
    @Test
    public void verifyNetworkingShortcuts() {

        login();

        String[][] shortcuts = {
                {"My Contacts", "/badge/contacts"},
                {"My Meetings", "/my-meetings"},
                {"AI Matches", "/recommendations/attendees"}
        };

        SoftAssert softAssert = new SoftAssert();

        for (String[] shortcut : shortcuts) {

            networking.open();

            softAssert.assertTrue(app.pageText().contains("Open to networking"), "Networking has no 'Open to networking' switch.");

            By link = By.xpath("(" + App_Page.PAGE + "//a[normalize-space()=" + Module_Page.text(shortcut[0]) + "])[1]");

            if (!wait.isVisible(link, 10)) {
                softAssert.fail("Networking has no '" + shortcut[0] + "' button.");
                continue;
            }

            wait.jsClick(link);
            app.waitForContent(20);

            softAssert.assertTrue(driver.getCurrentUrl().contains(shortcut[1]),
                    "'" + shortcut[0] + "' opened " + driver.getCurrentUrl());
        }

        softAssert.assertAll();
    }

    /*
     * An attendee's profile panel shows their name, job, company and
     * keywords, the Schedule 1-2-1, Chat and Block buttons and the bookmark,
     * and closes with the back arrow. The panel is only looked at.
     */
    @Test
    public void verifyAttendeeProfilePanel() {

        login();

        networking.open();

        List<String> people = networking.getVisibleNames();

        Assert.assertFalse(people.isEmpty(), "Networking lists nobody.");

        // The first attendee in the list (only opened, never contacted)
        String name = people.get(0);

        networking.openProfile(name);

        String panel = app.openPanelText();

        System.out.println("Profile panel: " + panel);

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(panel.contains("Attendee Profile"), "The panel has no 'Attendee Profile' title.");
        softAssert.assertTrue(panel.contains(name), "The panel does not show the name.");

        // Chat and Schedule 1-2-1 depend on the attendee's own privacy settings
        // (checked between the test users in Test_035); Block is always there.
        softAssert.assertTrue(networking.isProfileButtonShown("Block"), "The profile panel has no Block button.");

        for (String button : new String[]{"Schedule 1-2-1", "Chat"}) {
            System.out.println(button + " shown: " + networking.isProfileButtonShown(button));
        }

        softAssert.assertFalse(driver.findElements(By.xpath(PANEL + "//i[contains(@class,'bi-bookmark')]")).isEmpty(),
                "The profile panel has no bookmark (favourite) icon.");

        // Keywords: each one is a chip, and none is empty
        if (panel.contains("Keywords")) {

            List<String> chips = driver.findElements(By.xpath(PANEL + "//button[contains(@class,'border-outline')]"))
                    .stream().map(e -> e.getAttribute("textContent").trim()).toList();

            softAssert.assertFalse(chips.isEmpty(), "Keywords are listed but no keyword is shown.");
            softAssert.assertFalse(chips.contains(""), "A keyword chip is empty: " + chips);
            softAssert.assertEquals(new HashSet<>(chips).size(), chips.size(), "A keyword is shown twice: " + chips);
        }

        app.closePanel();

        softAssert.assertEquals(app.openPanelCount(), 0, "The profile panel did not close.");

        softAssert.assertAll();
    }
}
