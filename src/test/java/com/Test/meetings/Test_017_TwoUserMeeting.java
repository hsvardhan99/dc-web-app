package com.Test.meetings;

import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.TwoUserBase;
import com.Page.Module_Page;
import com.Page.Networking_Page;

/*
 * 1-2-1 meetings between two people.
 *
 * Meetings can only be booked in time slots the organiser has set up.
 * When there are none, the app shows "No Slots Available", and that is
 * what these tests check (the "no result" case). When slots exist the
 * booking test is skipped with a note, because it would create a real
 * meeting request.
 */
public class Test_017_TwoUserMeeting extends TwoUserBase {

    private void checkSchedulePanel(WebDriver from, String toName, WebDriver other) {

        // The other user watches their invites while this happens
        new Module_Page(other).openModule("my-meetings/invites");

        Networking_Page networking = new Networking_Page(from);

        networking.openScheduleMeetingWith(toName);

        if (networking.isNoSlotsShown()) {

            String panel = networking.getTopPanelText();

            System.out.println("Schedule 1-2-1 with " + toName + ": no slots. Panel: " + panel.replaceAll("\\s+", " "));

            Assert.assertTrue(panel.contains("Sorry, no slots available"),
                    "The no-slots panel does not explain why. It says: " + panel);

            return;
        }

        throw new SkipException("Meeting slots are available with " + toName
                + ". Booking is not run automatically because it sends a real meeting request. Panel: "
                + networking.getTopPanelText().replaceAll("\\s+", " "));
    }

    // User 1 tries to schedule a meeting with user 2
    @Test
    public void verifyScheduleMeetingUser1ToUser2() {

        checkSchedulePanel(driver, user2Name, driver2);
    }

    // User 2 tries to schedule a meeting with user 1
    @Test
    public void verifyScheduleMeetingUser2ToUser1() {

        checkSchedulePanel(driver2, user1Name, driver);
    }

    /*
     * Both users' meeting lists: Confirmed and Invites. Each shows
     * "Total N Found", and when N is 0 it must say "No Data Found!".
     */
    @Test
    public void verifyMeetingListsForBothUsers() {

        SoftAssert softAssert = new SoftAssert();

        String[][] users = {{"user 1", "1"}, {"user 2", "2"}};

        for (String[] user : users) {

            Module_Page meetings = new Module_Page(user[1].equals("1") ? driver : driver2);

            meetings.openModule("my-meetings/confirmed");

            for (String tab : new String[]{"Confirmed", "Invites"}) {

                meetings.clickTab(tab);

                softAssert.assertTrue(meetings.isTabActive(tab), user[0] + ": tab not selected: " + tab);

                softAssert.assertTrue(meetings.isAnyTextShown(15, "Found"),
                        user[0] + " " + tab + ": the total is not shown.");

                String page = meetings.getPageText();

                if (page.contains("Total 0 Found")) {
                    softAssert.assertTrue(meetings.isNoDataShown(),
                            user[0] + " " + tab + ": 0 meetings but no empty message.");
                } else {
                    softAssert.assertFalse(page.contains("No Data Found!"),
                            user[0] + " " + tab + ": has meetings but also says No Data Found!");
                }

                System.out.println(user[0] + " " + tab + ": " + page.replaceAll("\\s+", " "));
            }
        }

        softAssert.assertAll();
    }
}
