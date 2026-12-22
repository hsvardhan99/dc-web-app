package com.Test.eventwall;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.EventFeed_Page;
import com.Page.Login_Page;
import com.Utils.ConfigReader;
import com.Utils.TestFiles;

/*
 * Event Wall with one user: photos on a new post, every reaction, and
 * Share Post. Posts start with "[Automation test]", talk about Salesforce,
 * and are deleted at the end of each test.
 */
public class Test_026_EventWallPosts extends Base {

    private static String stamp() {

        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM HH:mm:ss"));
    }

    private EventFeed_Page openFeed() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        EventFeed_Page feed = new EventFeed_Page(driver);

        feed.openFeed();

        return feed;
    }

    private void deletePost(EventFeed_Page feed, String post) {

        feed.openFeed();

        try {
            if (feed.isPostShown(post, 10)) {
                feed.deletePost(post, true);
            }
        } finally {
            // Also removes test posts left by an earlier run that stopped half-way
            feed.deleteOwnTestPosts();
        }

        Assert.assertTrue(feed.isPostGone(post), "The test post could not be deleted: " + post);
    }

    /*
     * Photos in the new-post panel: the counter says "N/5 photos", a photo
     * can be removed again, and closing the panel publishes nothing.
     * Nothing is published by this test.
     */
    @Test
    public void verifyPhotosCanBeAddedAndRemovedBeforePublishing() {

        EventFeed_Page feed = openFeed();

        String newestBefore = feed.getNewestPostSignature();

        Path photo1 = TestFiles.salesforceImage("salesforce-data-cloud", "Data Cloud");
        Path photo2 = TestFiles.salesforceImage("salesforce-einstein", "Einstein Copilot");

        SoftAssert softAssert = new SoftAssert();

        feed.openNewPost();

        softAssert.assertEquals(feed.getAttachedPhotoCount(), 0, "A new post already has photos.");

        feed.attachPhotos(photo1, photo2);

        softAssert.assertEquals(feed.getAttachedPhotoCount(), 2, "Both photos should be shown before publishing.");
        softAssert.assertEquals(feed.getPhotoCountText(), "2/5 photos", "Photo counter.");

        feed.removeFirstAttachedPhoto();

        softAssert.assertEquals(feed.getAttachedPhotoCount(), 1, "Removing a photo did not take it away.");
        softAssert.assertEquals(feed.getPhotoCountText(), "1/5 photos", "Photo counter after removing one.");

        // Close without publishing
        feed.openFeed();

        softAssert.assertEquals(feed.getNewestPostSignature(), newestBefore, "Something was published.");

        softAssert.assertAll();
    }

    // No more than 5 photos can be added to one post. Nothing is published.
    @Test
    public void verifyNoMoreThanFivePhotos() {

        EventFeed_Page feed = openFeed();

        Path[] photos = new Path[6];

        for (int i = 0; i < photos.length; i++) {
            photos[i] = TestFiles.salesforceImage("salesforce-photo-" + (i + 1), "Salesforce photo " + (i + 1));
        }

        feed.openNewPost();

        try {
            feed.attachPhotos(photos);
        } catch (Exception e) {
            // the app may refuse the extra photo with an error: that is fine
        }

        int shown = feed.getAttachedPhotoCount();

        System.out.println("Photos shown after adding 6: " + shown + " (" + feed.getPhotoCountText() + ")");

        feed.openFeed(); // close without publishing

        Assert.assertTrue(shown <= 5, "More than 5 photos were accepted: " + shown);
    }

    /*
     * Each of the 5 reactions can be chosen. The button shows the chosen
     * one, there is still 1 reaction (changing it does not add another),
     * and choosing the same one again takes it away.
     */
    @Test
    public void verifyEveryReactionOnOwnPost() {

        EventFeed_Page feed = openFeed();

        String post = "[Automation test] " + TestFiles.SALESFORCE_POSTS[1] + " " + stamp();

        feed.publishPost(post);

        SoftAssert softAssert = new SoftAssert();

        try {

            feed.openFeed();

            Assert.assertTrue(feed.isPostShown(post, 20), "The test post was not published.");

            String shown = "";

            for (String reaction : EventFeed_Page.REACTIONS) {

                feed.react(post, reaction);

                shown = feed.getReactionLabel(post);

                // The button should name the reaction picked. Today Care shows
                // "Smile", Haha "Funny" and Wow "Surprise", so this fails.
                softAssert.assertEquals(shown, reaction, "Picked '" + reaction + "' but the button says '" + shown + "'.");
                softAssert.assertNotEquals(shown, "Like".equals(reaction) ? "" : "Like", "Choosing " + reaction + " did not register.");
                softAssert.assertEquals(feed.getReactionCount(post), 1, "Reaction count after choosing " + reaction);
            }

            String last = EventFeed_Page.REACTIONS[EventFeed_Page.REACTIONS.length - 1];

            feed.openFeed();

            softAssert.assertEquals(feed.getReactionLabel(post), shown, "The reaction was not kept after a reload.");

            feed.react(post, last);

            softAssert.assertEquals(feed.getReactionLabel(post), "Like", "Choosing the same reaction did not take it away.");

            feed.openFeed();

            softAssert.assertEquals(feed.getReactionCount(post), 0, "The reaction came back after a reload.");

        } finally {
            deletePost(feed, post);
        }

        softAssert.assertAll();
    }

    /*
     * A post with only text, and Share Post on it. Share uses the
     * browser's own share window; where the browser has none the app
     * must say so instead of doing nothing.
     */
    @Test
    public void verifyTextPostAndSharePost() {

        EventFeed_Page feed = openFeed();

        String post = "[Automation test] " + TestFiles.SALESFORCE_POSTS[3] + " " + stamp();

        String toast = feed.publishPost(post);

        SoftAssert softAssert = new SoftAssert();

        try {

            softAssert.assertTrue(toast.contains("Posted Successfully"), "No success message. Got: " + toast);

            feed.openFeed();

            Assert.assertTrue(feed.isPostShown(post, 20), "The text post was not published.");

            softAssert.assertEquals(feed.getPhotoCountOf(post), 0, "A text-only post shows a photo.");

            String share = feed.sharePost(post);

            System.out.println("Share Post says: " + (share.isEmpty() ? "(browser share window)" : share));

            softAssert.assertTrue(share.isEmpty() || share.contains("Sharing is not supported"),
                    "Unexpected message after Share Post: " + share);

        } finally {
            deletePost(feed, post);
        }

        softAssert.assertAll();
    }
}
