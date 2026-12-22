package com.Test.networking;

import org.openqa.selenium.By;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.TwoUserBase;
import com.Page.App_Page;
import com.Page.Documents_Page;
import com.Page.Networking_Page;
import com.Utils.WaitUtils;

/*
 * Block / Unblock, the "Open to networking" switch, and favourites from a
 * profile, checked between the two test users only.
 *
 * Every change is undone at the end, even when a check fails.
 */
public class Test_035_TwoUserPrivacy extends TwoUserBase {

    // User 1 blocks user 2: they no longer find each other, user 2 shows
    // under "Show Blocked Users", and Unblock brings everything back
    @Test
    public void verifyBlockAndUnblock() {

        Networking_Page net1 = new Networking_Page(driver);
        Networking_Page net2 = new Networking_Page(driver2);
        App_Page app1 = new App_Page(driver);

        SoftAssert softAssert = new SoftAssert();

        net1.openProfile(user2Name);

        Assert.assertTrue(app1.isPanelButtonShown("Block"), "The profile has no Block button.");

        // Cancel first: nothing changes
        app1.clickPanelButton("Block");

        softAssert.assertTrue(app1.openPanelText().contains("Are You Sure You Want To Block This User?"),
                "No confirmation before blocking: " + app1.openPanelText());

        app1.answerDialog("Cancel");

        net1.open();
        net1.openProfile(user2Name);

        softAssert.assertTrue(app1.isPanelButtonShown("Block"), "Cancel still blocked the user.");

        try {
            app1.clickPanelButton("Block");

            Assert.assertTrue(app1.answerDialog("Yes, Block"), "The 'Yes, Block' button was not found.");

            net1.open();
            net1.search(user2Name);

            softAssert.assertFalse(net1.getVisibleNames().contains(user2Name),
                    "User 1 still finds the user they blocked.");

            net2.open();
            net2.search(user1Name);

            softAssert.assertFalse(net2.getVisibleNames().contains(user1Name),
                    "The blocked user still finds the user who blocked them.");

            net1.open();
            app1.applyNetworkingFilter("Show Blocked Users");

            softAssert.assertTrue(net1.getVisibleNames().contains(user2Name),
                    "'Show Blocked Users' does not list the blocked user: " + net1.getVisibleNames());

            // the blocked user's panel has no Chat button, so open it directly
            new WaitUtils(driver).jsClick(By.xpath(App_Page.PAGE + "//h4[normalize-space()='" + user2Name + "']"));

            softAssert.assertTrue(app1.isPanelButtonShown("Unblock"), "The blocked user's profile has no Unblock.");
            softAssert.assertFalse(app1.openPanelText().contains("Schedule 1-2-1"),
                    "A blocked user can still be sent a meeting request.");

        } finally {
            unblock(net1, app1);
        }

        net1.open();
        net1.search(user2Name);

        softAssert.assertTrue(net1.getVisibleNames().contains(user2Name), "After Unblock, user 2 is still hidden.");

        net2.open();
        net2.search(user1Name);

        softAssert.assertTrue(net2.getVisibleNames().contains(user1Name), "After Unblock, user 2 still cannot find user 1.");

        softAssert.assertAll();
    }

    // Unblocks user 2 if they are blocked (safe to call any time)
    private void unblock(Networking_Page net1, App_Page app1) {

        net1.open();
        net1.search(user2Name);

        if (net1.getVisibleNames().contains(user2Name)) {
            return; // not blocked
        }

        net1.open();
        app1.applyNetworkingFilter("Show Blocked Users");

        if (!net1.getVisibleNames().contains(user2Name)) {
            return;
        }

        new WaitUtils(driver).jsClick(By.xpath(App_Page.PAGE + "//h4[normalize-space()='" + user2Name + "']"));

        App_Page.sleep(2000);

        app1.clickPanelButton("Unblock");
        app1.answerDialog("Yes, Unblock");
    }

