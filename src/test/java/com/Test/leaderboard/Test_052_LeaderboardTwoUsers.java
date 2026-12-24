package com.Test.leaderboard;

import static com.Page.Leaderboard_Page.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.TwoUserBase;
import com.Page.App_Page;
import com.Page.Chat_Panel;
import com.Page.EventFeed_Page;
import com.Page.Leaderboard_Page;
import com.Page.Leaderboard_Page.Rank;
import com.Page.Leaderboard_Page.Rule;
import com.Page.Meetings_Page;
import com.Page.Networking_Page;
import com.Utils.TestFiles;

/*
 * LEADERBOARD between two people: user 1 (left) and user 2 (right).
 *
 *   - a like and a comment from user 2 on user 1's post pay user 2,
 *     and user 1 is paid for the post
 *   - bookmarking another attendee pays 5 points, removing it takes them back
 *   - meeting rewards: the one who accepts and the one whose request
 *     was accepted are each paid (only when the organiser has set up slots)
 *   - chatting is not a chat request, so it pays no chat-request points
 *   - both users see the same totals for each other
 *
 * Follows the live-app rules: only the two test users interact, posts and
 * comments start with "[Automation test]" and everything is undone.
 */
public class Test_052_LeaderboardTwoUsers extends TwoUserBase {

    private static final int CHANGE_SECONDS = 25;
    private static final int NO_CHANGE_SECONDS = 10;

    private static String stamp() {

        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM HH:mm:ss"));
    }

    private List<Rule> criteria() {

        Leaderboard_Page leaderboard = new Leaderboard_Page(driver);

        leaderboard.open();
        leaderboard.openTab("Criteria");

        return leaderboard.getCriteria();
    }

    private static int afterOneMore(Rule rule, int before) {

        int next = before + rule.perAction();

        return rule.limit() == 0 ? next : Math.min(next, Math.max(before, rule.maxPoints()));
    }

    private static int earned(WebDriver browser, String rule) {

        return earnedFrom(new Leaderboard_Page(browser).getMyPoints(), rule);
    }

    // Waits for the change when one is expected; otherwise watches that none comes
    private static int readAfter(WebDriver browser, String rule, int before, int expected) {

        if (expected != before) {
            return new Leaderboard_Page(browser).waitForChange(rule, before, CHANGE_SECONDS);
        }

        App_Page.sleep(NO_CHANGE_SECONDS * 1000L);

        return earned(browser, rule);
    }

    // ============================================================
    // EVENT WALL
    // ============================================================

    /*
     * Positive: user 1 publishes a post (+25 for user 1). User 2 likes it
     * (+10 for user 2) and comments on it (+10 for user 2). User 2's
     * ranking shows user 1's new total.
     *
     * Negative: user 2 taking the like away and deleting the comment
     * takes user 2's points back; deleting the post takes user 1's back.
     */
    @Test
    public void verifyLikeAndCommentFromAnotherUserEarnPoints() {

        List<Rule> criteria = criteria();

        Rule postRule = find(criteria, POST);
        Rule likeRule = find(criteria, LIKE);
        Rule commentRule = find(criteria, COMMENT);

        int user1Posts = earned(driver, POST);
        int user2Likes = earned(driver2, LIKE);
        int user2Comments = earned(driver2, COMMENT);

        EventFeed_Page feed1 = new EventFeed_Page(driver);
        EventFeed_Page feed2 = new EventFeed_Page(driver2);

        String post = "[Automation test] " + TestFiles.SALESFORCE_POSTS[1] + " #Leaderboard " + stamp();
        String comment = "[Automation test] " + TestFiles.SALESFORCE_COMMENTS[2];

        SoftAssert softAssert = new SoftAssert();

        feed1.openFeed();

        Assert.assertTrue(feed1.publishPost(post).contains("Posted Successfully"), "User 1's post was not published.");

        try {
            // ---------- user 1 is paid for the post ----------
            int postExpected = afterOneMore(postRule, user1Posts);

            softAssert.assertEquals(readAfter(driver, POST, user1Posts, postExpected), postExpected,
                    "User 1's points for the post.");

            // ---------- user 2 sees user 1's new total ----------
            int user1Total = new Leaderboard_Page(driver).getMyTotal();

            checkSeenTotal(driver2, user1Name, user1Total, softAssert);

            // ---------- user 2 likes ----------
            feed2.openFeed();
            feed2.react(post, "Like");

            int likeExpected = afterOneMore(likeRule, user2Likes);
            int likes = readAfter(driver2, LIKE, user2Likes, likeExpected);

            System.out.println("User 2 like: " + user2Likes + " -> " + likes + " (expected " + likeExpected + ")");

            softAssert.assertEquals(likes, likeExpected, "User 2's points for liking user 1's post.");

            // ---------- user 2 comments ----------
            feed2.openFeed();
            feed2.openCommentsOf(post);
            feed2.sendComment(comment);

            softAssert.assertTrue(feed2.isCommentShown(user2Name, comment, 15), "User 2's comment is not shown.");

            int commentExpected = afterOneMore(commentRule, user2Comments);
            int comments = readAfter(driver2, COMMENT, user2Comments, commentExpected);

            System.out.println("User 2 comment: " + user2Comments + " -> " + comments + " (expected " + commentExpected + ")");

            softAssert.assertEquals(comments, commentExpected, "User 2's points for commenting on user 1's post.");

            // ---------- user 2 undoes both ----------
            feed2.openFeed();
            feed2.openCommentsOf(post);
            feed2.deleteComment(user2Name, comment, true);

            feed2.openFeed();
            feed2.react(post, "Like");

            softAssert.assertEquals(readAfter(driver2, LIKE, likes, user2Likes), user2Likes,
                    "User 2's like points did not go back after taking the like away.");
            softAssert.assertEquals(earned(driver2, COMMENT), user2Comments,
                    "User 2's comment points did not go back after deleting the comment.");

        } finally {
            feed1.openFeed();
            feed1.deletePost(post, true);
        }

        softAssert.assertEquals(readAfter(driver, POST, afterOneMore(postRule, user1Posts), user1Posts), user1Posts,
                "User 1's post points did not go back after deleting the post.");

        softAssert.assertAll();
    }

