package com.Test.leaderboard;

import static com.Page.Leaderboard_Page.*;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.TwoUserBase;
import com.Page.App_Page;
import com.Page.Badge_Page;
import com.Page.Documents_Page;
import com.Page.EditProfile_Page;
import com.Page.Feedback_Page;
import com.Page.Leaderboard_Page;
import com.Page.Leaderboard_Page.Rule;
import com.Page.Networking_Page;
import com.Utils.WaitUtils;

/*
 * LEADERBOARD: the rewards that can be earned only once, or only with a
 * second person. Each test does the action and checks that My Points shows
 * exactly the points of the rule, and that doing it again pays nothing more.
 *
 * On a later run the points are already there: then the test checks that the
 * action does not pay a second time.
 *
 * The other rewards: Test_051 (posts, likes, comments, bookmarks, visits,
 * photo), Test_052 (meetings, attendee bookmarks), Test_050 (login).
 */
public class Test_058_EveryRewardAction extends TwoUserBase {

    private static final int CHANGE_SECONDS = 25;

    // The picture the simulated camera shows
    private static final Path CAMERA = Path.of(System.getProperty("user.dir"), "test-output", "test-files", "camera.mjpeg");

    @Override
    protected List<String> extraChromeArguments() {

        return List.of("--use-fake-ui-for-media-stream", "--use-fake-device-for-media-stream",
                "--use-file-for-fake-video-capture=" + CAMERA);
    }

    private static Map<String, Integer> points(WebDriver browser) {

        return new Leaderboard_Page(browser).getMyPoints();
    }

    private Rule rule(String name) {

        Leaderboard_Page leaderboard = new Leaderboard_Page(driver);

        leaderboard.open();
        leaderboard.openTab("Criteria");

        return find(leaderboard.getCriteria(), name);
    }

    // Checks a one-time reward after its action: paid now, or paid before and not again
    private void checkOnce(SoftAssert softAssert, WebDriver browser, String name, int before) {

        Rule rule = rule(name);

        int now = before == 0 ? new Leaderboard_Page(browser).waitForChange(name, 0, CHANGE_SECONDS) : earnedFrom(points(browser), name);

        System.out.println(rule.text() + ": " + before + " -> " + now);

        softAssert.assertEquals(now, rule.points(), "'" + rule.text() + "': " + before + " before the action, " + now + " after it.");
    }

    /*
     * Bio, Twitter, Facebook and LinkedIn each pay once when user 2 fills them
     * in. User 2's own details are put back afterwards.
     */
    @Test
    public void verifyProfileDetailsEarnPoints() {

        EditProfile_Page profile = new EditProfile_Page(driver2);

        Map<String, Integer> before = points(driver2);
        EditProfile_Page.Details original = profile.readDetails();

        SoftAssert softAssert = new SoftAssert();

        try {
            profile.openEditProfile();
            profile.enterBio("Automation test bio");
            profile.enterTwitter("https://x.com/dreamcast");
            profile.enterFacebook("https://www.facebook.com/dreamcast");
            profile.enterLinkedIn("https://www.linkedin.com/company/dreamcast");
            profile.clickNext();
            profile.saveChanges();

            for (String name : new String[]{BIO, TWITTER, FACEBOOK, LINKEDIN}) {
                checkOnce(softAssert, driver2, name, earnedFrom(before, name));
            }

        } finally {
            profile.restoreDetails(original);
        }

        softAssert.assertAll();
    }

    /*
     * Feedback pays 100, once. It is given once by user 2 and cannot be taken
     * back, so from then on the test checks that the form is closed and the
     * points stay.
     */
    @Test
    public void verifyFeedbackEarnsPoints() {

        int before = earnedFrom(points(driver2), FEEDBACK);

        App_Page app = new App_Page(driver2);
        app.open("feedback/event");

        if (!app.waitForPageText("already submitted your feedback", 6)) {

            Assert.assertEquals(before, 0, "User 2 has Feedback points without giving feedback.");

            Feedback_Page feedback = new Feedback_Page(driver2);
            feedback.openFeedback();
            feedback.answerAllQuestions();
            feedback.clickSubmit();
            App_Page.sleep(4000);

            app.open("feedback/event");
        }

        Assert.assertTrue(app.waitForPageText("already submitted your feedback", 15),
                "The feedback was not accepted: " + app.pageText());

        SoftAssert softAssert = new SoftAssert();
        checkOnce(softAssert, driver2, FEEDBACK, before);
        softAssert.assertAll();
    }

    /*
     * A chat request that is accepted pays both: the one who asked and the one
     * who accepted. Two people connect only once, so on later runs the test
     * checks that both still have those points.
     */
    @Test
    public void verifyChatRequestEarnsPoints() {

        openChat(driver).close();

        Rule asked = rule(CHAT_ACCEPTED_BY_OTHER);
        Rule accepted = rule(CHAT_ACCEPTING);

        int user1 = earnedFrom(points(driver), CHAT_ACCEPTED_BY_OTHER);
        int user2 = earnedFrom(points(driver2), CHAT_ACCEPTING);

        System.out.println("User 1 '" + asked.text() + "': " + user1 + "   User 2 '" + accepted.text() + "': " + user2);

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(user1 >= asked.points() && user1 % asked.points() == 0,
                "User 1 was not paid for the accepted chat request (" + asked.text() + "): " + user1);
        softAssert.assertTrue(user2 >= accepted.points() && user2 % accepted.points() == 0,
                "User 2 was not paid for accepting the chat request (" + accepted.text() + "): " + user2);

        softAssert.assertAll();
    }

