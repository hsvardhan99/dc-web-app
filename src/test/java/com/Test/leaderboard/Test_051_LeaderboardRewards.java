package com.Test.leaderboard;

import static com.Page.Leaderboard_Page.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

import org.openqa.selenium.By;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.App_Page;
import com.Page.Badge_Page;
import com.Page.Documents_Page;
import com.Page.EditProfile_Page;
import com.Page.EventFeed_Page;
import com.Page.Exhibitors_Page;
import com.Page.Favourites_Page;
import com.Page.Leaderboard_Page;
import com.Page.Leaderboard_Page.Rule;
import com.Page.Login_Page;
import com.Page.Sessions_Page;
import com.Page.Speakers_Page;
import com.Utils.ConfigReader;
import com.Utils.TestFiles;
import com.Utils.WaitUtils;

/*
 * LEADERBOARD: does the user really receive the reward points?
 *
 * Each test reads My Points, does one thing the Criteria rewards, and
 * checks the exact change:
 *
 *   positive   the action adds the rule's points (Earn N Points ...)
 *   negative   no more than the limit: "only once" pays once, "(upto N)"
 *              pays N times, then nothing more
 *   negative   undoing the action (unlike, delete, remove bookmark)
 *              takes the points back, so they cannot be farmed
 *
 * and that the total on the "You" row is still the sum of My Points.
 *
 * Everything a test does is undone at the end: posts and comments are
 * deleted, bookmarks and the profile photo removed (see the rules in
 * live-app safety: "[Automation test]" Salesforce posts only, nothing
 * left behind, Feedback never submitted).
 *
 * Not run here, because they cannot be done safely on the live event:
 *   Feedback (never submitted), Scanning Contacts (needs a real badge),
 *   chat and meeting requests (two users: see Test_052).
 */
public class Test_051_LeaderboardRewards extends Base {

    private Leaderboard_Page leaderboard;
    private List<Rule> criteria;

    // How long to wait for the points to change after an action
    private static final int CHANGE_SECONDS = 25;

    // How long to watch for a change that must NOT happen
    private static final int NO_CHANGE_SECONDS = 10;

    private void login() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        leaderboard = new Leaderboard_Page(driver);

        leaderboard.open();
        leaderboard.openTab("Criteria");

