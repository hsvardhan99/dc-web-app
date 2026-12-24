package com.Test.organiser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.openqa.selenium.By;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Page.App_Page;
import com.Page.Exhibitors_Page;
import com.Page.Leaderboard_Page;
import com.Page.Sessions_Page;
import com.Utils.WaitUtils;

/*
 * What the organiser has set up is what the user sees: the same speakers,
 * companies, sessions, menu, FAQs, gallery and leaderboard rules.
 * Both sides are only read.
 */
public class Test_061_OrganiserSetup extends OrganiserBase {

    // Compares two lists of names and says exactly which ones differ
    private static void compare(SoftAssert softAssert, String what, List<String> panelNames, List<String> appNames) {

        TreeSet<String> onlyPanel = simple(panelNames);
        TreeSet<String> onlyApp = simple(appNames);

        System.out.println(what + ": organiser panel " + panelNames.size() + ", web app " + appNames.size());

        onlyPanel.removeAll(simple(appNames));
        onlyApp.removeAll(simple(panelNames));

        softAssert.assertFalse(panelNames.isEmpty(), "The organiser panel lists no " + what + ".");
        softAssert.assertTrue(onlyPanel.isEmpty(), what + " set up by the organiser but missing in the web app: " + onlyPanel);
        softAssert.assertTrue(onlyApp.isEmpty(), what + " in the web app that the organiser has not set up: " + onlyApp);
    }

    // Capitals and double spaces do not matter
    private static TreeSet<String> simple(List<String> names) {

        return names.stream().map(name -> name.toLowerCase().replaceAll("\\s+", " ").trim()).collect(Collectors.toCollection(TreeSet::new));
    }

    // The names under the heading "Speakers (22)" or "Partners (30)", with every Load More pressed
    private List<String> directory(String page) {

        App_Page app = new App_Page(driver);
        WaitUtils wait = new WaitUtils(driver);

        app.open("directory/" + page);

        By names = By.xpath("//main//h3[contains(normalize-space(),' (')]/following::*[self::h4 or self::h5][contains(@class,'text-capitalize')]");
        By loadMore = By.xpath("//main//*[self::a or self::button or self::span][normalize-space()='Load More']");

        wait.isVisible(names, 20);

        for (int i = 0; i < 15 && wait.isVisible(loadMore, 4); i++) {

            wait.jsClick(loadMore);
            App_Page.sleep(2000);
        }

        return driver.findElements(names).stream().map(name -> WaitUtils.attribute(name, "textContent").trim()).toList();
    }

    @Test
    public void verifySpeakersMatch() {

        SoftAssert softAssert = new SoftAssert();

        compare(softAssert, "Speakers", setup.speakers(), directory("speakers"));

        softAssert.assertAll();
    }

    @Test
    public void verifyExhibitorsAndSponsorsMatch() {

        SoftAssert softAssert = new SoftAssert();

        // Only the numbers are compared: the panel lists the brand, the web app the company name
        new App_Page(driver).open("directory/exhibitors");

        int total = new Exhibitors_Page(driver).getTotalCount();
        int approved = setup.exhibitors().size();

        System.out.println("Exhibitors: organiser panel " + approved + ", web app " + total);

        softAssert.assertEquals(total, approved, "Exhibitors in the web app, and approved by the organiser.");

        App_Page app = new App_Page(driver);
        app.open("sponsors");

        compare(softAssert, "Sponsors", setup.sponsors(), app.getPartnerNames());

        softAssert.assertAll();
    }

    // Load More must bring the next exhibitors, not some of the same ones again
    @Test
    public void verifyLoadMoreShowsEveryExhibitorOnce() {

        directory("exhibitors");

        List<String> cards = driver.findElements(By.xpath("//main//h3[contains(normalize-space(),' (')]"
                + "/following::h5[contains(@class,'text-capitalize')]/parent::div")).stream()
                .map(card -> WaitUtils.attribute(card, "textContent").replaceAll("\\s+", " ").trim()).toList();

        List<String> repeated = cards.stream().filter(card -> Collections.frequency(cards, card) > 1).distinct().toList();

        System.out.println("Exhibitor cards: " + cards.size() + ", shown more than once: " + repeated);

        Assert.assertFalse(cards.isEmpty(), "No exhibitors are shown.");
        Assert.assertTrue(repeated.isEmpty(), "Load More repeats exhibitors, so others never appear: " + repeated);
    }

    // Goes through every day of the Sessions page
    @Test
    public void verifySessionsMatch() {

        Sessions_Page sessions = new Sessions_Page(driver);
        App_Page app = new App_Page(driver);

        sessions.open();

        List<String> shown = new ArrayList<>();

        for (String day : sessions.getDayLabels().stream().distinct().toList()) {

            sessions.selectDay(day);

            for (String title : app.getSessionTitles()) {
                if (!shown.contains(title)) {
                    shown.add(title);
                }
            }
        }

        SoftAssert softAssert = new SoftAssert();

        compare(softAssert, "Sessions", setup.sessions(), shown);

        softAssert.assertAll();
    }

    // Every entry of "Hub: Main" is in the side menu, in the same words
    @Test
    public void verifyMenuMatches() {

        List<String> menu = setup.menu("Hub: Main");

        App_Page app = new App_Page(driver);
        app.open("home");

        List<String> links = driver.findElements(By.xpath("//a[starts-with(@href,'/eapp/')]")).stream()
                .map(link -> WaitUtils.attribute(link, "textContent").replaceAll("\\s+", " ").trim()).toList();

        System.out.println("Menu set up by the organiser: " + menu);

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertFalse(menu.isEmpty(), "The organiser panel shows no menu entries.");

        for (String entry : menu) {
            softAssert.assertTrue(links.contains(entry), "'" + entry + "' is set up but not in the web app's menu: " + links);
        }

        softAssert.assertAll();
    }

    // The Criteria tab shows the organiser's sentences and points
    @Test
    public void verifyLeaderboardRulesMatch() {

        Map<String, Integer> rules = setup.leaderboardRules();

        Leaderboard_Page leaderboard = new Leaderboard_Page(driver);
        leaderboard.open();
        leaderboard.openTab("Criteria");

        Map<String, Integer> criteria = leaderboard.getCriteria().stream()
                .collect(Collectors.toMap(rule -> rule.text().trim(), Leaderboard_Page.Rule::points, (a, b) -> a));

        System.out.println("Leaderboard rules: organiser panel " + rules.size() + ", web app " + criteria.size());

        Assert.assertFalse(rules.isEmpty(), "The organiser panel shows no rules.");
        Assert.assertEquals(criteria, rules, "The rules in the web app are not the organiser's.");
    }

    // FAQs with status Active are in the Helpdesk
    @Test
    public void verifyFaqsMatch() {

        List<String> faqs = setup.activeTitles("help-desk-hub/faqs");

        App_Page app = new App_Page(driver);
        app.open("faqs");

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertFalse(faqs.isEmpty(), "The organiser panel lists no FAQs.");

        for (String faq : faqs) {
            softAssert.assertTrue(app.waitForPageText(faq, 8), "FAQ is not in the web app: " + faq);
        }

        softAssert.assertAll();
    }
}