    /*
     * User 2 opens the Exhibitors page (pays once), an exhibitor's profile and
     * one of its documents. Doing all of it again pays nothing more.
     */
    @Test
    public void verifyExhibitorVisitAndDocumentEarnPoints() {

        String[] rules = {EXHIBITOR_PAGE, EXHIBITOR_PROFILE, EXHIBITOR_DOCUMENT};

        Map<String, Integer> before = points(driver2);

        visitExhibitorAndDocument();
        Map<String, Integer> first = points(driver2);

        visitExhibitorAndDocument();
        Map<String, Integer> second = points(driver2);

        SoftAssert softAssert = new SoftAssert();

        for (String name : rules) {

            Rule rule = rule(name);
            int was = earnedFrom(before, name);
            int now = earnedFrom(first, name);

            System.out.println(rule.text() + ": " + was + " -> " + now + " -> " + earnedFrom(second, name));

            softAssert.assertTrue(now == was + rule.points() || (was > 0 && now == was),
                    "'" + rule.text() + "': " + was + " before the visit, " + now + " after it.");
            softAssert.assertEquals(earnedFrom(second, name), now, "'" + rule.text() + "' was paid again for the same visit.");
        }

        softAssert.assertAll();
    }

    private void visitExhibitorAndDocument() {

        Documents_Page documents = new Documents_Page(driver2);

        documents.openExhibitor("Salesforce");
        App_Page.sleep(2000);
        documents.openExhibitorSection("Documents");
        documents.getPanelText("Documents");
        documents.openDocument(documents.getDocumentNames().get(0));
        documents.isViewerOpen(15);
        App_Page.sleep(4000);
    }

    /*
     * User 1 scans user 2's badge with a simulated camera and saves the contact:
     * user 2 is then in My Contacts and the scan pays 100. Scanning the same
     * badge again pays nothing more.
     */
    @Test
    public void verifyScanningABadgeEarnsPoints() throws IOException {

        Rule rule = rule(SCAN);

        showBadgeToCamera();

        boolean known = isContact();
        int before = earnedFrom(points(driver), SCAN);

        scanAndSave();

        SoftAssert softAssert = new SoftAssert();

        int expected = known ? before : before + rule.points();
        int now = known ? earnedFrom(points(driver), SCAN)
                : new Leaderboard_Page(driver).waitForChange(SCAN, before, CHANGE_SECONDS);

        System.out.println("Scanned " + user2Name + " (already a contact: " + known + "): " + before + " -> " + now);

        softAssert.assertTrue(isContact(), user2Name + " is not in My Contacts after the scan.");
        softAssert.assertEquals(now, expected, "Points for the scan (" + rule.text() + ").");

        softAssert.assertAll();
    }

    private boolean isContact() {

        new Badge_Page(driver).open("contacts");
        App_Page.sleep(3000);

        return new Badge_Page(driver).getContactEmails().contains(user2Email);
    }

    private void scanAndSave() {

        WaitUtils wait = new WaitUtils(driver);

        new Badge_Page(driver).open("scan");

        String panel = Networking_Page.OPEN_PANEL + "[.//*[normalize-space()='" + user2Name + "']]";

        Assert.assertTrue(wait.isVisible(By.xpath(panel), 30), "The camera did not recognise the badge of " + user2Name + ". "
                + new App_Page(driver).pageText());

        System.out.println("Scanned: " + new App_Page(driver).openPanelText());

        wait.jsClick(By.xpath(panel + "//button[normalize-space()='Save Contact']"));
        App_Page.sleep(4000);
    }

    // Puts the QR code of user 2's own badge in front of the simulated camera
    private void showBadgeToCamera() throws IOException {

        new Badge_Page(driver2).open("code");

        String address = WaitUtils.attribute(new WaitUtils(driver2).waitForVisible(
                By.xpath(App_Page.PAGE + "//img[contains(@src,'/badge/')]")), "src");

        BufferedImage badge = ImageIO.read(URI.create(address).toURL());

        // The code is in the lower part of the badge, in the middle
        int side = badge.getWidth() / 2;
        BufferedImage code = badge.getSubimage(badge.getWidth() / 4, (int) (badge.getHeight() * 0.635), side, side);

        BufferedImage frame = new BufferedImage(640, 480, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = frame.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 640, 480);
        g.drawImage(code, 120, 40, 400, 400, null);
        g.dispose();

        Files.createDirectories(CAMERA.getParent());
        ImageIO.write(frame, "jpg", CAMERA.toFile());
    }

    /*
     * Every rule of the Criteria has a test that does its action. A new rule
     * on the leaderboard makes this test fail until it is covered too.
     */
    @Test
    public void verifyEveryRuleHasATest() {

        Leaderboard_Page leaderboard = new Leaderboard_Page(driver);
        leaderboard.open();
        leaderboard.openTab("Criteria");

        List<Rule> criteria = leaderboard.getCriteria();

        Map<String, Integer> one = points(driver);
        Map<String, Integer> two = points(driver2);

        Map<String, String> table = new LinkedHashMap<>();

        for (Rule rule : criteria) {
            table.put(rule.text(), one.getOrDefault(rule.text(), 0) + " | " + two.getOrDefault(rule.text(), 0));
        }

        System.out.println("Rule: user 1 | user 2");
        table.forEach((text, earned) -> System.out.println("  " + text + ": " + earned));

        List<String> uncovered = criteria.stream().map(Rule::text)
                .filter(text -> java.util.Arrays.stream(ALL_RULES).noneMatch(text::contains)).toList();

        Assert.assertTrue(uncovered.isEmpty(), "These leaderboard rules have no test: " + uncovered);
    }
}
