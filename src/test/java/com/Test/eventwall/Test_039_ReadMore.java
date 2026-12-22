package com.Test.eventwall;

import java.util.Objects;
import org.openqa.selenium.JavascriptExecutor;
import org.testng.SkipException;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.App_Page;
import com.Page.Login_Page;
import com.Utils.ConfigReader;

/*
 * Long posts on the Event Wall are cut short with "Read more".
 * Clicking it shows the whole post. Nothing is changed.
 */
public class Test_039_ReadMore extends Base {

    // Text length of the post that holds the first "Read more", or -1 when there is none
    private static final String POST_LENGTH =
            "const m=[...document.querySelectorAll('section.wrapper span, section.wrapper a')]"
            + ".find(e => e.children.length === 0 && /^Read more$/i.test(e.textContent.trim()) && e.offsetParent);"
            + " window.__post = m ? m.parentElement : window.__post;"
            + " return window.__post ? window.__post.innerText.length : -1;";

    @Test
    public void verifyReadMoreShowsTheWholePost() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        App_Page app = new App_Page(driver);
        JavascriptExecutor js = (JavascriptExecutor) driver;

        app.open("event-feeds");

        // Posts further down load as the page scrolls
        long before = -1;
        for (int i = 0; i < 6 && before < 0; i++) {
            before = ((Number) Objects.requireNonNull(js.executeScript(POST_LENGTH), "No post length")).longValue();
            js.executeScript("window.scrollBy(0, 1500)");
            App_Page.sleep(1500);
        }

        if (before < 0) {
            throw new SkipException("No post on the Event Wall is long enough to have 'Read more'.");
        }

        js.executeScript("const m=[...window.__post.querySelectorAll('span, a')]"
                + ".find(e => /^Read more$/i.test(e.textContent.trim())); m.scrollIntoView({block:'center'}); m.click();");

        App_Page.sleep(1500);

        long after = ((Number) Objects.requireNonNull(js.executeScript("return window.__post.innerText.length;"), "No post length")).longValue();
        String text = String.valueOf(js.executeScript("return window.__post.innerText;"));

        System.out.println("Post length before: " + before + ", after Read more: " + after);

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(after > before, "'Read more' did not show more of the post.");
        softAssert.assertFalse(text.contains("..." + "\nRead more") || text.trim().endsWith("Read more"),
                "The post still ends with 'Read more' after clicking it.");

        softAssert.assertAll();
    }

    /*
     * Negative: short posts are shown whole, without "Read more", so not
     * every post gets the link.
     */
    @Test
    public void verifyShortPostsHaveNoReadMore() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        App_Page app = new App_Page(driver);
        JavascriptExecutor js = (JavascriptExecutor) driver;

        app.open("event-feeds");
        App_Page.sleep(2000);

        long posts = ((Number) Objects.requireNonNull(js.executeScript("return document.querySelectorAll('section.wrapper .like').length;"), "No post count")).longValue();
        long readMore = ((Number) Objects.requireNonNull(js.executeScript("return [...document.querySelectorAll('section.wrapper span, section.wrapper a')]"
                + ".filter(e => e.children.length === 0 && /^Read more$/i.test(e.textContent.trim())).length;"), "No Read more count")).longValue();

        System.out.println("Posts: " + posts + ", with Read more: " + readMore);

        if (posts == 0) {
            throw new SkipException("The Event Wall has no posts.");
        }

        org.testng.Assert.assertTrue(readMore < posts, "Every post (" + posts + ") is cut short with 'Read more'.");
    }
}
