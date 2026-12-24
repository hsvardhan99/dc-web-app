package com.Test.meetings;

import java.util.List;

import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.TwoUserBase;
import com.Page.Meetings_Page;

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
}
