package com.Test.crossmodule;

import org.openqa.selenium.JavascriptExecutor;
import org.testng.Assert;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.App_Page;
import com.Page.Login_Page;
import com.Page.Module_Page;
import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

/*
 * Pages of the app that are not in the side menu, opened by their address:
 * Gallery, Certificate, AI Profile Preview, AI Matches > Speakers, Picbot,
 * deep links (/dl?page=...), and addresses with an id that does not exist.
 *
 * Read only: nothing is saved or sent.
 */
public class Test_055_DirectPages extends Base {

    private App_Page app;

    // Runs after Base.setUp(), which opened the browser
    @BeforeMethod
    public void logIn() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        app = new App_Page(driver);
    }

    // Gallery: Images and Videos tabs switch; an empty tab says so
    @Test
    public void verifyGalleryTabs() {

        Module_Page page = new Module_Page(driver);
        SoftAssert softAssert = new SoftAssert();

        app.open("gallery/images");

        for (String tab : new String[] {"Videos", "Images"}) {

            page.clickTab(tab);

            softAssert.assertTrue(page.isUrlContaining("/gallery/" + tab.toLowerCase()), tab + " tab did not open.");
            app.waitForContent(20);

            boolean hasMedia = Boolean.TRUE.equals(((JavascriptExecutor) driver).executeScript(
                    "return !!document.querySelector('section.wrapper img, section.wrapper video, section.wrapper iframe');"));

            softAssert.assertTrue(hasMedia || page.isNoDataShown(), tab + " is blank: no media and no message.");
        }

        softAssert.assertAll();
    }

    // Each page opens with its title and content, or says there is nothing yet
    @Test
    public void verifyPagesOutsideTheMenuOpen() {

        String[][] pages = {
                {"certificate", "Certificate"},
                {"profile/ai-profile", "AI Profile Preview"},
                {"recommendations/speakers", "AI Matches"},
                {"pages/picbot-whatsapp", "Picbot"}
        };

        SoftAssert softAssert = new SoftAssert();

        for (String[] page : pages) {

            app.open(page[0]);

            String text = app.pageText();
            System.out.println(page[0] + ": " + text.substring(0, Math.min(120, text.length())));

            softAssert.assertTrue(new Module_Page(driver).isTitleShown(page[1]), page[0] + " has no title " + page[1]);
            softAssert.assertTrue(text.length() > page[1].length(), page[0] + " shows only its title.");
        }

        softAssert.assertAll();
    }

    // Positive: a deep link opens the page it names
    // Negative: a deep link to an unknown page does not break the app
    @Test
    public void verifyDeepLinks() {

        String[][] links = {
                {"dl", "/home"},
                {"dl?page=leaderboard", "/leaderboard"},
                {"dl?page=event_feedback", "/feedback/event"}
        };

        SoftAssert softAssert = new SoftAssert();

        for (String[] link : links) {

            driver.get(ConfigReader.getPageUrl("/" + link[0]));

            softAssert.assertTrue(new Module_Page(driver).isUrlContaining(link[1]),
                    link[0] + " opened " + driver.getCurrentUrl());
        }

        driver.get(ConfigReader.getPageUrl("/dl?page=no_such_page"));
        App_Page.sleep(5000);

        app.open("leaderboard");
        softAssert.assertTrue(new Module_Page(driver).isTitleShown("Leaderboard"),
                "The app did not work after an unknown deep link.");

        softAssert.assertAll();
    }

    // Negative: an unknown meeting goes back to My Meetings; no page shows "undefined"
    @Test
    public void verifyUnknownIdsDoNotBreakThePage() {

        SoftAssert softAssert = new SoftAssert();

        driver.get(ConfigReader.getPageUrl("/meeting/99999999"));
        softAssert.assertTrue(new Module_Page(driver).isUrlContaining("/my-meetings/"),
                "An unknown meeting opened " + WaitUtils.currentUrl(driver));

        for (String path : new String[] {"directory/speakers/detail/99999999", "sponsor/detail/99999999"}) {

            driver.get(ConfigReader.getPageUrl("/" + path));
            app.waitForContent(20);

            String text = app.pageText();
            System.out.println(path + ": " + text);

            softAssert.assertFalse(text.isEmpty(), path + " is blank.");
            softAssert.assertFalse(text.contains("undefined") || text.contains("NaN"), path + " shows: " + text);
        }

        softAssert.assertAll();
    }

    // Negative: a session that does not exist must not be shown as a session with a date and time
    @Test
    public void verifyUnknownSessionIsNotShownAsReal() {

        driver.get(ConfigReader.getPageUrl("/session/99999999"));

        Assert.assertTrue(new Module_Page(driver).isTitleShown("Session Details"), "Session Details did not open.");
        App_Page.sleep(3000); // time for the session to load, if there were one

        String text = app.pageText();
        System.out.println("Unknown session: " + text);

        Assert.assertFalse(text.matches(".*\\d{1,2}:\\d{2} [AP]M.*"),
                "A session that does not exist is shown with a made-up time: " + text);
    }
}
