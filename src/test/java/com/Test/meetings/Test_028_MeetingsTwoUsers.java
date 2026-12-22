package com.Test.meetings;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.TwoUserBase;
import com.Page.Meetings_Page;
import com.Page.Networking_Page;

/*
 * My Meetings for both users: every tab and filter, and a full meeting
 * between the two test users when the organiser has set up time slots.
 *
 * As agreed for this suite, meetings are only ever requested between the
 * two test users, and are cancelled at the end so nothing stays booked.
 */
public class Test_028_MeetingsTwoUsers extends TwoUserBase {

    /*
     * Both tabs and every filter, for both users: the filter can be chosen,
     * shows "Total N Found", and meetings or "No Data Found!".
     */
    @Test
    public void verifyEveryMeetingListAndFilter() {

        SoftAssert softAssert = new SoftAssert();

        for (WebDriver browser : new WebDriver[]{driver, driver2}) {

            String who = browser == driver ? user1Name : user2Name;

            Meetings_Page meetings = new Meetings_Page(browser);

            String[][] tabs = {
                    {"confirmed", "All Meetings"},
                    {"invites", "Invitation Received"}
            };

            for (String[] tab : tabs) {

                meetings.open(tab[0]);

                String[] filters = tab[0].equals("confirmed") ? Meetings_Page.CONFIRMED_FILTERS : Meetings_Page.INVITE_FILTERS;

                softAssert.assertEquals(meetings.getFilter(), tab[1], who + " > " + tab[0] + ": first filter.");
                softAssert.assertEquals(meetings.getFilterChoices(), List.of(filters), who + " > " + tab[0] + ": filter choices.");

                for (String filter : filters) {

                    meetings.chooseFilter(filter);

                    String where = who + " > " + tab[0] + " > " + filter;

                    softAssert.assertEquals(meetings.getFilter(), filter, where + ": not selected.");

                    int total = meetings.getTotal();

                    softAssert.assertTrue(total >= 0, where + ": no total. Page: " + meetings.getPageText());

                    if (total == 0) {
                        softAssert.assertTrue(meetings.isNoDataShown(), where + ": 0 found but no empty message.");
                    } else {
                        softAssert.assertFalse(meetings.isNoDataShown(), where + ": " + total + " found but says No Data Found!");
                    }

                    System.out.println(where + ": " + meetings.getPageText());
                }
            }
        }

        softAssert.assertAll();
    }

    /*
     * The full meeting: user 1 requests a slot with user 2. It shows in
     * user 1's Invitation Sent and user 2's Invitation Received. User 2
     * accepts, both see it in Confirmed, then user 1 cancels it.
     *
     * Runs only when slots exist. Today the event has none ("No Slots
     * Available"), so the test is skipped with that reason; the screen
     * itself is checked in Test_017.
     */
    @Test
    public void verifyMeetingRequestAcceptAndCancel() {

        Networking_Page networking = new Networking_Page(driver);

        networking.openScheduleMeetingWith(user2Name);

        if (networking.isNoSlotsShown()) {
            throw new SkipException("No meeting slots are set up for " + user2Name
                    + ", so a meeting cannot be requested. Ask the organiser to add slots to run this test.");
        }

        Meetings_Page booking = new Meetings_Page(driver);

        Assert.assertFalse(booking.getSlots().isEmpty(), "The schedule panel shows neither slots nor 'No Slots Available'. Panel: "
                + networking.getTopPanelText());

        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM HH:mm:ss"));

        String toast = booking.requestFirstSlot("[Automation test] Salesforce Agentforce demo - " + stamp);

        System.out.println("Meeting request: " + toast);

        SoftAssert softAssert = new SoftAssert();

        Meetings_Page meetings1 = new Meetings_Page(driver);
        Meetings_Page meetings2 = new Meetings_Page(driver2);

        try {

            meetings1.open("invites");
            meetings1.chooseFilter("Invitation Sent");

            softAssert.assertTrue(meetings1.getPageText().contains(user2Name),
                    "User 1's Invitation Sent does not show the request. Page: " + meetings1.getPageText());

            meetings2.open("invites");
            meetings2.chooseFilter("Invitation Received");

            Assert.assertTrue(meetings2.getPageText().contains(user1Name),
                    "User 2's Invitation Received does not show the request. Page: " + meetings2.getPageText());

            meetings2.clickOnMeetingWith(user1Name, "Accept");

            meetings1.open("confirmed");
            meetings2.open("confirmed");

            softAssert.assertTrue(meetings1.getPageText().contains(user2Name),
                    "The accepted meeting is not in user 1's Confirmed. Page: " + meetings1.getPageText());
            softAssert.assertTrue(meetings2.getPageText().contains(user1Name),
                    "The accepted meeting is not in user 2's Confirmed. Page: " + meetings2.getPageText());

        } finally {

            // Leave nothing booked: cancel the meeting wherever it is
            for (String tab : new String[]{"confirmed", "invites"}) {

                meetings1.open(tab);

                if (tab.equals("invites")) {
                    meetings1.chooseFilter("Invitation Sent");
                }

                if (meetings1.getPageText().contains(user2Name)) {
                    meetings1.clickOnMeetingWith(user2Name, "Cancel");
                }
            }
        }

        meetings2.open("confirmed");

        softAssert.assertFalse(meetings2.getPageText().contains(user1Name),
                "The cancelled meeting is still in user 2's Confirmed. Page: " + meetings2.getPageText());

        softAssert.assertAll();
    }
}
