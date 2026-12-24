package com.Test.eventwall;

import java.util.List;

import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.Keys;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;

import com.Base.Base;
import com.Listeners.RetryAnalizer;
import com.Page.EventFeed_Page;
import com.Page.Login_Page;
import com.Utils.ConfigReader;

/*
 * Event Feed.
 *
 * Everything posted here is public to the whole event, so these tests
 * never publish a real post or comment. They only try empty ones,
 * which the app must refuse.
 */
public class Test_014_EventFeed extends Base {

    private EventFeed_Page openFeed() {

        new Login_Page(driver).login(
                ConfigReader.getProperty("username"),
                ConfigReader.getProperty("otp")
        );

        EventFeed_Page feedPage = new EventFeed_Page(driver);

        feedPage.openFeed();

        return feedPage;
    }

    // Positive: posts show an author, a date and the Share / Report options
    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifyPostsAreShown() {

        EventFeed_Page feedPage = openFeed();

        List<WebElement> posts = feedPage.getPosts();

        Assert.assertFalse(posts.isEmpty(), "The Event Feed has no posts.");

        for (WebElement post : posts) {

            Assert.assertFalse(feedPage.getAuthor(post).isEmpty(), "A post has no author.");
            Assert.assertFalse(feedPage.getDate(post).isEmpty(), "A post has no date.");
        }

        // The user's own posts offer Delete instead of Report, so take somebody else's
        List<String> options = List.of();

        for (WebElement post : posts) {

            options = feedPage.getPostMenuOptions(post);

            if (!options.contains("Delete Post")) {
                break;
            }

            new Actions(driver).sendKeys(Keys.ESCAPE).perform();
        }

        if (options.contains("Delete Post")) {
            throw new SkipException("All posts shown are the user's own.");
        }

        Assert.assertTrue(options.contains("Share Post"), "Post menu has no Share Post: " + options);
        Assert.assertTrue(options.contains("Report Post"), "Post menu has no Report Post: " + options);
    }

    // Negative: an empty post is not published
    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifyEmptyPostIsNotPublished() {

        EventFeed_Page feedPage = openFeed();

        String newestBefore = feedPage.getNewestPostSignature();

        feedPage.openNewPost();

        // Nothing is typed. (Spaces are not tried: if the app accepted
        // them, a blank post would really be published for everyone.)
        feedPage.clickPublish();

        // Reload to see what the server has
        feedPage.openFeed();

        Assert.assertEquals(
                feedPage.getNewestPostSignature(),
                newestBefore,
                "An empty post was published."
        );
    }

    // Negative: an empty comment is not sent
    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifyEmptyCommentIsNotSent() {

        EventFeed_Page feedPage = openFeed();

        WebElement post = feedPage.getPosts().get(0);

        feedPage.openComments(post);

        int before = feedPage.getCommentCountInPanel();

        feedPage.sendComment("");

        Assert.assertEquals(
                feedPage.getCommentError(),
                "The comment field is required.",
                "No error was shown for an empty comment."
        );

        Assert.assertTrue(feedPage.isCommentPanelOpen(), "The comment panel closed.");

        Assert.assertEquals(
                feedPage.getCommentCountInPanel(),
                before,
                "An empty comment was added."
        );
    }
}
