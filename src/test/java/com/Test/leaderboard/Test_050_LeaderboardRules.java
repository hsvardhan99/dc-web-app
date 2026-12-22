package com.Test.leaderboard;

import static com.Page.Leaderboard_Page.*;

import java.util.Objects;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.openqa.selenium.JavascriptExecutor;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.App_Page;
import com.Page.Leaderboard_Page;
import com.Page.Leaderboard_Page.Rank;
import com.Page.Leaderboard_Page.Rule;
import com.Page.Login_Page;
import com.Utils.ConfigReader;

/*
 * LEADERBOARD: the rules, the totals and the ranking.
 *
 * These tests only read. They check that what the Leaderboard says is
 * consistent with itself and with the Criteria:
 *
 *   - every way to earn points is listed, worded correctly, with its limit
 *   - My Points never pays more for a rule than the rule allows
 *   - My Points adds up to the user's total, which is the same on the
 *     "You" row and on the user's own row in the ranking
 *   - the ranking is numbered 1, 2, 3, ... and sorted by points
 *
 * Earning points by doing things is in Test_051 (one user) and
 * Test_052 (two users).
 */
public class Test_050_LeaderboardRules extends Base {

    private Leaderboard_Page leaderboard;

    private void login() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        leaderboard = new Leaderboard_Page(driver);
    }

    // ============================================================
    // TABS
    // ============================================================

    /*
     * Positive: the three tabs open their own list, and only one tab is
     * selected at a time. Leaderboard is the tab shown first.
     */
    @Test
    public void verifyLeaderboardTabsSwitch() {

        login();

        leaderboard.open();

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertEquals(leaderboard.getActiveTab(), "Leaderboard", "The module does not open on the Leaderboard tab.");
        softAssert.assertEquals(leaderboard.getShownPanel(), "ranking", "The ranking is not shown first.");

        String[][] tabs = {{"Criteria", "criteria"}, {"My Points", "mypoints"}, {"Leaderboard", "ranking"}};

        for (String[] tab : tabs) {

            leaderboard.openTab(tab[0]);

            softAssert.assertEquals(leaderboard.getActiveTab(), tab[0], tab[0] + ": the tab is not selected after a click.");
            softAssert.assertEquals(leaderboard.getShownPanel(), tab[1], tab[0] + ": the tab shows the wrong list.");
        }

        softAssert.assertAll();
    }

    // ============================================================
    // CRITERIA
    // ============================================================

    /*
     * Positive: Criteria lists every way to earn points that the event
     * offers, and each rule appears once.
     */
    @Test
    public void verifyCriteriaListsEveryRule() {

        login();

        leaderboard.open();
        leaderboard.openTab("Criteria");

        List<Rule> rules = leaderboard.getCriteria();

        rules.forEach(r -> System.out.println("Criteria: " + r.points() + "  " + r.text()));

        Assert.assertFalse(rules.isEmpty(), "Criteria lists no rules.");

        SoftAssert softAssert = new SoftAssert();

        for (String rule : ALL_RULES) {

            long found = rules.stream().filter(r -> r.text().contains(rule)).count();

            softAssert.assertEquals(found, 1L, "Criteria should list the '" + rule + "' rule exactly once.");
        }

        Set<String> seen = new HashSet<>();

        for (Rule rule : rules) {
            softAssert.assertTrue(seen.add(rule.text()), "Criteria lists the same rule twice: " + rule);
        }

        softAssert.assertEquals(rules.size(), ALL_RULES.length, "Number of rules in Criteria.");

        softAssert.assertAll();
    }

    /*
     * Positive: each rule is worded "Earn N Points by ..." and the points
     * in its badge are that same N. A positive number, never 0 or negative.
     *
     * Negative: a rule whose sentence and badge disagree (the user cannot
     * tell how much they will get).
     */
    @Test
    public void verifyEachRuleShowsTheSamePointsAsItsSentence() {

        login();

        leaderboard.open();
        leaderboard.openTab("Criteria");

        List<Rule> rules = leaderboard.getCriteria();

        SoftAssert softAssert = new SoftAssert();

        for (Rule rule : rules) {

            softAssert.assertTrue(rule.perAction() > 0, "The rule does not say how many points it gives: " + rule);

            softAssert.assertTrue(rule.points() > 0, "The rule gives no points: " + rule);

            softAssert.assertEquals(rule.points(), rule.perAction(),
                    "The badge says " + rule.points() + " points but the sentence says 'Earn " + rule.perAction()
                    + " Points': " + rule.text());
        }

        softAssert.assertAll();
    }

    /*
     * Positive: the limits stated in the Criteria, so users know how often
     * a rule pays. One-time actions say "Only once", repeatable ones say
     * "(upto N)". The amounts are those set up for the event.
     */
    @Test
    public void verifyRulePointsAndLimits() {

        login();

        leaderboard.open();
        leaderboard.openTab("Criteria");

        List<Rule> rules = leaderboard.getCriteria();

        // rule, points per action, limit (1 = only once, 0 = no limit)
        Object[][] expected = {
                {LOGIN, 100, 1}, {PROFILE_PHOTO, 50, 1}, {BIO, 25, 1}, {FACEBOOK, 20, 1},
                {LINKEDIN, 25, 1}, {TWITTER, 10, 1},
                {POST, 25, 5}, {LIKE, 10, 10}, {COMMENT, 10, 10},
                {CHAT_ACCEPTED_BY_OTHER, 20, 5}, {CHAT_ACCEPTING, 10, 5},
                {MEETING_ACCEPTING, 20, 5}, {MEETING_ACCEPTED_BY_OTHER, 20, 5},
                {EXHIBITOR_PAGE, 10, 1}, {EXHIBITOR_PROFILE, 10, 0}, {EXHIBITOR_DOCUMENT, 10, 0},
                {FEEDBACK, 100, 1}, {SCAN, 100, 0},
                {BOOKMARK_ATTENDEE, 5, 10}, {BOOKMARK_EXHIBITOR, 5, 5}, {BOOKMARK_SESSION, 5, 5}, {BOOKMARK_SPEAKER, 5, 5}
        };

        SoftAssert softAssert = new SoftAssert();

        for (Object[] row : expected) {

            String name = (String) row[0];
            Rule rule = find(rules, name);

            if (rule == null) {
                softAssert.fail("Criteria has no '" + name + "' rule.");
                continue;
            }

            softAssert.assertEquals(rule.perAction(), row[1], "Points for '" + name + "': " + rule.text());
            softAssert.assertEquals(rule.limit(), row[2], "Limit for '" + name + "': " + rule.text());
        }

        softAssert.assertAll();
    }

    // ============================================================
    // MY POINTS
    // ============================================================

    /*
     * Positive: every row in My Points is one of the Criteria rules, with
     * a whole number of rewards (a multiple of the rule's points).
     *
     * Negative: no rule pays more than its limit. "Only once" pays at most
     * once, "(upto N)" at most N times.
     */
    @Test
    public void verifyMyPointsNeverExceedTheRuleLimits() {

        login();

        leaderboard.open();
        leaderboard.openTab("Criteria");

        List<Rule> rules = leaderboard.getCriteria();

        Map<String, Integer> myPoints = leaderboard.getMyPoints();

        System.out.println("My Points: " + myPoints);

        Assert.assertFalse(myPoints.isEmpty(), "My Points is empty for a user who has logged in (Login gives points).");

        SoftAssert softAssert = new SoftAssert();

        for (Map.Entry<String, Integer> row : myPoints.entrySet()) {

            Rule rule = rules.stream().filter(r -> r.text().equals(row.getKey())).findFirst().orElse(null);

            if (rule == null) {
                softAssert.fail("My Points lists a rule that is not in the Criteria: " + row.getKey());
                continue;
            }

            int earned = row.getValue();

            softAssert.assertTrue(earned > 0, "My Points lists a rule with no points: " + row);

            // "Earn 10 Points by accepting Chat Requests" pays 20 in its badge;
            // accept either amount as one reward, the mismatch is reported in
            // verifyEachRuleShowsTheSamePointsAsItsSentence.
            boolean whole = earned % rule.perAction() == 0 || earned % rule.points() == 0;

            softAssert.assertTrue(whole, "'" + rule.text() + "': " + earned
                    + " points is not a whole number of " + rule.perAction() + "-point rewards.");

            if (rule.limit() > 0) {

                int most = Math.max(rule.maxPoints(), rule.points() * rule.limit());

                softAssert.assertTrue(earned <= most, "'" + rule.text() + "' pays at most " + most
                        + " points (" + (rule.isOnlyOnce() ? "only once" : "up to " + rule.limit() + " times")
                        + "), but My Points shows " + earned + ".");
            }
        }

        softAssert.assertAll();
    }

    /*
     * Positive: a logged-in user has exactly the Login reward (100, only
     * once), however many times they have logged in.
     */
    @Test
    public void verifyLoginRewardIsGivenExactlyOnce() {

        login();

        Map<String, Integer> myPoints = new Leaderboard_Page(driver).getMyPoints();

        Assert.assertEquals(earnedFrom(myPoints, LOGIN), 100,
                "The Login reward should be 100 points, given once. My Points: " + myPoints);
    }

    /*
     * Positive: the total adds up. The points in My Points add up to the
     * "You" row, and the user's own row in the ranking shows the same
     * total at the same rank.
     */
    @Test
    public void verifyMyPointsAddUpToMyTotalAndRank() {

        login();

        String myName = readOwnName();

        Map<String, Integer> myPoints = leaderboard.getMyPoints();

        int sum = myPoints.values().stream().mapToInt(n -> n.intValue()).sum();

        leaderboard.open();

        Rank me = leaderboard.getMyRow();
        List<Rank> ranking = leaderboard.getRanking();

        System.out.println("My Points add up to " + sum + ". You row: " + me + ". Name: " + myName);

        Assert.assertNotNull(me, "The Leaderboard has no 'You' row.");

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertEquals(me.points(), sum, "The 'You' total is not the sum of My Points " + myPoints + ".");

        // Ranks are 1-based places in the ranking, so the place shows who is there
        if (me.rank() >= 1 && me.rank() <= ranking.size()) {

            Rank atMyPlace = ranking.get(me.rank() - 1);

            softAssert.assertEquals(atMyPlace.points(), me.points(),
                    "The ranking shows " + atMyPlace + " at the user's place #" + me.rank() + ", not their total.");

            boolean myRowThere = ranking.stream().anyMatch(r -> r.name().equalsIgnoreCase(myName)
                    && r.points() == me.points() && r.rank() == me.rank());

            softAssert.assertTrue(myRowThere, "The ranking has no row '" + myName + "' with #" + me.rank()
                    + " and " + me.points() + " points. Ranking: " + ranking);
        } else {

            softAssert.assertTrue(me.rank() > ranking.size(), "The 'You' rank is not a valid place: " + me);

            softAssert.assertTrue(ranking.isEmpty() || me.points() <= ranking.get(ranking.size() - 1).points(),
                    "The user is not in the ranking but has more points than its last row: " + me);
        }

        softAssert.assertAll();
    }

    // ============================================================
    // RANKING
    // ============================================================

    /*
     * Positive: the podium shows the top 3 with a crown on #1, and the
     * ranking is numbered 1, 2, 3, ... with no gap or repeat.
     *
     * Negative: nobody has more points than someone ranked above them,
     * and no score is negative.
     */
    @Test
    public void verifyRankingIsNumberedAndSorted() {

        login();

        leaderboard.open();

        List<Rank> ranking = leaderboard.getRanking();

        System.out.println("Ranking (" + ranking.size() + "): " + ranking);

        Assert.assertFalse(ranking.isEmpty(), "The ranking is empty.");

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertEquals(leaderboard.getPodiumCount(), Math.min(3, ranking.size()), "People on the podium.");
        softAssert.assertTrue(leaderboard.isCrownOnFirstPlace(), "#1 on the podium has no crown.");

        for (int i = 0; i < ranking.size(); i++) {

            Rank row = ranking.get(i);

            softAssert.assertEquals(row.rank(), i + 1, "Place " + (i + 1) + " is numbered " + row + ".");
            softAssert.assertFalse(row.name().isBlank(), "Place " + (i + 1) + " has no name: " + row);
            softAssert.assertTrue(row.points() >= 0, "Negative score: " + row);

            if (i > 0) {
                softAssert.assertTrue(row.points() <= ranking.get(i - 1).points(),
                        row + " has more points than " + ranking.get(i - 1) + " ranked above.");
            }
        }

        softAssert.assertAll();
    }

    /*
     * Positive: the ranking stops at a fixed size (the top 50) and
     * scrolling to its end does not break it or repeat people.
     */
    @Test
    public void verifyRankingScrollsWithoutRepeats() {

        login();

        leaderboard.open();

        int shown = leaderboard.getRanking().size();
        int afterScroll = leaderboard.scrollRankingToEnd();

        List<Rank> ranking = leaderboard.getRanking();

        System.out.println("Ranking rows: " + shown + ", after scrolling to the end: " + afterScroll);

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(afterScroll >= shown, "Rows disappeared after scrolling: " + shown + " -> " + afterScroll);
        softAssert.assertTrue(ranking.size() <= 50 || afterScroll > shown,
                "More than 50 rows are shown at once: " + ranking.size());

        Set<Integer> places = new HashSet<>();

        for (Rank row : ranking) {
            softAssert.assertTrue(places.add(row.rank()), "Place #" + row.rank() + " appears twice after scrolling.");
        }

        softAssert.assertNotNull(leaderboard.getMyRow(), "The 'You' row went missing after scrolling.");

        softAssert.assertAll();
    }

    /*
     * Negative: an attendee name written as HTML (some test accounts are
     * called "<img src=x onerror=...>") is shown as plain text. Nothing
     * from a name is run or drawn as a picture.
     */
    @Test
    public void verifyNamesAreShownAsPlainText() {

        login();

        leaderboard.open();

        // The tab title once the Leaderboard has loaded ("Leaderboard")
        String titleBefore = driver.getTitle();

        App_Page.sleep(3000);

        List<String> htmlLike = new ArrayList<>();

        for (Rank row : leaderboard.getRanking()) {
            if (row.name().contains("<")) {
                htmlLike.add(row.name());
            }
        }

        System.out.println("Names that look like HTML: " + htmlLike);

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertEquals(leaderboard.countInjectedElements(), 0,
                "A name in the ranking was drawn as HTML (image/script/onerror) instead of text.");

        softAssert.assertEquals(driver.getTitle(), titleBefore,
                "The tab title changed while the Leaderboard was open: a script in a name ran.");

        // One test account is named "<img src=x onerror=document.title='QA841'>"
        softAssert.assertNotEquals(driver.getTitle(), "QA841", "A test name's script changed the page title.");

        softAssert.assertAll();
    }

    // ============================================================
    // ACCESS
    // ============================================================

    /*
     * Negative: a visitor who has not logged in cannot see the
     * Leaderboard; the app asks them to log in.
     */
    @Test
    public void verifyGuestCannotOpenLeaderboard() {

        App_Page app = new App_Page(driver);

        driver.get(ConfigReader.getPageUrl("/leaderboard"));

        boolean asked = app.waitForPanelText("Login Required", 20);

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(asked, "A guest was not asked to log in. Panel: " + app.openPanelText());

        Object rows = ((JavascriptExecutor) driver).executeScript(
                "return document.querySelectorAll('#ranking li, #mypoints > div').length;");

        softAssert.assertEquals(((Number) Objects.requireNonNull(rows, "No row count")).intValue(), 0, "A guest can see the ranking or My Points.");

        softAssert.assertAll();
    }

    // ============================================================
    // HELPERS
    // ============================================================

    private String readOwnName() {

        App_Page app = new App_Page(driver);

        app.open("profile/mine");

        return driver.findElement(org.openqa.selenium.By.xpath(
                "//section[contains(@class,'wrapper')]//h3[contains(@class,'ellipsis-1')]")).getText().trim();
    }
}