    // ============================================================
    // ATTENDEE BOOKMARK
    // ============================================================

    /*
     * Positive: user 1 bookmarks user 2 in Networking: +5 for user 1
     * (up to 10 attendees). Negative: user 2 is not paid for being
     * bookmarked, and removing the bookmark takes user 1's points back.
     */
    @Test
    public void verifyAttendeeBookmarkEarnsPoints() {

        Rule rule = find(criteria(), BOOKMARK_ATTENDEE);

        Networking_Page net1 = new Networking_Page(driver);
        App_Page app1 = new App_Page(driver);

        net1.open();
        net1.openProfile(user2Name);

        boolean wasBookmarked = app1.isPanelBookmarked();

        if (wasBookmarked) {
            app1.clickPanelBookmark();   // start from "not bookmarked"
            App_Page.sleep(2000);
        }

        int before = earned(driver, BOOKMARK_ATTENDEE);
        int user2Before = earned(driver2, BOOKMARK_ATTENDEE);
        int expected = afterOneMore(rule, before);

        SoftAssert softAssert = new SoftAssert();

        try {
            net1.open();
            net1.openProfile(user2Name);
            app1.clickPanelBookmark();
            App_Page.sleep(2000);

            softAssert.assertTrue(app1.isPanelBookmarked(), user2Name + " was not bookmarked.");

            int after = readAfter(driver, BOOKMARK_ATTENDEE, before, expected);

            System.out.println("User 1 bookmarked " + user2Name + ": " + before + " -> " + after + " (expected " + expected + ")");

            softAssert.assertEquals(after, expected, "User 1's points for bookmarking " + user2Name + " (" + rule.text() + ").");

            softAssert.assertEquals(earned(driver2, BOOKMARK_ATTENDEE), user2Before,
                    "User 2 was paid for being bookmarked by someone else.");

        } finally {
            net1.open();
            net1.openProfile(user2Name);

            if (app1.isPanelBookmarked() != wasBookmarked) {
                app1.clickPanelBookmark();
                App_Page.sleep(2000);
            }
        }

        if (!wasBookmarked) {
            softAssert.assertEquals(readAfter(driver, BOOKMARK_ATTENDEE, expected, before), before,
                    "Removing the bookmark did not take user 1's points back.");
        }

        softAssert.assertAll();
    }

    // ============================================================
    // TOTALS SEEN BY OTHERS
    // ============================================================

    /*
     * Positive: each user's total, as they see it on their "You" row, is
     * the total the other user sees for them in the ranking.
     */
    @Test
    public void verifyBothUsersSeeTheSameTotals() {

        int user1Total = new Leaderboard_Page(driver).getMyTotal();
        int user2Total = new Leaderboard_Page(driver2).getMyTotal();

        System.out.println(user1Name + ": " + user1Total + ", " + user2Name + ": " + user2Total);

        SoftAssert softAssert = new SoftAssert();

        checkSeenTotal(driver2, user1Name, user1Total, softAssert);
        checkSeenTotal(driver, user2Name, user2Total, softAssert);

        softAssert.assertAll();
    }

    // The viewer's ranking shows this person with this total (if they are in it)
    private void checkSeenTotal(WebDriver viewer, String name, int total, SoftAssert softAssert) {

        Leaderboard_Page board = new Leaderboard_Page(viewer);

        board.open();

        List<Rank> ranking = board.getRanking();

        List<Rank> rows = ranking.stream().filter(r -> r.name().equalsIgnoreCase(name)).toList();

        if (rows.isEmpty()) {

            int last = ranking.isEmpty() ? 0 : ranking.get(ranking.size() - 1).points();

            softAssert.assertTrue(total <= last, name + " (" + total + " points) is missing from the ranking,"
                    + " though the last row has only " + last + ".");
            return;
        }

        softAssert.assertTrue(rows.stream().anyMatch(r -> r.points() == total),
                "Others see " + name + " with " + rows + ", but " + name + "'s own total is " + total + ".");
    }

