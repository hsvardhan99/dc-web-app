package com.Test.crossmodule;

import java.util.ArrayList;
import java.util.List;

import org.openqa.selenium.JavascriptExecutor;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.App_Page;
import com.Page.Login_Page;
import com.Page.Module_Page;
import com.Page.Networking_Page;
import com.Utils.ConfigReader;

/*
 * Negative scenarios for access and long lists:
 *   - a guest cannot open any personal sub-page by its address
 *     (Test_004 covers the main module pages; this covers the pages below them)
 *   - a guest's Home is not personalised
 *   - the endless attendee list stops at the total and never starts over
 *
 * Read only.
 */
public class Test_048_AccessAndListNegatives extends Base {

    // Personal sub-pages not in Test_004_LoginRequired
    private static final String[] PERSONAL_SUB_PAGES = {
            "my-calendar",
            "sessions/my-bookings",
            "sessions/mine",
            "profile/privactyPreferences",
            "profile/timezone",
            "badge/scan",
            "badge/contacts",
            "my-meetings/invites",
            "notifications/personal",
            "favourite/agenda",
            "favourite/exhibitors",
            "favourite/speakers",
            "travel/cab-informations",
            "travel/hotels-informations",
            "travel/visa-informations",
            "travel/passport-informations",
            "recommendations/exhibitors",
            "recommendations/sessions",
            "profile/edit-profile",
            "profile/ai-profile",
            "certificate",
            "gallery/images",
            "gallery/videos",
            "support",
            "meeting/99999999",
            "dl?page=leaderboard"
    };

    /*
     * Negative: a guest who types the address of a personal sub-page is
     * asked to log in and sees none of the user's data.
     */
    @Test
    public void verifyGuestCannotOpenPersonalSubPages() {

        Module_Page page = new Module_Page(driver);

        SoftAssert softAssert = new SoftAssert();

        for (String path : PERSONAL_SUB_PAGES) {

            page.openModule(path);

            boolean asked = page.isLoginRequiredShown();

            System.out.println("Guest > " + path + ": " + (asked ? "Login Required" : "OPEN"));

            softAssert.assertTrue(asked, "A guest opened " + path + " without being asked to log in.");
        }

        softAssert.assertAll();
    }

    /*
     * Negative: Home for a guest is not personalised: no "Hi, <user name>"
     * with the test user's name, and no user data left from a login.
     */
    @Test
    public void verifyGuestHomeIsNotPersonalised() {

        App_Page app = new App_Page(driver);

        app.open("home");

        String text = app.pageText();
        String email = ConfigReader.getProperty("username");

        System.out.println("Guest Home: " + text.substring(0, Math.min(200, text.length())));

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertFalse(text.contains(email), "A guest's Home shows the test user's email.");

        // The greeting, if any, does not carry the test user's name
        new Login_Page(driver).login(email, ConfigReader.getProperty("otp"));
        app.open("profile/mine");
        String ownName = String.valueOf(((JavascriptExecutor) driver).executeScript(
                "const h=document.querySelector('section.wrapper h3.ellipsis-1'); return h ? h.textContent.trim() : '';"));

        softAssert.assertFalse(ownName.isEmpty() || text.contains("Hi, " + ownName),
                "A guest's Home greets the test user by name (" + ownName + ").");

        softAssert.assertAll();
    }

    /*
     * Negative: scrolling the attendee list loads more people but never more
     * than the total in "Attendees (N)", and the start of the list stays put.
     */
    @Test
    public void verifyEndlessAttendeeListStopsAtTheTotal() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        Networking_Page networking = new Networking_Page(driver);

        networking.open();

        int total = networking.getResultCount();
        List<String> first = new ArrayList<>(networking.getVisibleNames());

        Assert.assertTrue(total > 0 && !first.isEmpty(), "The attendee list is empty.");

        // Scroll until nothing more loads (or plenty of rounds)
        int size = first.size();

        for (int round = 0; round < 40; round++) {

            networking.scrollList(10);
            App_Page.sleep(800);

            int now = networking.getVisibleNames().size();

            if (now == size && round > 2) {
                break;
            }

            size = now;
        }

        List<String> loaded = networking.getVisibleNames();

        System.out.println("Attendees: total " + total + ", first " + first.size() + ", after scrolling " + loaded.size());

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(loaded.size() > first.size() || first.size() == total, "Scrolling loaded nobody new.");
        softAssert.assertTrue(loaded.size() <= total, "More attendees listed (" + loaded.size() + ") than the total " + total + ".");
        softAssert.assertEquals(loaded.subList(0, Math.min(first.size(), loaded.size())), first,
                "After scrolling, the start of the list changed (it started over or repeated).");

        softAssert.assertAll();
    }
}