    // Turning "Open to networking" off is saved, and it is turned back on
    @Test
    public void verifyOpenToNetworkingSwitchIsSaved() {

        Networking_Page net1 = new Networking_Page(driver);
        Networking_Page net2 = new Networking_Page(driver2);
        App_Page app1 = new App_Page(driver);

        net1.open();

        boolean original = app1.isOpenToNetworking();

        SoftAssert softAssert = new SoftAssert();

        try {
            app1.clickOpenToNetworking();

            String toast = app1.getToast(5);

            softAssert.assertTrue(toast.contains("updated"), "No message after changing the switch: " + toast);

            net1.open();

            softAssert.assertEquals(app1.isOpenToNetworking(), !original, "The switch was not saved after reload.");

            if (original) {
                // user 1 is now NOT open to networking: does user 2 still see them?
                net2.open();
                net2.search(user1Name);

                System.out.println("With 'Open to networking' off, user 2 still finds user 1: "
                        + net2.getVisibleNames().contains(user1Name));
            }

        } finally {
            net1.open();
            if (app1.isOpenToNetworking() != original) {
                app1.clickOpenToNetworking();
                App_Page.sleep(2000);
            }
        }

        net1.open();

        softAssert.assertEquals(app1.isOpenToNetworking(), original, "The switch was not put back.");

        softAssert.assertAll();
    }

    // The bookmark on a profile adds the person to Favourites > Attendees
    @Test
    public void verifyFavouriteAttendeeFromProfile() {

        Networking_Page net1 = new Networking_Page(driver);
        App_Page app1 = new App_Page(driver);

        net1.openProfile(user2Name);

        boolean original = app1.isPanelBookmarked();

        SoftAssert softAssert = new SoftAssert();

        try {
            app1.clickPanelBookmark();

            softAssert.assertNotEquals(app1.isPanelBookmarked(), original, "The bookmark did not change.");

            app1.open("favourite/attendees");
            App_Page.sleep(2500);

            softAssert.assertEquals(app1.pageText().contains(user2Name), !original,
                    "Favourites > Attendees does not follow the bookmark for " + user2Name + ".");

        } finally {
            net1.open();
            net1.openProfile(user2Name);
            if (app1.isPanelBookmarked() != original) {
                app1.clickPanelBookmark();
            }
        }

        net1.open();
        net1.openProfile(user2Name);

        softAssert.assertEquals(app1.isPanelBookmarked(), original, "The favourite was not put back.");

        softAssert.assertAll();
    }

    // The bookmark on an exhibitor's page adds it to Favourites > Exhibitors
    @Test
    public void verifyFavouriteExhibitorFromItsPage() {

        Documents_Page documents = new Documents_Page(driver);
        App_Page app1 = new App_Page(driver);

        By bookmark = By.xpath("(" + App_Page.PAGE + "//a[.//i[contains(@class,'bi-bookmark')]])[1]");
        By filled = By.xpath("(" + App_Page.PAGE + "//a[.//i[contains(@class,'bi-bookmark')]])[1]//i[contains(@class,'fill')]");

        documents.openExhibitor("Salesforce");
        App_Page.sleep(1500);

        boolean original = !driver.findElements(filled).isEmpty();

        SoftAssert softAssert = new SoftAssert();

        try {
            new WaitUtils(driver).jsClick(bookmark);
            App_Page.sleep(2500);

            softAssert.assertNotEquals(!driver.findElements(filled).isEmpty(), original, "The exhibitor bookmark did not change.");

            app1.open("favourite/exhibitors");
            App_Page.sleep(2500);

            softAssert.assertEquals(app1.pageText().contains("Salesforce"), !original,
                    "Favourites > Exhibitors does not follow the bookmark for Salesforce.");

        } finally {
            documents.openExhibitor("Salesforce");
            App_Page.sleep(1500);
            if (!driver.findElements(filled).isEmpty() != original) {
                new WaitUtils(driver).jsClick(bookmark);
                App_Page.sleep(2500);
            }
        }

        documents.openExhibitor("Salesforce");
        App_Page.sleep(1500);

        softAssert.assertEquals(!driver.findElements(filled).isEmpty(), original, "The exhibitor favourite was not put back.");

        softAssert.assertAll();
    }
}
