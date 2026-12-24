package com.Test.organiser;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Page.Chats_Page;
import com.Page.EventFeed_Page;
import com.Page.Leaderboard_Page;
import com.Page.Meetings_Page;
import com.Page.Networking_Page;
import com.Page.organiser.OrganiserReports_Page.Contact;
import com.Page.organiser.OrganiserSetup_Page.Person;
import com.Page.organiser.OrganiserSetup_Page.SlotPlan;
import com.Page.organiser.Organiser_Page;
import com.Utils.ConfigReader;

/*
 * What a user does in the web app arrives in the organiser panel: points,
 * meetings and posts. The tests act only in the web app, between the two test
 * users, and take everything back; in the panel they only read.
 */
public class Test_062_OrganiserReports extends OrganiserBase {

    private String metPerson;
    private EventFeed_Page feed;

    // Leaves no meeting and no post behind, also after a failure
    @AfterMethod(alwaysRun = true)
    public void takeBack() {

        if (metPerson != null && driver != null) {
            new Meetings_Page(driver).clearMeetingsWith(metPerson);
        }

        if (feed != null && driver != null) {
            feed.deleteOwnTestPosts();
        }

        metPerson = null;
        feed = null;
    }

    private static String stamp() {

        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM HH:mm:ss"));
    }

    @Test
    public void verifyLeaderboardMatches() {

        Leaderboard_Page leaderboard = new Leaderboard_Page(driver);

        int total = leaderboard.getMyTotal();
        List<Leaderboard_Page.Rank> top = leaderboard.getRanking().stream().limit(3).toList();

        Map<String, String> row = reports.ranking(userEmail);
        List<Map<String, String>> ranking = reports.rows();

        Assert.assertNotNull(row, "The user is not in the organiser's ranking.");
        System.out.println("Points: web app " + total + ", organiser panel " + row.get("Points"));

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertEquals(row.get("Points"), String.valueOf(total), "The user's points.");

        for (int i = 0; i < top.size(); i++) {
            softAssert.assertEquals(ranking.get(i).get("Points"), String.valueOf(top.get(i).points()), "Points of place " + (i + 1) + ".");
            softAssert.assertEquals(ranking.get(i).get("Name").replaceAll("\\s+", " "), top.get(i).name(), "Name on place " + (i + 1) + ".");
        }

        softAssert.assertAll();
    }

    // A request is Pending in the panel, on a day and time the organiser has opened; after Revoke it is Declined
    @Test
    public void verifyMeetingArrivesInThePanel() {

        String otherEmail = ConfigReader.getProperty("username2");
        Person other = setup.attendee(otherEmail);

        Assert.assertNotNull(other, "User 2 is not in the organiser's list of attendees.");

        List<SlotPlan> plans = setup.meetingSlots();

        if (plans.stream().noneMatch(plan -> !plan.day().isBefore(LocalDate.now()))) {
            throw new SkipException("The organiser has set up no meeting slots from today on.");
        }

        Networking_Page.rememberJobTitle(other.name(), other.jobTitle());

        Meetings_Page meetings = new Meetings_Page(driver);
        meetings.clearMeetingsWith(other.name());

        Networking_Page networking = new Networking_Page(driver);
        networking.open();
        networking.openScheduleMeetingWith(other.name());

        metPerson = other.name();
        String time = meetings.requestFirstSlot("[Automation test] Organiser check - " + stamp());

        SoftAssert softAssert = new SoftAssert();

        Contact asked = reports.waitForMeeting(userEmail, otherEmail, "Pending");
        System.out.println("Asked at " + time + ". Panel: " + asked);

        Assert.assertNotNull(asked, "The meeting is not in the organiser panel.");
        softAssert.assertEquals(asked.status(), "Pending", "Status after the request.");
        softAssert.assertTrue(asked.when().replaceAll("\\| 0", "| ").endsWith("| " + time), "Time in the panel: " + asked.when() + ", chosen: " + time);
        softAssert.assertTrue(plans.stream().anyMatch(plan -> asked.when().startsWith(plan.day().getDayOfMonth() + "")
                        && asked.when().contains(plan.day().format(DateTimeFormatter.ofPattern("MMM, yyyy")))),
                "The meeting is on a day without slots: " + asked.when() + " " + plans);

        meetings.clearMeetingsWith(other.name());

        Contact revoked = reports.waitForMeeting(userEmail, otherEmail, "Declined");
        System.out.println("After Revoke. Panel: " + revoked);

        softAssert.assertEquals(revoked.status(), "Declined", "Status after Revoke.");
        softAssert.assertEquals(revoked.created(), asked.created(), "The panel shows another meeting.");

        softAssert.assertAll();
    }

    // A new post is counted in the panel, and gone from it after the user deleted it
    @Test
    public void verifyPostArrivesInThePanel() {

        long before = reports.postsOf(userEmail);

        feed = new EventFeed_Page(driver);
        feed.openFeed();

        String text = "[Automation test] Organiser check - " + stamp();
        feed.publishPost(text);

        SoftAssert softAssert = new SoftAssert();

        long with = reports.postsOf(userEmail);
        softAssert.assertEquals(with, before + 1, "Posts of the user in the panel after posting.");

        feed.openFeed();
        feed.deletePost(text, true);

        long after = reports.postsOf(userEmail);
        System.out.println("Posts of the user in the panel: " + before + " -> " + with + " -> " + after);

        softAssert.assertEquals(after, before, "Posts of the user in the panel after deleting.");

        softAssert.assertAll();
    }

    // The chat request between the two test users has the same state on both sides
    @Test
    public void verifyChatConnectionIsListed() {

        String otherEmail = ConfigReader.getProperty("username2");

        Contact sent = reports.newestChatRequest(userEmail, otherEmail);
        Contact connection = sent != null ? sent : reports.newestChatRequest(otherEmail, userEmail);

        Person other = setup.attendee(otherEmail);
        Assert.assertNotNull(other, "User 2 is not in the organiser's list of attendees.");

        Chats_Page chats = new Chats_Page(driver);
        chats.open();

        boolean inApp = chats.getNames().contains(Organiser_Page.firstLine(other.name()));

        System.out.println("Chat with " + other.name() + ": web app " + inApp + ", panel " + connection);

        Assert.assertEquals(connection != null && connection.status().equals("Accepted"), inApp,
                "The web app and the panel do not agree about the chat connection: " + connection);
    }
}
