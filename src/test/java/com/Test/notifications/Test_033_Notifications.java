package com.Test.notifications;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.TwoUserBase;
import com.Page.App_Page;
import com.Page.Chat_Panel;
import com.Page.EventFeed_Page;
import com.Page.Networking_Page;
import com.Utils.TestFiles;

/*
 * Notifications and the two header icons (chat and bell), checked with
 * two people: what one user does should reach the other.
 *
 * Wall posts and chat messages follow the suite's rules: they start with
 * "[Automation test]", are only between the two test users, and the post
 * is deleted at the end.
 */
public class Test_033_Notifications extends TwoUserBase {

    private static String stamp() {

        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM HH:mm:ss"));
    }

    // ============================================================
    // PAGE
    // ============================================================

    // The bell opens Notifications; General and Personal tabs; the Personal
    // filter and "Mark all as read"
    @Test
    public void verifyNotificationsPage() {

        App_Page app = new App_Page(driver);

        SoftAssert softAssert = new SoftAssert();

        app.open("home");

        softAssert.assertNotNull(app.getHeaderLink("/notifications"), "The header has no bell (notifications) icon.");
        softAssert.assertNotNull(app.getHeaderLink("/chat/users"), "The header has no chat icon.");

        app.clickHeaderIcon("/notifications");

        softAssert.assertTrue(app.currentPath().contains("/notifications"),
                "The bell did not open Notifications: " + app.currentPath());

        String general = app.pageText();

        softAssert.assertTrue(general.contains("General") && general.contains("Personal"),
                "General / Personal tabs are missing: " + general);

        app.clickLink("Personal");

        softAssert.assertTrue(app.currentPath().endsWith("/notifications/personal"),
                "Personal tab did not open: " + app.currentPath());

        softAssert.assertTrue(app.pageText().contains("Mark all as read"), "Personal has no 'Mark all as read'.");

        softAssert.assertEquals(app.getNotificationFilter(), "All Messages", "Default filter of Personal.");

        List<String> choices = app.getNotificationFilterChoices();

        softAssert.assertEquals(choices, List.of("All Messages", "Unread Messages"), "Filter choices of Personal.");

        app.chooseNotificationFilter("Unread Messages");

        softAssert.assertEquals(app.getNotificationFilter(), "Unread Messages", "The filter did not change.");

        app.chooseNotificationFilter("All Messages");

        app.clickLink("General");

        softAssert.assertTrue(app.currentPath().endsWith("/notifications/broadcast"),
                "General tab did not open: " + app.currentPath());

        softAssert.assertAll();
    }

    // "Mark all as read" leaves nothing under "Unread Messages" and clears the bell
    @Test
    public void verifyMarkAllAsRead() {

        App_Page app = new App_Page(driver);

        app.openNotifications("personal");

        app.clickText("Mark all as read");

        app.chooseNotificationFilter("Unread Messages");

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(app.pageText().contains("No Data Found"),
                "Unread Messages is not empty after 'Mark all as read': " + app.pageText());

        app.open("home");

        softAssert.assertEquals(app.getNotificationBadge(), 0, "The bell still shows a number after 'Mark all as read'.");

        softAssert.assertAll();
    }

    // ============================================================
    // CHAT ICON
    // ============================================================

    // User 1 sends a message: user 2's chat icon shows a number; reading the
    // chat clears it
    @Test
    public void verifyChatBadgeShowsAndClears() {

        App_Page app2 = new App_Page(driver2);

        // start from no unread messages for user 2
        new Networking_Page(driver2).openChatWith(user1Name).close();

        app2.open("home");

        int before = app2.getChatBadge();

        Chat_Panel chat1 = new Networking_Page(driver).openChatWith(user2Name);

        String message = "[Automation test] " + TestFiles.SALESFORCE_COMMENTS[2] + " - " + stamp();

        chat1.sendMessage(message);

        Assert.assertTrue(chat1.isMessageShown(message, 15), "User 1 does not see the message they sent.");

        int badge = app2.waitForChatBadge(before + 1, 45);

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(badge > before,
                "User 2's chat icon did not show the new message (before " + before + ", now " + badge + ").");

        // The unread chat should be listed on the Chats page too
        app2.clickHeaderIcon("/chat/users");

        softAssert.assertTrue(app2.pageText().contains(user1Name),
                "The chat icon shows an unread message, but the Chats page does not list " + user1Name
                        + ": " + app2.pageText());

        Chat_Panel chat2 = new Networking_Page(driver2).openChatWith(user1Name);

        softAssert.assertTrue(chat2.isMessageShown(message, 20), "User 2 did not get the message.");

        chat2.close();

        app2.open("home");
        App_Page.sleep(2000);

        softAssert.assertEquals(app2.getChatBadge(), 0, "The chat icon still shows a number after the chat was read.");

        softAssert.assertAll();
    }

    // ============================================================
    // NOTIFICATIONS BETWEEN USERS
    // ============================================================

    // User 2 reacts to and comments on user 1's post: user 1 gets a
    // Personal notification. The post is deleted at the end.
    @Test
    public void verifyReactionAndCommentNotifyThePostOwner() {

        EventFeed_Page feed1 = new EventFeed_Page(driver);
        EventFeed_Page feed2 = new EventFeed_Page(driver2);
        App_Page app1 = new App_Page(driver);

        String post = "[Automation test] " + TestFiles.SALESFORCE_POSTS[1] + " #Salesforce " + stamp();
        String comment = "[Automation test] " + TestFiles.SALESFORCE_COMMENTS[0];

        SoftAssert softAssert = new SoftAssert();

        feed1.openFeed();
        feed1.publishPost(post);

        try {
            feed2.openFeed();
            Assert.assertTrue(feed2.isPostShown(post, 20), "User 2 does not see user 1's post.");

            feed2.react(post, "Like");

            feed2.openFeed();
            feed2.openCommentsOf(post);
            feed2.sendComment(comment);

            Assert.assertTrue(feed2.isCommentShown(user2Name, comment, 15), "User 2's comment was not posted.");

            boolean notified = app1.waitForPersonalNotification(user2Name, 60);

            softAssert.assertTrue(notified,
                    "User 1 got no Personal notification within 60 s after " + user2Name
                            + " reacted to and commented on their post. Personal shows: " + app1.pageText());

            app1.open("home");

            System.out.println("Bell number for user 1: " + app1.getNotificationBadge());

        } finally {
            feed1.openFeed();
            if (feed1.isPostShown(post, 10)) {
                feed1.deletePost(post, true);
            }
            feed1.deleteOwnTestPosts();
        }

        softAssert.assertTrue(feed1.isPostGone(post), "The test post was not deleted.");

        softAssert.assertAll();
    }
}
