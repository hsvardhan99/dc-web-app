package com.Test.eventwall;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.TwoUserBase;
import com.Page.EventFeed_Page;
import com.Utils.TestFiles;

/*
 * Event Wall between two people: a real post, reactions and comments.
 *
 * Everyone at the event can see the wall, so (as agreed for this suite):
 *   - every post and comment starts with "[Automation test]" and talks
 *     about Salesforce
 *   - the tests only react to and comment on their own post
 *   - at the end the comments, reactions and the post are deleted,
 *     even when a check fails
 */
public class Test_025_EventWallTwoUsers extends TwoUserBase {

    private static String stamp() {

        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM HH:mm:ss"));
    }

    /*
     * User 1 posts with a photo. Both users react and comment. Each user
     * sees the right menu options. Then everything is removed again.
     */
    @Test
    public void verifyPostReactionsAndCommentsBetweenTwoUsers() {

        EventFeed_Page feed1 = new EventFeed_Page(driver);
        EventFeed_Page feed2 = new EventFeed_Page(driver2);

        String post = "[Automation test] " + TestFiles.SALESFORCE_POSTS[0] + " #Salesforce " + stamp();
        String comment1 = "[Automation test] " + TestFiles.SALESFORCE_COMMENTS[0];
        String comment2 = "[Automation test] " + TestFiles.SALESFORCE_COMMENTS[1];

        Path photo = TestFiles.salesforceImage("salesforce-agentforce", "Agentforce for Sales Cloud");

        SoftAssert softAssert = new SoftAssert();

        feed1.openFeed();

        String toast = feed1.publishPost(post, photo);

        try {

            // ---------- the post ----------
            softAssert.assertTrue(toast.contains("Posted Successfully"), "No success message after publishing. Got: " + toast);

            feed1.openFeed();

            Assert.assertTrue(feed1.isPostShown(post, 20), "User 1 does not see the post they published.");

            softAssert.assertEquals(feed1.getAuthorOf(post), user1Name, "Wrong author on the post.");
            softAssert.assertEquals(feed1.getPhotoCountOf(post), 1, "The photo is not shown on the post.");

            List<String> ownMenu = feed1.getMenuOptionsOf(post);

            softAssert.assertTrue(ownMenu.contains("Delete Post"), "Own post has no Delete Post: " + ownMenu);
            softAssert.assertFalse(ownMenu.contains("Report Post"), "Own post can be reported: " + ownMenu);

            feed2.openFeed();

            Assert.assertTrue(feed2.isPostShown(post, 20), "User 2 does not see user 1's post.");

            List<String> otherMenu = feed2.getMenuOptionsOf(post);

            softAssert.assertTrue(otherMenu.contains("Report Post"), "Someone else's post has no Report Post: " + otherMenu);
            softAssert.assertFalse(otherMenu.contains("Delete Post"), "User 2 can delete user 1's post: " + otherMenu);

            // ---------- reactions ----------
            softAssert.assertEquals(feed1.getReactionCount(post), 0, "A new post already has reactions.");

            feed1.react(post, "Love");

            softAssert.assertEquals(feed1.getReactionLabel(post), "Love", "User 1's reaction is not shown on the button.");
            softAssert.assertEquals(feed1.getReactionCount(post), 1, "Reaction count after user 1 reacted.");

            feed2.openFeed();
            feed2.react(post, "Wow");

            // The button names Wow "Surprise" today (see Test_026), so accept either here
            String wow = feed2.getReactionLabel(post);

            softAssert.assertTrue(wow.equals("Wow") || wow.equals("Surprise"), "User 2's reaction is not shown on the button: " + wow);

            feed1.openFeed();

            softAssert.assertEquals(feed1.getReactionCount(post), 2, "Reaction count after both users reacted.");
            softAssert.assertEquals(feed1.getReactionLabel(post), "Love", "User 1's own reaction changed after reload.");

            String reactions = feed1.openReactionsList(post);

            softAssert.assertTrue(reactions.contains("All(2)"), "Reactions list does not say All(2): " + reactions);
            softAssert.assertTrue(reactions.contains(user1Name) && reactions.contains(user2Name),
                    "Reactions list does not name both users: " + reactions);

            // ---------- comments ----------
            feed1.openFeed();
            feed1.openCommentsOf(post);
            feed1.sendComment(comment1);

            softAssert.assertTrue(feed1.isCommentShown(user1Name, comment1, 15), "User 1's comment is not shown.");

            feed2.openFeed();
            feed2.openCommentsOf(post);

            softAssert.assertTrue(feed2.isCommentShown(user1Name, comment1, 15), "User 2 does not see user 1's comment.");

            feed2.sendComment(comment2);

            softAssert.assertTrue(feed2.isCommentShown(user2Name, comment2, 15), "User 2's comment is not shown.");
            softAssert.assertEquals(feed2.getCommentPanelTitle(), "Total 2 Comments", "Comment total in the panel.");

            softAssert.assertTrue(feed2.getCommentMenuOptions(user1Name, comment1).contains("Report"),
                    "User 2 cannot report user 1's comment.");
            softAssert.assertFalse(feed2.getCommentMenuOptions(user1Name, comment1).contains("Delete"),
                    "User 2 can delete user 1's comment.");
            softAssert.assertTrue(feed2.getCommentMenuOptions(user2Name, comment2).contains("Delete"),
                    "User 2 cannot delete their own comment.");

            feed1.openFeed();

            softAssert.assertEquals(feed1.getCommentCount(post), 2, "Comment count under the post.");

            // ---------- undo: reactions ----------
            feed2.openFeed();
            feed2.react(post, "Wow"); // the same reaction again takes it away

            softAssert.assertEquals(feed2.getReactionLabel(post), "Like", "User 2's reaction was not taken away.");

            feed1.openFeed();
            feed1.react(post, "Love");

            feed1.openFeed();

            softAssert.assertEquals(feed1.getReactionCount(post), 0, "Reactions are left after both users took them away.");

            // ---------- undo: comments (Cancel first, then Confirm) ----------
            feed2.openFeed();
            feed2.openCommentsOf(post);

            String dialog = feed2.deleteComment(user2Name, comment2, false);

            softAssert.assertTrue(dialog.contains("Are you sure you want to delete this comment"),
                    "Unexpected delete-comment dialog: " + dialog);
            softAssert.assertTrue(feed2.isCommentShown(user2Name, comment2, 5), "Cancel still deleted the comment.");

            feed2.deleteComment(user2Name, comment2, true);

            feed1.openFeed();
            feed1.openCommentsOf(post);

            softAssert.assertFalse(feed1.isCommentShown(user2Name, comment2, 3), "User 2's deleted comment is still shown.");

            feed1.deleteComment(user1Name, comment1, true);

            feed1.openFeed();

            softAssert.assertEquals(feed1.getCommentCount(post), 0, "Comments are left after both were deleted.");

        } finally {

            // ---------- undo: the post (always) ----------
            try {
                deletePostIfShown(feed1, post, softAssert);
            } finally {
                // Also removes test posts left by an earlier run that stopped half-way
                feed1.deleteOwnTestPosts();
            }
        }

        softAssert.assertTrue(feed2.isPostGone(post), "User 2 still sees the deleted post.");

        softAssert.assertAll();
    }

    private void deletePostIfShown(EventFeed_Page feed, String post, SoftAssert softAssert) {

        feed.openFeed();

        if (!feed.isPostShown(post, 10)) {
            return;
        }

        String cancel = feed.deletePost(post, false);

        softAssert.assertTrue(cancel.contains("Are you sure you want to delete this post"), "Unexpected delete-post dialog: " + cancel);
        softAssert.assertTrue(feed.isPostShown(post, 5), "Cancel still deleted the post.");

        feed.deletePost(post, true);

        String toast = feed.getToast(10);

        softAssert.assertTrue(toast.contains("post has been deleted"), "No message after deleting the post. Got: " + toast);

        softAssert.assertTrue(feed.isPostGone(post), "User 1 still sees the deleted post.");
    }
}
