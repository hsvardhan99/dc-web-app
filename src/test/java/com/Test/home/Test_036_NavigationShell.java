package com.Test.home;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebElement;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.App_Page;
import com.Page.Login_Page;
import com.Utils.AppNames;
import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

/*
 * The frame around every page: the side menu, the header icons (chats,
 * notifications, search), and the parts of Home that lead elsewhere
 * (banner slides, quick shortcuts, feature tiles).
 *
 * Every item is opened by clicking it, the way a user does, not by typing
 * its address. Nothing is changed.
 */
public class Test_036_NavigationShell extends Base {

    // The side menu: each link of the left-hand navigation
    private static final String SIDE_MENU =
            "//a[starts-with(@href,'/eapp/') and contains(@class,'d-flex') and contains(@class,'align-items-center')]"
            + "[not(ancestor::section[contains(@class,'wrapper')])]";

    private App_Page app;
    private WaitUtils wait;

    private void login() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        app = new App_Page(driver);
        wait = new WaitUtils(driver);
    }

    private Object js(@NonNull String script, @Nullable Object @NonNull ... args) {

        return ((JavascriptExecutor) driver).executeScript(script, args);
    }

    // [text, path] of every side menu item, in menu order
    private List<String[]> sideMenu() {

        List<String[]> items = new ArrayList<>();

        for (WebElement link : driver.findElements(By.xpath(SIDE_MENU))) {

            String text = WaitUtils.attribute(link, "textContent").replaceAll("\\s+", " ").trim();
            String href = link.getAttribute("href");

            if (!text.isEmpty() && items.stream().noneMatch(i -> i[1].equals(href))) {
                items.add(new String[]{text, href});
            }
        }

        return items;
    }

    private void clickSideMenu(String text, String path) {

        wait.jsClick(By.xpath("(" + SIDE_MENU + "[normalize-space()='" + text + "'])[1]"));

        waitForUrl(path.replaceAll("/[^/]*$", ""));
        app.waitForContent(30);
    }

    // Waits up to 20 seconds for the address to contain this part
    private boolean waitForUrl(String part) {

        try {
            wait.until(d -> WaitUtils.currentUrl(d).contains(part));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /*
     * Every item of the side menu opens its own page, and that item is then
     * shown as the active one. The menu must list every module of the event.
     */
    @Test
    public void verifyEverySideMenuItemOpensItsPage() {

        login();

        app.open("home");

        List<String[]> menu = sideMenu();

        System.out.println("Side menu (" + menu.size() + "): " + menu.stream().map(i -> i[0]).toList());

        Assert.assertTrue(menu.size() >= 20, "The side menu has too few items: " + menu.size());

        SoftAssert softAssert = new SoftAssert();

        String[] expected = {"Home", "Leaderboard", "Travel Desk", "Quiz", "My Badge", "Networking", AppNames.EXHIBITORS,
                "Speakers", "Agenda", "Helpdesk", AppNames.PARTNERS, "Sessions", "Event Feed", "Briefcase", "Social Wall",
                "My Meetings", "AI Gallery", "AI Matches", "Floor Plan", "PhotoBooth", "Nearby Attractions", "Poll",
                "Resource Center", "Infodesk", "My Profile", "Feedback"};

        for (String name : expected) {
            softAssert.assertTrue(menu.stream().anyMatch(i -> i[0].equals(name)), "The side menu has no '" + name + "'.");
        }

        for (String[] item : menu) {

            String path = item[1].replaceAll("^https?://[^/]+", "");

            // Agenda opens the agenda PDF outside the page, so the address does
            // not change: it is checked in "04 Agenda and Sessions" (Test_015, Test_029)
            if (path.contains("/navigation/pdf")) {
                continue;
            }

            app.open("home");

            clickSideMenu(item[0], path);
            String url = WaitUtils.currentUrl(driver);

            softAssert.assertTrue(url.contains(path.replaceAll("/[^/]*$", "")),
                    "'" + item[0] + "' opened " + url + " instead of " + path);

            softAssert.assertFalse(app.pageText().isBlank(),
                    "'" + item[0] + "' opened an empty page.");

            softAssert.assertFalse(app.pageText().contains("Page Not Found"), "'" + item[0] + "' opened a missing page.");

            boolean active = !driver.findElements(By.xpath(SIDE_MENU + "[normalize-space()='" + item[0]
                    + "'][contains(concat(' ', normalize-space(@class), ' '), ' active ')]")).isEmpty();

            softAssert.assertTrue(active, "'" + item[0] + "' is not marked active in the menu after opening it.");

            System.out.println("Menu > " + item[0] + " -> " + url);
        }

        softAssert.assertAll();
    }

    /*
     * The header icons: chat bubble opens Chats, bell opens Notifications,
     * magnifier opens Search. Each is reachable from any page.
     */
    @Test
    public void verifyHeaderIconsOpenTheirPages() {

        login();

        SoftAssert softAssert = new SoftAssert();

        String[][] icons = {
                {"chat/users", "Chats"},
                {"notifications/broadcast", "Notifications"},
                {"search/exhibitors", "Search"}
        };

        // Start from a page that is not Home, to show the header is on every page
        app.open("leaderboard");

        for (String[] icon : icons) {

            app.open("leaderboard");

            Assert.assertNotNull(app.getHeaderLink(icon[0]), "The header has no " + icon[1] + " icon.");

            app.clickHeaderIcon(icon[0]);
            app.waitForContent(20);

            softAssert.assertTrue(WaitUtils.currentUrl(driver).contains("/" + icon[0]),
                    "The " + icon[1] + " icon opened " + driver.getCurrentUrl());

            softAssert.assertFalse(app.pageText().isBlank(), "The " + icon[1] + " page is empty.");

            System.out.println("Header > " + icon[1] + " -> " + driver.getCurrentUrl());
        }

        softAssert.assertAll();
    }

    /*
     * The banner at the top of Home has one dot per slide. Clicking a dot
     * shows that slide.
     */
    @Test
    public void verifyHomeBannerSlides() {

        login();

        app.open("home");

        By dots = By.xpath(App_Page.PAGE + "//button[contains(@class,'carousel__pagination-button')]");

        List<WebElement> buttons = driver.findElements(dots);

        System.out.println("Banner slides: " + buttons.size());

        Assert.assertTrue(buttons.size() >= 2, "The Home banner has fewer than two slides.");

        SoftAssert softAssert = new SoftAssert();

        for (int i = 0; i < buttons.size(); i++) {

            // Click the dot, then read the active one at once (the banner also turns by itself)
            Object active = js("const d=[...document.querySelectorAll('section.wrapper button.carousel__pagination-button')];"
                    + " d[arguments[0]].click();"
                    + " return new Promise(r => setTimeout(() => r(d.findIndex(b => b.className.includes('--active'))), 400));", i);

            softAssert.assertEquals(((Number) active).intValue(), i, "Clicking slide " + (i + 1) + " did not show it.");
        }

        softAssert.assertAll();
    }

    /*
     * The shortcut buttons under the greeting and the feature tiles on Home
     * each open their module.
     */
    @Test
    public void verifyHomeShortcutsAndFeatureTiles() {

        login();

        String[][] targets = {
                // shortcut buttons under "Hi, <name>"
                {"My Meetings", "/my-meetings"},
                {"My Badge", "/badge"},
                {"My Profile", "/profile/mine"},
                {"Favourites", "/favourite"},
                // feature tiles
                {AppNames.EXHIBITORS, "/directory/exhibitors"},
                {"AI Gallery", "/pages/picbot-ai"},
                {"Speakers", "/directory/speakers"},
                {"Floor Plan", "/pages/floor-plan"}
        };

        SoftAssert softAssert = new SoftAssert();

        for (String[] target : targets) {

            app.open("home");

            By link = By.xpath("(" + App_Page.PAGE + "//a[starts-with(@href,'/eapp/')][normalize-space()='" + target[0] + "'])[1]");

            if (!wait.isVisible(link, 10)) {
                softAssert.fail("Home has no '" + target[0] + "' link.");
                continue;
            }

            wait.jsClick(link);
            waitForUrl(target[1]);
            app.waitForContent(20);

            softAssert.assertTrue(WaitUtils.currentUrl(driver).contains(target[1]),
                    "Home > '" + target[0] + "' opened " + driver.getCurrentUrl());

            System.out.println("Home > " + target[0] + " -> " + driver.getCurrentUrl());
        }

        softAssert.assertAll();
    }

    // ============================================================
    // NEGATIVE
    // ============================================================

    private boolean isLoginRequiredShown() {

        return app.waitForPanelText("Login Required", 8);
    }

    /*
     * Negative: a guest who clicks the chat or bell icon is asked to log in
     * and stays where they were. Search is open to guests.
     */
    @Test
    public void verifyGuestHeaderIconsAskToLogin() {

        app = new App_Page(driver);
        wait = new WaitUtils(driver);

        SoftAssert softAssert = new SoftAssert();

        for (String icon : new String[]{"chat/users", "notifications/broadcast"}) {

            app.open("home");

            softAssert.assertNotNull(app.getHeaderLink(icon), "A guest sees no " + icon + " icon.");

            app.clickHeaderIcon(icon);

            softAssert.assertTrue(isLoginRequiredShown(), "A guest opened " + icon + " without being asked to log in.");
            softAssert.assertFalse(WaitUtils.currentUrl(driver).contains("/" + icon), "A guest reached " + WaitUtils.currentUrl(driver));
        }

        app.open("home");
        app.clickHeaderIcon("search/exhibitors");

        softAssert.assertTrue(WaitUtils.currentUrl(driver).contains("/search/"), "A guest cannot open Search.");
        softAssert.assertFalse(app.openPanelText().contains("Login Required"), "Search asks a guest to log in.");

        softAssert.assertAll();
    }

    /*
     * Negative: the personal shortcuts on Home (My Meetings, My Badge,
     * My Profile, Favourites) ask a guest to log in.
     */
    @Test
    public void verifyGuestHomeShortcutsAskToLogin() {

        app = new App_Page(driver);
        wait = new WaitUtils(driver);

        SoftAssert softAssert = new SoftAssert();

        for (String shortcut : new String[]{"My Meetings", "My Badge", "My Profile", "Favourites"}) {

            app.open("home");

            wait.jsClick(By.xpath("(" + App_Page.PAGE + "//a[starts-with(@href,'/eapp/')][normalize-space()='" + shortcut + "'])[1]"));

            softAssert.assertTrue(isLoginRequiredShown(), "A guest opened '" + shortcut + "' without being asked to log in.");
            softAssert.assertTrue(WaitUtils.currentUrl(driver).contains("/home"), "A guest left Home through '" + shortcut + "': " + WaitUtils.currentUrl(driver));
        }

        softAssert.assertAll();
    }

    /*
     * Negative: an address that does not exist shows "Page not found",
     * for a guest and for a logged-in user, and the menu still works.
     */
    @Test
    public void verifyUnknownAddressShowsPageNotFound() {

        app = new App_Page(driver);
        wait = new WaitUtils(driver);

        String bad = ConfigReader.getPageUrl("/no-such-page-automation");

        SoftAssert softAssert = new SoftAssert();

        driver.get(bad);
        App_Page.sleep(4000);

        softAssert.assertTrue(pageNotFound(), "A guest at an unknown address sees no 'Page not found'.");

        // Log in from Home (the "Page not found" page has no login button)
        app.open("home");
        login();

        driver.get(bad);
        App_Page.sleep(4000);

        softAssert.assertTrue(pageNotFound(), "A logged-in user at an unknown address sees no 'Page not found'.");

        app.open("home");

        softAssert.assertTrue(app.pageText().contains("Hi, "), "Home does not open again after the unknown address.");

        softAssert.assertAll();
    }

    private boolean pageNotFound() {

        return String.valueOf(js("return document.body.innerText;")).toLowerCase().contains("page not found");
    }

    /*
     * Negative: clicking the dot of the slide already shown keeps that slide
     * (it does not jump to another one).
     */
    @Test
    public void verifyBannerActiveDotKeepsItsSlide() {

        login();

        app.open("home");

        Object result = js("const d=[...document.querySelectorAll('section.wrapper button.carousel__pagination-button')];"
                + " if (d.length < 2) return -2; d[1].click();"
                + " return new Promise(r => setTimeout(() => { d[1].click();"
                + "   setTimeout(() => r(d.findIndex(b => b.className.includes('--active'))), 300); }, 400));");

        int active = ((Number) result).intValue();

        Assert.assertNotEquals(active, -2, "The Home banner has fewer than two slides.");
        Assert.assertEquals(active, 1, "Clicking the dot of the shown slide moved the banner to slide " + (active + 1) + ".");
    }
}