        criteria = leaderboard.getCriteria();
    }

    private static String stamp() {

        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM HH:mm:ss"));
    }

    // ============================================================
    // POINT CHECKS
    // ============================================================

    private Rule rule(String name) {

        Rule rule = find(criteria, name);

        Assert.assertNotNull(rule, "Criteria has no '" + name + "' rule.");

        return rule;
    }

    private int earned(String rule) {

        return earnedFrom(leaderboard.getMyPoints(), rule);
    }

    // What the rule should show after one more reward, given its limit
    private static int afterOneMore(Rule rule, int before) {

        int next = before + rule.perAction();

        if (rule.limit() == 0) {
            return next;
        }

        return Math.min(next, Math.max(before, rule.maxPoints()));
    }

    /*
     * Reads the points from a rule after an action. When a change is
     * expected, waits for it; when none is, watches for a while to make
     * sure nothing arrives late.
     */
    private int readAfter(String rule, int before, int expected) {

        if (expected != before) {
            return leaderboard.waitForChange(rule, before, CHANGE_SECONDS);
        }

        App_Page.sleep(NO_CHANGE_SECONDS * 1000L);

        return earned(rule);
    }

    // The "You" total must always be the sum of My Points
    private void checkTotal(SoftAssert softAssert, String when) {

        Map<String, Integer> myPoints = leaderboard.getMyPoints();

        int sum = myPoints.values().stream().mapToInt(n -> n.intValue()).sum();
        int total = leaderboard.getMyRow() == null ? -1 : leaderboard.getMyRow().points();

        System.out.println(when + ": total " + total + ", My Points add up to " + sum);

        softAssert.assertEquals(total, sum, when + ": the 'You' total is not the sum of My Points " + myPoints + ".");
    }

    // The first 5 exhibitors on the list, each once
    private static List<String> firstExhibitors(List<String> names) {

        List<String> unique = new ArrayList<>(new LinkedHashSet<>(names));

        return unique.subList(0, Math.min(5, unique.size()));
    }

    // ============================================================
    // EVENT WALL
    // ============================================================

    /*
     * Positive: publishing a post adds 25 points (up to 5 posts).
     * Negative: deleting the post takes the 25 points back, so posting
     * and deleting cannot be repeated to collect points.
     */
    @Test
    public void verifyEventWallPostEarnsPoints() {

        login();

        Rule rule = rule(POST);

        int before = earned(POST);
        int expected = afterOneMore(rule, before);

        EventFeed_Page feed = new EventFeed_Page(driver);

        String post = "[Automation test] " + TestFiles.SALESFORCE_POSTS[3] + " #Leaderboard " + stamp();

        SoftAssert softAssert = new SoftAssert();

        feed.openFeed();

        String toast = feed.publishPost(post);

        try {
            Assert.assertTrue(toast.contains("Posted Successfully"), "The post was not published: " + toast);

            int after = readAfter(POST, before, expected);

            System.out.println("Event Wall post: " + before + " -> " + after + " (expected " + expected + ")");

            softAssert.assertEquals(after, expected, "Points for a new post (" + rule.text() + ").");

            checkTotal(softAssert, "After posting");

        } finally {
            feed.openFeed();
            feed.deletePost(post, true);
        }

        int afterDelete = leaderboard.waitForChange(POST, expected, CHANGE_SECONDS);

        softAssert.assertEquals(afterDelete, before, "Deleting the post did not take its points back.");

        checkTotal(softAssert, "After deleting the post");

        softAssert.assertAll();
    }

    /*
     * Positive: a like adds 10 points and a comment adds 10 points
     * (up to 10 of each). The test likes and comments on its own post.
     * Negative: taking the like away takes its 10 points back, and
     * deleting the post takes back the post's and the comment's points.
     */
    @Test
    public void verifyLikeAndCommentEarnPoints() {

        login();

        Rule likeRule = rule(LIKE);
        Rule commentRule = rule(COMMENT);

        Map<String, Integer> start = leaderboard.getMyPoints();

        int likesBefore = earnedFrom(start, LIKE);
        int commentsBefore = earnedFrom(start, COMMENT);
        int postsBefore = earnedFrom(start, POST);

        EventFeed_Page feed = new EventFeed_Page(driver);

        String post = "[Automation test] " + TestFiles.SALESFORCE_POSTS[2] + " #Leaderboard " + stamp();
        String comment = "[Automation test] " + TestFiles.SALESFORCE_COMMENTS[1];

        SoftAssert softAssert = new SoftAssert();

        feed.openFeed();

        Assert.assertTrue(feed.publishPost(post).contains("Posted Successfully"), "The test post was not published.");

        try {
            // ---------- like ----------
            feed.openFeed();
            feed.react(post, "Like");

            int likeExpected = afterOneMore(likeRule, likesBefore);
            int likes = readAfter(LIKE, likesBefore, likeExpected);

            System.out.println("Like: " + likesBefore + " -> " + likes + " (expected " + likeExpected + ")");

            softAssert.assertEquals(likes, likeExpected, "Points for a like (" + likeRule.text() + ").");

            // ---------- comment ----------
            feed.openFeed();
            feed.openCommentsOf(post);
            feed.sendComment(comment);

            App_Page.sleep(2000);
            feed.openFeed();

            softAssert.assertTrue(feed.getCommentCount(post) > 0, "The comment was not added.");

            int commentExpected = afterOneMore(commentRule, commentsBefore);
            int comments = readAfter(COMMENT, commentsBefore, commentExpected);

            System.out.println("Comment: " + commentsBefore + " -> " + comments + " (expected " + commentExpected + ")");

            softAssert.assertEquals(comments, commentExpected, "Points for a comment (" + commentRule.text() + ").");

            checkTotal(softAssert, "After like and comment");

            // ---------- un-like ----------
            feed.openFeed();
            feed.react(post, "Like");   // choosing the same reaction again takes it away

            int afterUnlike = leaderboard.waitForChange(LIKE, likeExpected, CHANGE_SECONDS);

            softAssert.assertEquals(afterUnlike, likesBefore, "Taking the like away did not take its points back.");

        } finally {
            feed.openFeed();
            feed.deletePost(post, true);
        }

        // Deleting the post removes its comment too
        int commentsAfterDelete = leaderboard.waitForChange(COMMENT, afterOneMore(commentRule, commentsBefore), CHANGE_SECONDS);

        Map<String, Integer> end = leaderboard.getMyPoints();

        softAssert.assertEquals(commentsAfterDelete, commentsBefore, "Deleting the post did not take the comment's points back.");
        softAssert.assertEquals(earnedFrom(end, POST), postsBefore, "Deleting the post did not take the post's points back.");
        softAssert.assertEquals(earnedFrom(end, LIKE), likesBefore, "Like points changed after the test.");

        checkTotal(softAssert, "After deleting the post");

        softAssert.assertAll();
    }

    // ============================================================
    // BOOKMARKS
    // ============================================================

    /*
     * Positive: each session bookmarked adds 5 points.
     * Negative: the 6th and later bookmarks add nothing ("upto 5").
     * Negative: removing a bookmark takes its 5 points back.
     *
     * Bookmarks sessions one by one until the limit is reached and one
     * more after it, then removes every bookmark the test added.
     */
    @Test
    public void verifySessionBookmarksEarnPointsUpToTheLimit() {

        login();

        Rule rule = rule(BOOKMARK_SESSION);

        int start = earned(BOOKMARK_SESSION);

        App_Page app = new App_Page(driver);
        Sessions_Page sessions = new Sessions_Page(driver);

        // day -> session titles this test bookmarked
        List<String[]> added = new ArrayList<>();

        SoftAssert softAssert = new SoftAssert();

        try {
            int points = start;
            boolean passedLimit = false;

            sessions.open();

            for (String day : sessions.getDayLabels()) {

                app.selectSessionDay(day);

                for (String title : new LinkedHashSet<>(app.getSessionTitles())) {

                    if (app.isSessionFavourite(title)) {
                        continue;
                    }

                    int expected = afterOneMore(rule, points);

                    app.toggleSessionFavourite(title);
                    added.add(new String[]{day, title});

                    int now = readAfter(BOOKMARK_SESSION, points, expected);

                    System.out.println("Bookmarked session '" + title + "': " + points + " -> " + now + " (expected " + expected + ")");

                    softAssert.assertEquals(now, expected, "Points after bookmarking session '" + title + "' (" + rule.text() + ").");

                    passedLimit = expected == points;   // nothing more to earn: the limit was reached
                    points = now;

                    sessions.open();
                    app.selectSessionDay(day);

                    if (passedLimit) {
                        break;
                    }
                }

                if (passedLimit) {
                    break;
                }
            }

            if (added.isEmpty()) {
                throw new SkipException("Every session is already bookmarked, so none can be added.");
            }

            softAssert.assertTrue(points <= rule.maxPoints(), "Session bookmarks paid more than the limit: " + points);

            checkTotal(softAssert, "After bookmarking sessions");

        } finally {
            // Remove the test's bookmarks again
            for (String[] session : added) {
                sessions.open();
                app.selectSessionDay(session[0]);
                if (app.isSessionFavourite(session[1])) {
                    app.toggleSessionFavourite(session[1]);
                }
            }
        }

        if (!added.isEmpty()) {

            App_Page.sleep(3000);

            softAssert.assertEquals(earned(BOOKMARK_SESSION), start,
                    "Removing the bookmarks did not take their points back (started with " + start + ").");

            checkTotal(softAssert, "After removing the session bookmarks");
        }

        softAssert.assertAll();
    }

    /*
     * Positive: bookmarking a speaker adds 5 points while under the
     * limit. Negative: at the limit (5 speakers, 25 points) it adds
     * nothing. Removing the bookmark puts the points back as they were.
     */
    @Test
    public void verifySpeakerBookmarkEarnsPointsUpToTheLimit() {

        login();

        Rule rule = rule(BOOKMARK_SPEAKER);

        int before = earned(BOOKMARK_SPEAKER);
        int expected = afterOneMore(rule, before);

        Speakers_Page speakers = new Speakers_Page(driver);
        Favourites_Page favourites = new Favourites_Page(driver);

        speakers.openSpeakers();

        String speaker = favourites.findSpeakerToAdd();

        SoftAssert softAssert = new SoftAssert();

        try {
            favourites.addFavourite(speaker);

            int after = readAfter(BOOKMARK_SPEAKER, before, expected);

            System.out.println("Bookmarked speaker " + speaker + ": " + before + " -> " + after + " (expected " + expected + ")");

            softAssert.assertEquals(after, expected, "Points after bookmarking speaker " + speaker
                    + (expected == before ? " (already at the limit of " + rule.maxPoints() + ")" : "") + ".");

        } finally {
            speakers.openSpeakers();
            favourites.removeFavourite(speaker);
        }

        App_Page.sleep(3000);

        softAssert.assertEquals(earned(BOOKMARK_SPEAKER), before, "Speaker bookmark points did not go back after removing it.");

        checkTotal(softAssert, "After the speaker bookmark");

        softAssert.assertAll();
    }

    /*
     * Positive: bookmarking an exhibitor (on its page) adds 5 points while
     * under the limit. Negative: at the limit it adds nothing. The
     * bookmark is removed again.
     */
    @Test
    public void verifyExhibitorBookmarkEarnsPointsUpToTheLimit() {

        login();

        Rule rule = rule(BOOKMARK_EXHIBITOR);

        Documents_Page documents = new Documents_Page(driver);
        Exhibitors_Page exhibitors = new Exhibitors_Page(driver);
        WaitUtils wait = new WaitUtils(driver);

        By bookmark = By.xpath("(" + App_Page.PAGE + "//a[.//i[contains(@class,'bi-bookmark')]])[1]");
        By filled = By.xpath("(" + App_Page.PAGE + "//a[.//i[contains(@class,'bi-bookmark')]])[1]//i[contains(@class,'fill')]");

        new App_Page(driver).open("directory/exhibitors");

        // An exhibitor that is not bookmarked yet
        String exhibitor = null;

        // Only the first few, as opening an exhibitor is itself a (permanent) visit
        for (String name : firstExhibitors(exhibitors.getExhibitorNames())) {

            documents.openExhibitor(name);
            App_Page.sleep(1500);

            if (driver.findElements(filled).isEmpty()) {
                exhibitor = name;
                break;
            }
        }

        if (exhibitor == null) {
            throw new SkipException("Every exhibitor is already bookmarked.");
        }

        int before = earned(BOOKMARK_EXHIBITOR);
        int expected = afterOneMore(rule, before);

        SoftAssert softAssert = new SoftAssert();

        try {
            documents.openExhibitor(exhibitor);
            App_Page.sleep(1500);

            wait.jsClick(bookmark);
            App_Page.sleep(2000);

            softAssert.assertFalse(driver.findElements(filled).isEmpty(), exhibitor + " was not bookmarked.");

            int after = readAfter(BOOKMARK_EXHIBITOR, before, expected);

            System.out.println("Bookmarked exhibitor " + exhibitor + ": " + before + " -> " + after + " (expected " + expected + ")");

            softAssert.assertEquals(after, expected, "Points after bookmarking exhibitor " + exhibitor
                    + (expected == before ? " (already at the limit of " + rule.maxPoints() + ")" : "") + ".");

        } finally {
            documents.openExhibitor(exhibitor);
            App_Page.sleep(1500);

            if (!driver.findElements(filled).isEmpty()) {
                wait.jsClick(bookmark);
                App_Page.sleep(2000);
            }
        }

        App_Page.sleep(3000);

        softAssert.assertEquals(earned(BOOKMARK_EXHIBITOR), before, "Exhibitor bookmark points did not go back after removing it.");

        checkTotal(softAssert, "After the exhibitor bookmark");

        softAssert.assertAll();
    }

    // ============================================================
    // EXHIBITORS
    // ============================================================

    /*
     * Positive: visiting the Exhibitors page gives 10 points, once.
     * Visiting an exhibitor's profile gives 10 points per exhibitor.
     *
     * Negative: the Exhibitor Page reward is never more than 10 ("only
     * once"); visiting the same exhibitor again gives nothing more; the
     * profile reward is never more than 10 x the number of exhibitors.
     *
     * Visits are permanent (they cannot be undone), so only the first few
     * exhibitors are visited: each visit must add 0 (seen before) or 10.
     */
    @Test
    public void verifyExhibitorVisitRewards() {

        login();

        Rule pageRule = rule(EXHIBITOR_PAGE);
        Rule profileRule = rule(EXHIBITOR_PROFILE);

        Exhibitors_Page exhibitors = new Exhibitors_Page(driver);

        new App_Page(driver).open("directory/exhibitors");
        App_Page.sleep(3000);

        int total = exhibitors.getTotalCount();
        List<String> names = new ArrayList<>(new LinkedHashSet<>(exhibitors.getExhibitorNames()));

        Assert.assertFalse(names.isEmpty(), "The Exhibitors page lists nobody.");

        int pagePoints = earned(EXHIBITOR_PAGE);

        SoftAssert softAssert = new SoftAssert();

        System.out.println("Exhibitor Page points after visiting it: " + pagePoints + ". Exhibitors: " + total);

        softAssert.assertEquals(pagePoints, pageRule.perAction(), "'" + pageRule.text() + "' should give "
                + pageRule.perAction() + " points once the page has been visited, but My Points shows " + pagePoints + ".");

        // Visit a few exhibitors' profiles, one at a time
        Documents_Page documents = new Documents_Page(driver);

        int points = earned(EXHIBITOR_PROFILE);
        String newlyVisited = null;

        for (String name : firstExhibitors(names)) {

            documents.openExhibitor(name);
            App_Page.sleep(2000);

            int now = readAfter(EXHIBITOR_PROFILE, points, -1);

            System.out.println("Visited exhibitor " + name + ": " + points + " -> " + now);

            softAssert.assertTrue(now == points || now == points + profileRule.perAction(),
                    "Visiting " + name + " changed '" + profileRule.text() + "' by " + (now - points)
                    + " (should be 0 if seen before, or " + profileRule.perAction() + ").");

            if (now > points && newlyVisited == null) {
                newlyVisited = name;
            }

            points = now;
        }

        // Visit one of them again: nothing more
        String again = newlyVisited != null ? newlyVisited : names.get(0);

        documents.openExhibitor(again);
        App_Page.sleep(2000);

        softAssert.assertEquals(readAfter(EXHIBITOR_PROFILE, points, points), points,
                "Visiting " + again + " again gave more points.");

        if (total > 0) {
            softAssert.assertTrue(points <= profileRule.perAction() * total, "'" + profileRule.text() + "' shows "
                    + points + " points, more than " + profileRule.perAction() + " for each of the " + total + " exhibitors.");
        }

        softAssert.assertEquals(points % profileRule.perAction(), 0, "Exhibitor profile points are not in steps of "
                + profileRule.perAction() + ": " + points);

        // And the Exhibitors page again: still only once
        new App_Page(driver).open("directory/exhibitors");
        App_Page.sleep(2000);

        softAssert.assertEquals(readAfter(EXHIBITOR_PAGE, pagePoints, pagePoints), pagePoints,
                "Visiting the Exhibitors page again gave more points.");

        checkTotal(softAssert, "After the exhibitor visits");

        softAssert.assertAll();
    }

    /*
     * Positive: opening an exhibitor's document is rewarded in steps of 10.
     * Negative: opening the same document again gives nothing more.
     */
    @Test
    public void verifyExhibitorDocumentRewardIsNotRepeated() {

        login();

        Rule rule = rule(EXHIBITOR_DOCUMENT);

        Documents_Page documents = new Documents_Page(driver);

        new App_Page(driver).open("directory/exhibitors");

        String exhibitor = null;
        List<String> docs = List.of();

        // Salesforce has documents; the others are tried only if it has none
        List<String> candidates = new ArrayList<>(List.of("Salesforce"));
        candidates.addAll(firstExhibitors(new Exhibitors_Page(driver).getExhibitorNames()));

        for (String name : new LinkedHashSet<>(candidates)) {

            documents.openExhibitor(name);

            if (documents.getExhibitorSections().contains("Documents")) {

                documents.openExhibitorSection("Documents");
                documents.getPanelText("Documents");

                docs = documents.getDocumentNames();

                if (!docs.isEmpty()) {
                    exhibitor = name;
                    break;
                }
            }
        }

        if (exhibitor == null) {
            throw new SkipException("No exhibitor has a document.");
        }

        int before = earned(EXHIBITOR_DOCUMENT);

        SoftAssert softAssert = new SoftAssert();

        int[] after = new int[2];

        for (int visit = 0; visit < 2; visit++) {

            documents.openExhibitor(exhibitor);
            documents.openExhibitorSection("Documents");
            documents.getPanelText("Documents");
            documents.openDocument(docs.get(0));
            documents.isViewerOpen(15);
            App_Page.sleep(3000);

            after[visit] = readAfter(EXHIBITOR_DOCUMENT, visit == 0 ? before : after[0], -1);
        }

        System.out.println("Document '" + docs.get(0) + "' of " + exhibitor + ": " + before + " -> " + after[0] + " -> " + after[1]);

        softAssert.assertTrue(after[0] == before || after[0] == before + rule.perAction(),
                "Opening a document changed the points by " + (after[0] - before) + ", not 0 or " + rule.perAction() + ".");

        softAssert.assertEquals(after[1], after[0], "Opening the same document again gave more points.");

        softAssert.assertEquals(after[1] % rule.perAction(), 0, "Document points are not in steps of " + rule.perAction() + ": " + after[1]);

        checkTotal(softAssert, "After the document visits");

        softAssert.assertAll();
    }

    // ============================================================
    // PROFILE (one-time rewards)
    // ============================================================

    /*
     * Positive: a profile photo gives 50 points.
     * Negative: changing the photo to another one gives nothing more
     * ("Only Once"). The photo is removed at the end.
     */
    @Test
    public void verifyProfilePhotoRewardIsGivenOnce() {

        login();

        Rule rule = rule(PROFILE_PHOTO);

        EditProfile_Page profile = new EditProfile_Page(driver);

        profile.openEditProfile();
        profile.skipIfUserHasPhoto();

        String photoBefore = profile.getPhotoInEditProfile();

        int before = earned(PROFILE_PHOTO);

        SoftAssert softAssert = new SoftAssert();

        try {
            profile.openEditProfile();

            String uploaded = profile.uploadPhoto(TestFiles.salesforceImage("salesforce-profile", "Salesforce Trailblazer"));

            Assert.assertTrue(uploaded.contains("profile photo updated successfully"), "The photo was not uploaded: " + uploaded);

            int first = readAfter(PROFILE_PHOTO, before, rule.perAction() == before ? before : rule.perAction());

            System.out.println("Profile photo: " + before + " -> " + first);

            softAssert.assertEquals(first, rule.perAction(), "Points after uploading a profile photo (" + rule.text() + ").");

            // A second, different photo
            profile.openEditProfile();

            String again = profile.uploadPhoto(TestFiles.salesforceImage("salesforce-photo-6", "Salesforce Dreamforce"));

            softAssert.assertTrue(again.contains("profile photo updated successfully"), "The second photo was not uploaded: " + again);

            int second = readAfter(PROFILE_PHOTO, first, first);

            System.out.println("Profile photo changed again: " + first + " -> " + second);

            softAssert.assertEquals(second, rule.perAction(), "Changing the photo again paid the 'Only Once' reward again.");

            checkTotal(softAssert, "After the profile photos");

        } finally {
            // Put the profile back without a photo, as before the test
            if (photoBefore.isEmpty()) {
                profile.openEditProfile();
                if (!profile.getPhotoInEditProfile().isEmpty()) {
                    profile.removePhoto();
                }
            }
        }

        softAssert.assertAll();
    }

    /*
     * Negative: saving the profile again with Bio, Twitter, Facebook and
     * LinkedIn filled in does not pay those "Only Once" rewards again.
     * Each stays at its one-time amount.
     */
    @Test
    public void verifyProfileDetailRewardsAreGivenOnce() {

        login();

        String[] rules = {BIO, TWITTER, FACEBOOK, LINKEDIN};

        Map<String, Integer> before = leaderboard.getMyPoints();

        new EditProfile_Page(driver).editProfile(
                ConfigReader.getProperty("designation"),
                ConfigReader.getProperty("companyName"),
                "91",
                ConfigReader.getProperty("mobile"),
                ConfigReader.getProperty("website"),
                ConfigReader.getProperty("bio"),
                ConfigReader.getProperty("twitter"),
                ConfigReader.getProperty("facebook"),
                ConfigReader.getProperty("linkedin"));

        App_Page.sleep(NO_CHANGE_SECONDS * 1000L);

        Map<String, Integer> after = leaderboard.getMyPoints();

        SoftAssert softAssert = new SoftAssert();

        for (String name : rules) {

            Rule rule = rule(name);

            int was = earnedFrom(before, name);
            int now = earnedFrom(after, name);

            System.out.println(name + ": " + was + " -> " + now);

            softAssert.assertEquals(now, rule.perAction(), "'" + rule.text() + "' should be paid once ("
                    + rule.perAction() + ") when the field is filled in. Before saving: " + was + ", after: " + now + ".");
        }

        checkTotal(softAssert, "After saving the profile");

        softAssert.assertAll();
    }

    // ============================================================
    // SCANNING CONTACTS
    // ============================================================

    /*
     * Negative: entering a code that is not a real badge in My Badge >
     * Add Manually earns no Scanning Contacts points.
     */
    @Test
    public void verifyInvalidBadgeCodeEarnsNoScanPoints() {

        login();

        int before = earned(SCAN);

        Badge_Page badge = new Badge_Page(driver);

        badge.open("scan");
        badge.openAddManually();

        String message = badge.submitQrCode("AUTOMATION-TEST-NOT-A-CODE");

        System.out.println("Unknown badge code: " + message);

        // The refusal message itself is checked in Test_032.verifyAddManuallyRejectsEmptyAndUnknownCodes;
        // here only the points matter.
        Assert.assertEquals(readAfter(SCAN, before, before), before, "An unknown badge code earned Scanning Contacts points.");
    }

    /*
     * Negative: rewards that need an action the test user has not done
     * are not given. Feedback is never submitted by this suite, so the
     * test user must have no Feedback points.
     */
    @Test
    public void verifyNoFeedbackPointsWithoutFeedback() {

        login();

        // Somebody may have given feedback for this user by hand: then it pays once
        App_Page app = new App_Page(driver);
        app.open("feedback/event");

        boolean given = app.waitForPageText("already submitted your feedback", 8);

        Assert.assertEquals(earned(FEEDBACK), given ? rule(FEEDBACK).perAction() : 0,
                given ? "Feedback was given once, but its points do not match." : "The user has Feedback points without giving feedback.");
    }
}
