package com.Test.crossmodule;

import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.Login_Page;
import com.Page.Module_Page;
import com.Page.Networking_Page;
import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

/*
 * Pages and lists that need scrolling. Some pages scroll as a whole,
 * others have a list that scrolls inside its own box. Long lists load
 * more items while you scroll.
 */
public class Test_021_Scroll extends Base {

    private Module_Page page;
    private WaitUtils wait;

    private void login() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        page = new Module_Page(driver);
        wait = new WaitUtils(driver);
    }

    // Pages taller than the screen scroll all the way down
    @Test
    public void verifyLongPagesScrollToTheBottom() throws InterruptedException {

        login();

        SoftAssert softAssert = new SoftAssert();

        String[][] pages = {
                {"home", "Social Media"},
                {"near-by-attractions", "Nearby Attractions"},
                {"pages/floor-plan", "Floor Plan"},
                {"event-feeds", "Event Feed"}
        };

        for (String[] p : pages) {

            page.openModule(p[0]);
            wait.waitForPageLoad();
            Thread.sleep(3000); // images change the page height while loading

            if (!wait.isPageScrollable()) {
                System.out.println(p[0] + ": fits on the screen, no scroll needed");
                continue;
            }

            long y = wait.scrollToBottom();

            System.out.println(p[0] + ": scrolled down " + y + " px");

            softAssert.assertTrue(y > 0, p[0] + ": the page did not scroll.");

            wait.scrollToTop();

            softAssert.assertTrue(page.isAnyTextShown(5, p[1]), p[0] + ": top of the page is not shown after scrolling back.");
        }

        softAssert.assertAll();
    }

    // Lists that scroll inside their own box
    @Test
    public void verifyInnerListsScroll() {

        login();

        SoftAssert softAssert = new SoftAssert();

        @NonNull String[][] lists = {
                {"leaderboard", "section.wrapper .tab-content"},
                {"directory/exhibitors", "section.wrapper .p-3.col"},
                {"directory/speakers", "section.wrapper .p-3.col"},
                {"profile/timezone", "section.wrapper form .col.overflow-y-auto"},
                {"my-calendar", "section.wrapper .fc-view-harness"}
        };

        for (@NonNull String[] list : lists) {

            page.openModule(list[0]);

            By box = By.cssSelector(list[1]);

            if (!wait.isVisible(box, 20)) {
                softAssert.fail(list[0] + ": the list box was not found.");
                continue;
            }

            long top = wait.scrollInside(box, 5);

            System.out.println(list[0] + ": list scrolled down " + top + " px");

            softAssert.assertTrue(top > 0, list[0] + ": the list did not scroll.");
        }

        softAssert.assertAll();
    }

    // Networking loads more people as you scroll down the list
    @Test
    public void verifyNetworkingLoadsMoreOnScroll() {

        login();

        Networking_Page networking = new Networking_Page(driver);

        networking.open();

        int total = networking.getResultCount();

        int before = new WaitUtils(driver).waitForVisibleCount(
                By.xpath("//section[contains(@class,'wrapper')]//div[contains(@class,'p-3') and contains(@class,'col')]//h4"), 1).size();

        long top = networking.scrollList(15);

        int after = networking.getVisibleNames().size();

        System.out.println("Networking: " + before + " people shown, " + after + " after scrolling " + top + " px (total " + total + ")");

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(top > 0, "The Networking list did not scroll.");

        if (total > before) {
            softAssert.assertTrue(after > before, "No more people loaded after scrolling (" + before + " -> " + after + ").");
        }

        softAssert.assertTrue(after <= total, "More people shown (" + after + ") than the total (" + total + ").");

        softAssert.assertAll();
    }
}
