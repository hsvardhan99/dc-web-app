package com.Test.home;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.App_Page;
import com.Page.Login_Page;
import com.Utils.ConfigReader;

/*
 * How the pages look on a desktop, a tablet and a phone (as a guest, and logged in):
 *   - the page is not wider than the screen, so it cannot slide left and right
 *   - on a desktop and a tablet the page is in the middle
 *   - no broken pictures, and no "undefined" or "NaN" in the text
 */
public class Test_056_PageLayout extends Base {

    private static final String[] PAGES = {"home", "directory/exhibitors", "directory/speakers",
            "sessions", "sponsors", "near-by-attractions", "info/info", "faqs",
            "directory/networking", "resourceCenter", "agenda", "pages/social-wall", "pages/floor-plan",
            "info/guide", "info/dos-and-donts", "sos", "search/exhibitors"};

    // Pages that need a login
    private static final String[] PERSONAL_PAGES = {"profile/mine", "profile/settings", "my-meetings/confirmed",
            "badge/code", "favourite/attendees", "leaderboard", "travel/travel-desk", "event-feeds", "briefcase",
            "recommendations/attendees", "chat/users", "notifications/broadcast", "my-calendar", "quiz",
            "event-poll/event", "feedback/event", "gallery/images", "profile/my-notes"};

    @Test
    public void verifyLayoutOnDesktop() {

        checkPages(driver, "Desktop", PAGES);
    }

    @Test
    public void verifyLayoutOnTablet() {

        checkPages(openBrowser("iPad Mini"), "Tablet", PAGES);
    }

    @Test
    public void verifyLayoutOnPhone() {

        checkPages(openBrowser("iPhone 14 Pro Max"), "Phone", PAGES);
    }

    @Test
    public void verifyPersonalPagesOnDesktop() {

        login(driver);

        checkPages(driver, "Desktop", PERSONAL_PAGES);
    }

    @Test
    public void verifyPersonalPagesOnPhone() {

        WebDriver phone = openBrowser("iPhone 14 Pro Max");

        openApplication(phone);
        login(phone);

        checkPages(phone, "Phone", PERSONAL_PAGES);
    }

    private void login(WebDriver browser) {

        new Login_Page(browser).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));
    }

    private void checkPages(WebDriver browser, String device, String[] pages) {

        App_Page app = new App_Page(browser);
        SoftAssert softAssert = new SoftAssert();

        for (String page : pages) {

            app.open(page);

            String where = device + " > " + page + ": ";

            long screen = number(browser, "return document.documentElement.clientWidth;");
            long width = number(browser, "return document.documentElement.scrollWidth;");
            long left = number(browser, "return document.querySelector('main').getBoundingClientRect().left;");
            long right = number(browser, "return document.documentElement.clientWidth"
                    + " - document.querySelector('main').getBoundingClientRect().right;");
            long broken = number(browser, "return [...document.images]"
                    + ".filter(i => i.offsetParent && i.complete && i.naturalWidth === 0).length;");

            System.out.println(where + "page " + width + " / screen " + screen
                    + ", left " + left + ", right " + right + ", broken pictures " + broken);

            // 2 pixels are allowed for rounding
            softAssert.assertTrue(width <= screen + 2,
                    where + "the page is " + width + " wide on a " + screen + " wide screen, so it slides sideways.");
            softAssert.assertTrue(Math.abs(left - right) <= 2, where + "the page is not in the middle.");
            softAssert.assertEquals(broken, 0L, where + "broken pictures.");

            String text = app.pageText();
            softAssert.assertFalse(text.contains("undefined") || text.contains("NaN"), where + "broken text.");
        }

        softAssert.assertAll();
    }

    private long number(WebDriver browser, String script) {

        return Math.round(((Number) ((JavascriptExecutor) browser).executeScript(script)).doubleValue());
    }
}
