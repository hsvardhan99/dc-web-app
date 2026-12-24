package com.Test.networking;

import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.TwoUserBase;
import com.Page.Module_Page;
import com.Page.Networking_Page;
import com.Utils.WaitUtils;

// Two users find each other and see the same shared event data
public class Test_018_TwoUserNetworking extends TwoUserBase {

    private void checkFinds(SoftAssert softAssert, WebDriver browser, String who, String target) {

        Networking_Page networking = new Networking_Page(browser);

        networking.open();
        networking.openProfile(target);

        softAssert.assertTrue(networking.isProfileOpenFor(target),
                who + ": the profile of " + target + " did not open.");

        for (String button : new String[]{"Chat", "Schedule 1-2-1", "Block"}) {
            softAssert.assertTrue(networking.isProfileButtonShown(button),
                    who + ": " + target + "'s profile has no " + button + " button.");
        }
    }

    // Each user finds the other in Networking and opens their profile
    @Test
    public void verifyUsersFindEachOther() {

        SoftAssert softAssert = new SoftAssert();

        checkFinds(softAssert, driver, user1Name, user2Name);
        checkFinds(softAssert, driver2, user2Name, user1Name);

        softAssert.assertAll();
    }

    // Searching for the other user's full name returns exactly that person
    @Test
    public void verifySearchForOtherUserByName() {

        Networking_Page networking = new Networking_Page(driver);

        networking.open();
        networking.search(user2Name);

        Assert.assertEquals(networking.getResultCount(), 1,
                "Searching '" + user2Name + "' did not return exactly one person.");

        Assert.assertTrue(networking.isPersonShown(user2Name),
                "Search result does not show " + user2Name + ": " + networking.getVisibleNames());
    }

    private List<String> topNames(WebDriver browser) {

        new Module_Page(browser).openModule("leaderboard");

        List<WebElement> rows = new WaitUtils(browser).waitForVisibleCount(
                By.xpath("//div[@id='ranking']//li[contains(@class,'border-bottom')]"), 3);

        // Your own row looks different ("You"), so the two test users are left out
        return rows.stream().map(e -> e.getText().replaceAll("\\s+", " "))
                .filter(row -> !row.contains(user1Name) && !row.contains(user2Name) && !row.contains(" You "))
                .limit(5).toList();
    }

    // Both users see the same leaderboard
    @Test
    public void verifyBothUsersSeeTheSameLeaderboard() {

        List<String> seenByUser1 = topNames(driver);
        List<String> seenByUser2 = topNames(driver2);

        System.out.println("Leaderboard (user 1): " + seenByUser1);
        System.out.println("Leaderboard (user 2): " + seenByUser2);

        Assert.assertEquals(seenByUser2, seenByUser1, "The two users see different leaderboards.");
    }

    // Both users see the same latest Event Feed post
    @Test
    public void verifyBothUsersSeeTheSameEventFeed() {

        By firstPost = By.xpath("(//section[contains(@class,'wrapper')]//*[normalize-space()='Like']"
                + "/ancestor::div[.//*[normalize-space()='Comment']][1])[1]");

        new Module_Page(driver).openModule("event-feeds");
        new Module_Page(driver2).openModule("event-feeds");

        String post1 = new WaitUtils(driver).waitForVisible(firstPost).getText().replaceAll("\\s+", " ");
        String post2 = new WaitUtils(driver2).waitForVisible(firstPost).getText().replaceAll("\\s+", " ");

        // Compare the author, date and text (the part before the Like button,
        // which can differ when one user has liked the post)
        post1 = post1.split(" Like")[0];
        post2 = post2.split(" Like")[0];

        Assert.assertEquals(post2, post1, "The two users see a different latest post.");
    }
}
