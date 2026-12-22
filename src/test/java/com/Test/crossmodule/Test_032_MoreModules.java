package com.Test.crossmodule;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.Badge_Page;
import com.Page.Login_Page;
import com.Page.Module_Page;
import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

/*
 * The remaining modules and the parts of them no other test touches.
 */
public class Test_032_MoreModules extends Base {

    private static final String PAGE = "//section[contains(@class,'wrapper')]";

    private WaitUtils wait;

    private void login() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        wait = new WaitUtils(driver);
    }

    private void open(String module) {

        new Module_Page(driver).openModule(module);
    }

    // ============================================================
    // MY BADGE
    // ============================================================

    // My Code shows the user's QR code
    @Test
    public void verifyMyBadgeShowsQrCode() {

        login();

        Badge_Page badge = new Badge_Page(driver);

        badge.open("code");

        Assert.assertTrue(badge.isQrCodeShown(), "My Code does not show a QR code.");
    }

    /*
     * Scan > Add Manually: an empty or unknown QR code must be refused
     * with a message. Today pressing Submit does nothing at all (no
     * request, no message), so this test fails.
     */
    @Test
    public void verifyAddManuallyRejectsEmptyAndUnknownCodes() {

        login();

        Badge_Page badge = new Badge_Page(driver);

        badge.open("scan");
        badge.openAddManually();

        SoftAssert softAssert = new SoftAssert();

        String empty = badge.submitQrCode("");

        softAssert.assertFalse(empty.isEmpty(), "No message for an empty QR code.");

        String unknown = badge.submitQrCode("AUTOMATION-TEST-NOT-A-CODE");

        softAssert.assertFalse(unknown.isEmpty(), "No message for an unknown QR code.");

        System.out.println("Empty code: '" + empty + "'   Unknown code: '" + unknown + "'");

        softAssert.assertAll();
    }

    // My Contacts: the filter offers All, Scanned and 1-On-1 contacts, and each works
    @Test
    public void verifyContactFilters() {

        login();

        Badge_Page badge = new Badge_Page(driver);

        badge.open("contacts");

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertEquals(badge.getFilter(), "All Contacts", "First filter.");

        List<String> choices = badge.getFilterChoices();

        softAssert.assertEquals(choices, List.of("All Contacts", "Scanned Contacts", "1-On-1 Contacts"), "Filter choices.");

        Module_Page page = new Module_Page(driver);

        for (String choice : choices) {

            badge.chooseFilter(choice);

            softAssert.assertEquals(badge.getFilter(), choice, choice + ": not selected.");

            softAssert.assertTrue(page.isAnyTextShown(10, "Total Count", "No Data Found!"),
                    choice + ": shows neither contacts nor an empty message.");

            System.out.println(choice + ": " + page.getPageText().replaceAll("\\s+", " "));
        }

        softAssert.assertAll();
    }

    // ============================================================
    // NEARBY ATTRACTIONS, INFODESK, HELPDESK
    // ============================================================

    // Every attraction has a name, a description and a Google Maps link with coordinates
    @Test
    public void verifyNearbyAttractions() {

        login();

        open("near-by-attractions");

        List<WebElement> maps = wait.waitForAllVisible(By.xpath(PAGE + "//a[contains(@href,'google.com/maps')]"));

        Assert.assertFalse(maps.isEmpty(), "No attractions are listed.");

        SoftAssert softAssert = new SoftAssert();

        Pattern coordinates = Pattern.compile("q=(-?\\d+\\.\\d+),(-?\\d+\\.\\d+)");

        for (WebElement link : maps) {

            Matcher m = coordinates.matcher(link.getAttribute("href"));

            softAssert.assertTrue(m.find(), "Map link without coordinates: " + link.getAttribute("href"));

            if (m.find(0)) {
                double lat = Double.parseDouble(m.group(1));
                double lng = Double.parseDouble(m.group(2));
                softAssert.assertTrue(Math.abs(lat) <= 90 && Math.abs(lng) <= 180, "Impossible coordinates: " + lat + "," + lng);
            }
        }

        String text = new Module_Page(driver).getPageText();

        softAssert.assertTrue(text.split("\n").length > maps.size(), "Attractions have no names or descriptions: " + text);

        System.out.println(maps.size() + " attractions");

        softAssert.assertAll();
    }

    // Infodesk: the social media links point to real sites (the tabs are in Test_019)
    @Test
    public void verifyInfodeskSocialLinks() {

        login();

        open("info/info");

        List<String> social = wait.waitForVisibleCount(By.xpath(PAGE + "//a[starts-with(@href,'http')]"), 1).stream()
                .map(a -> a.getAttribute("href")).toList();

        SoftAssert softAssert = new SoftAssert();

        for (String href : social) {
            softAssert.assertTrue(href.matches("https://(www\\.)?(linkedin|instagram|twitter|x|facebook|youtube|godreamcast)\\.com.*"),
                    "Unexpected social link: " + href);
        }

        System.out.println("Social links: " + social);

        softAssert.assertAll();
    }

    // Helpdesk > Contact Us: every person has a working email and phone link
    @Test
    public void verifyHelpdeskContactLinks() {

        login();

        open("sos");

        List<WebElement> mails = wait.waitForAllVisible(By.xpath(PAGE + "//a[starts-with(@href,'mailto:')]"));
        List<WebElement> phones = driver.findElements(By.xpath(PAGE + "//a[starts-with(@href,'tel:')]"));

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertFalse(mails.isEmpty(), "No email links in Contact Us.");
        softAssert.assertEquals(phones.size(), mails.size(), "Each contact should have a phone link.");

        for (WebElement mail : mails) {
            String href = WaitUtils.attribute(mail, "href");
            softAssert.assertTrue(href.length() > 7 && href.substring(7).matches("[^@\\s]+@[^@\\s]+\\.[a-z]+"),
                    "Bad email link: " + href);
        }

        for (WebElement phone : phones) {
            String href = WaitUtils.attribute(phone, "href");
            softAssert.assertTrue(href.length() > 4 && href.substring(4).matches("\\+?[0-9-]{8,}"),
                    "Bad phone link: " + href);
        }

        softAssert.assertAll();
    }

    // ============================================================
    // SESSIONS, CALENDAR, FAVOURITES
    // ============================================================

    /*
     * A session that is over cannot be booked: its Book Now button is
     * disabled. (Only past sessions exist in this event today, so booking
     * itself cannot be run.)
     */
    @Test
    public void verifyPastSessionCannotBeBooked() {

        login();

        open("sessions");

        By dayButtons = By.xpath(PAGE + "//li[contains(@class,'carousel__slide')]//button");

        wait.waitForPresence(dayButtons);

        List<WebElement> days = driver.findElements(dayButtons);

        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("d", Locale.ENGLISH));

        By bookButtons = By.xpath(PAGE + "//button[starts-with(@id,'bookedBtn')]");

        // Look through the days for a session
        for (WebElement day : days) {

            ((org.openqa.selenium.JavascriptExecutor) driver).executeScript("arguments[0].click();", day);

            if (wait.isVisible(bookButtons, 4)) {
                break;
            }
        }

        List<WebElement> buttons = driver.findElements(bookButtons).stream().filter(el -> el.isDisplayed()).toList();

        if (buttons.isEmpty()) {
            throw new SkipException("No session has a Book Now button on any day.");
        }

        String card = driver.findElement(By.xpath("(" + PAGE + "//button[starts-with(@id,'bookedBtn')])[1]/ancestor::div[.//*[contains(text(),' | ')]][1]"))
                .getText().replaceAll("\\s+", " ");

        System.out.println("Session: " + card + " (today is the " + today + ")");

        Matcher date = Pattern.compile("(\\d{1,2})(st|nd|rd|th) (\\w{3}), (\\d{4})").matcher(card);

        Assert.assertTrue(date.find(), "The session card has no date: " + card);

        LocalDate sessionDay = LocalDate.parse(date.group(1) + " " + date.group(3) + " " + date.group(4),
                DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH));

        if (!sessionDay.isBefore(LocalDate.now())) {
            throw new SkipException("The first session is not over yet (" + sessionDay + "); booking is not run automatically.");
        }

        Assert.assertNotNull(buttons.get(0).getAttribute("disabled"), "A session that is over can still be booked: " + card);
    }

    // My Calendar shows one button per event day, with today selected
    @Test
    public void verifyMyCalendarDays() {

        login();

        open("my-calendar");

        List<WebElement> days = wait.waitForAllVisible(By.xpath(PAGE + "//button[contains(@class,'fc-button')]"));

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(days.size() >= 1, "My Calendar shows no days.");

        String todayClass = "fc-" + LocalDate.now() + "-button";

        List<WebElement> today = days.stream().filter(d -> WaitUtils.attribute(d, "class").contains(todayClass)).toList();

        if (!today.isEmpty()) {
            softAssert.assertTrue(WaitUtils.attribute(today.get(0), "class").contains("bg-primary"), "Today is not highlighted.");
        }

        softAssert.assertTrue(new Module_Page(driver).isAnyTextShown(10, "12:00 AM", "AM"), "No hours are shown.");

        softAssert.assertAll();
    }

    /*
     * Favourites > Sessions: a session marked "Upcoming" must not be in
     * the past. Today sessions from August 2026 are still marked
     * "Upcoming", so this test fails.
     */
    @Test
    public void verifyFavouriteSessionsUpcomingLabel() {

        login();

        open("favourite/agenda");

        new Module_Page(driver).isAnyTextShown(15, "Upcoming", "No Data Found!");

        String text = new Module_Page(driver).getPageText();

        Matcher m = Pattern.compile("Upcoming\\s+(\\d{1,2})(st|nd|rd|th) (\\w{3}), (\\d{4})").matcher(text);

        SoftAssert softAssert = new SoftAssert();

        int checked = 0;

        while (m.find()) {

            LocalDate day = LocalDate.parse(m.group(1) + " " + m.group(3) + " " + m.group(4),
                    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH));

            softAssert.assertFalse(day.isBefore(LocalDate.now()), "A session on " + day + " is marked Upcoming.");

            checked++;
        }

        if (checked == 0) {
            throw new SkipException("No favourite session is marked Upcoming.");
        }

        softAssert.assertAll();
    }

    // ============================================================
    // HOME
    // ============================================================

    // The home page greets the user and shows its sections, each with content
    @Test
    public void verifyHomePageSections() {

        login();

        driver.get(ConfigReader.getProperty("url"));

        Module_Page page = new Module_Page(driver);

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(page.isAnyTextShown(20, "Hi, "), "No greeting on the home page.");

        // Sections lower down are drawn as the page scrolls, so read the
        // text of the whole page, not only what is on screen
        new Module_Page(driver).isAnyTextShown(15, "Event Feed");

        wait.scrollToBottom();

        String text = String.valueOf(((org.openqa.selenium.JavascriptExecutor) driver)
                .executeScript("return document.body.textContent.replace(/\\s+/g, ' ');"));

        for (String section : new String[]{"Sessions", "Features", "Recommended For You", "Partners", "Resource Center", "Event Feed", "Venue"}) {
            softAssert.assertTrue(text.contains(section), "Home page has no " + section + " section.");
        }

        // Each "View All" opens its module
        List<String> viewAll = driver.findElements(By.xpath("//a[normalize-space()='View All']")).stream()
                .map(a -> a.getAttribute("href")).distinct().toList();

        softAssert.assertFalse(viewAll.isEmpty(), "No View All links.");

        for (String href : viewAll) {

            if (href == null) {
                softAssert.fail("A View All link has no address.");
                continue;
            }

            driver.get(href);

            softAssert.assertTrue(page.isAnyTextShown(15, "a", "e", "No Data Found!"), "View All opens a blank page: " + href);
        }

        softAssert.assertAll();
    }
}