    // ============================================================
    // MEETINGS
    // ============================================================

    /*
     * Positive: user 1 requests a meeting and user 2 accepts it. User 2 is
     * paid 20 for accepting, user 1 is paid 20 because the request was
     * accepted (each up to 5). The meeting is cancelled at the end.
     *
     * Runs only when the organiser has set up meeting slots.
     */
    @Test
    public void verifyMeetingAcceptRewards() {

        List<Rule> criteria = criteria();

        Rule accepting = find(criteria, MEETING_ACCEPTING);
        Rule accepted = find(criteria, MEETING_ACCEPTED_BY_OTHER);

        Meetings_Page meetings1 = new Meetings_Page(driver);
        Meetings_Page meetings2 = new Meetings_Page(driver2);

        meetings1.clearMeetingsWith(user2Name);

        Networking_Page networking = new Networking_Page(driver);

        networking.openScheduleMeetingWith(user2Name);

        if (meetings1.getSlots().isEmpty()) {
            throw new SkipException("No meeting slots are set up between the test users, so the meeting rewards cannot be earned.");
        }

        Map<String, Integer> user1Before = new Leaderboard_Page(driver).getMyPoints();
        Map<String, Integer> user2Before = new Leaderboard_Page(driver2).getMyPoints();

        networking.open();
        networking.openScheduleMeetingWith(user2Name);
        meetings1.requestFirstSlot("[Automation test] Salesforce Data Cloud demo - " + stamp());

        SoftAssert softAssert = new SoftAssert();

        try {
            meetings2.open("invites");
            meetings2.chooseFilter("Invitation Received");
            meetings2.clickOnMeetingWith(user1Name, "Accept");

            int user1Expected = afterOneMore(accepted, earnedFrom(user1Before, MEETING_ACCEPTED_BY_OTHER));
            int user2Expected = afterOneMore(accepting, earnedFrom(user2Before, MEETING_ACCEPTING));

            int user1Now = readAfter(driver, MEETING_ACCEPTED_BY_OTHER, earnedFrom(user1Before, MEETING_ACCEPTED_BY_OTHER), user1Expected);
            int user2Now = readAfter(driver2, MEETING_ACCEPTING, earnedFrom(user2Before, MEETING_ACCEPTING), user2Expected);

            String all = " | user 1 before " + meetingPoints(user1Before) + ", now " + meetingPoints(new Leaderboard_Page(driver).getMyPoints())
                    + " | user 2 before " + meetingPoints(user2Before) + ", now " + meetingPoints(new Leaderboard_Page(driver2).getMyPoints());

            System.out.println("Meeting rewards (accepting / accepted by the other)" + all);

            softAssert.assertEquals(user1Now, user1Expected,
                    "User 1's points when user 2 accepted the meeting (" + accepted.text() + ")." + all);
            softAssert.assertEquals(user2Now, user2Expected,
                    "User 2's points for accepting the meeting (" + accepting.text() + ")." + all);

        } finally {
            meetings1.clearMeetingsWith(user2Name);
        }

        softAssert.assertAll();
    }

    private static String meetingPoints(Map<String, Integer> points) {

        return earnedFrom(points, MEETING_ACCEPTING) + " / " + earnedFrom(points, MEETING_ACCEPTED_BY_OTHER);
    }

    // ============================================================
    // CHAT
    // ============================================================

    /*
     * Negative: once two people are connected, sending a message is not a
     * chat request: neither user may be paid the chat-request rewards for it.
     */
    @Test
    public void verifyChatMessageEarnsNoChatRequestPoints() {

        // Connected before the points are read: a first request does earn points
        openChat(driver).close();

        Map<String, Integer> user1Before = new Leaderboard_Page(driver).getMyPoints();
        Map<String, Integer> user2Before = new Leaderboard_Page(driver2).getMyPoints();

        Chat_Panel chat = openChat(driver);

        String message = "[Automation test] Leaderboard check, Salesforce Einstein Copilot - " + stamp();

        chat.sendMessage(message);

        Assert.assertTrue(chat.isMessageShown(message, 15), "The chat message was not sent.");

        App_Page.sleep(NO_CHANGE_SECONDS * 1000L);

        Map<String, Integer> user1After = new Leaderboard_Page(driver).getMyPoints();
        Map<String, Integer> user2After = new Leaderboard_Page(driver2).getMyPoints();

        SoftAssert softAssert = new SoftAssert();

        for (String rule : new String[]{CHAT_ACCEPTED_BY_OTHER, CHAT_ACCEPTING}) {

            softAssert.assertEquals(earnedFrom(user1After, rule), earnedFrom(user1Before, rule),
                    "User 1's '" + rule + "' points changed after only sending a chat message.");
            softAssert.assertEquals(earnedFrom(user2After, rule), earnedFrom(user2Before, rule),
                    "User 2's '" + rule + "' points changed after only receiving a chat message.");
        }

        softAssert.assertAll();
    }
}
