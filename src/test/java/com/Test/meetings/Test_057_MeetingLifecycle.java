package com.Test.meetings;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.TwoUserBase;
import com.Page.App_Page;
import com.Page.Meetings_Page;
import com.Page.Networking_Page;

/*
 * A 1-2-1 meeting between the two test users, from the request to the end:
 *
 *   request   the sender can take it back (Revoke Request)
 *   answer    the receiver accepts or rejects it
 *   confirmed either of them can cancel it or pick another time (Reschedule),
 *             which the other one has to accept again
 *
 * Every "Are you sure?" dialog is also answered with No once, which must
 * change nothing. Each test starts and ends without a meeting between them.
 */
public class Test_057_MeetingLifecycle extends TwoUserBase {

    private Meetings_Page meetings1;
    private Meetings_Page meetings2;

    private void start() {

        meetings1 = new Meetings_Page(driver);
        meetings2 = new Meetings_Page(driver2);

        meetings1.clearMeetingsWith(user2Name);
    }

    // Runs before the browsers are handed over, also after a failure
    @AfterMethod(alwaysRun = true)
    public void leaveNoMeeting() {

        if (meetings1 != null && driver != null) {
            meetings1.clearMeetingsWith(user2Name);
        }
        meetings1 = null;
    }

    private void openSchedule() {

        Networking_Page networking = new Networking_Page(driver);

        networking.open();
        networking.openScheduleMeetingWith(user2Name);

        if (meetings1.getSlots().isEmpty()) {
            throw new SkipException("The organiser has set up no meeting slots for " + user2Name + ".");
        }
    }

    // User 1 asks user 2 for a meeting. Returns the time, e.g. "9:05 AM".
    private String request() {

        openSchedule();

        String time = meetings1.requestFirstSlot("[Automation test] Salesforce demo - "
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM HH:mm:ss")));

        System.out.println("Requested a meeting at " + time);

        return time;
    }

    private String sent() {

        meetings1.open("invites");
        meetings1.chooseFilter("Invitation Sent");

        return meetings1.getMeetingCard(user2Name);
    }

    private String received() {

        meetings2.open("invites");
        meetings2.chooseFilter("Invitation Received");

        return meetings2.getMeetingCard(user1Name);
    }

    private String confirmed(Meetings_Page meetings, String other) {

        meetings.open("confirmed");

        return meetings.getMeetingCard(other);
    }

    private void accept() {

        Assert.assertFalse(received().isEmpty(), "User 2 did not receive the request.");

        String message = meetings2.clickOnMeetingWith(user1Name, "Accept");

        Assert.assertTrue(message.contains("success"), "No success message after accepting: " + message);
    }

    /*
     * Positive: the request appears for both users with the chosen time; the
     * slot is then taken. Negative: the sender cannot answer their own request.
     * The sender takes it back: it is gone for both and the slot is free again.
     */
    @Test
    public void verifyRequestAndRevoke() {

        start();

        String time = request();

        SoftAssert softAssert = new SoftAssert();

        String sent = sent();
        String received = received();

        System.out.println("Sent: " + sent + "\nReceived: " + received);

        softAssert.assertTrue(sent.contains(time) && sent.contains("Revoke Request"), "User 1's request: " + sent);
        softAssert.assertFalse(sent.contains("Accept"), "The sender can accept their own request: " + sent);
        softAssert.assertTrue(received.contains(time) && received.contains("Accept") && received.contains("Reject"),
                "User 2's invitation: " + received);

        openSchedule();
        softAssert.assertTrue(meetings1.isSlotTaken(time), "The requested time " + time + " is still offered.");

        // No first: nothing changes
        sent();
        String question = meetings1.askFor(user2Name, "Revoke Request");
        softAssert.assertTrue(question.contains("Are you sure"), "No question before revoking: " + question);
        meetings1.answer(false);
        softAssert.assertFalse(sent().isEmpty(), "Saying no still revoked the request.");

        meetings1.clickOnMeetingWith(user2Name, "Revoke Request");

        softAssert.assertTrue(sent().isEmpty(), "The revoked request is still in Invitation Sent.");
        softAssert.assertTrue(received().isEmpty(), "User 2 still sees the revoked request.");

        openSchedule();
        softAssert.assertFalse(meetings1.isSlotTaken(time), "The time " + time + " is not free again after revoking.");

        softAssert.assertAll();
    }

    /*
     * Negative: the receiver rejects the request. It can no longer be
     * accepted, and nobody has a confirmed meeting.
     */
    @Test
    public void verifyReject() {

        start();
        request();

        SoftAssert softAssert = new SoftAssert();

        Assert.assertFalse(received().isEmpty(), "User 2 did not receive the request.");

        String question = meetings2.askFor(user1Name, "Reject");
        softAssert.assertTrue(question.contains("Are you sure"), "No question before rejecting: " + question);
        meetings2.answer(false);
        softAssert.assertTrue(received().contains("Reject"), "Go Back still rejected the request.");

        meetings2.clickOnMeetingWith(user1Name, "Reject");

        softAssert.assertFalse(received().contains("Accept"), "The rejected request can still be accepted.");
        softAssert.assertFalse(sent().contains("Revoke Request"), "User 1 still sees the rejected request as waiting.");
        softAssert.assertTrue(confirmed(meetings1, user2Name).isEmpty(), "User 1 has a rejected meeting in Confirmed.");
        softAssert.assertTrue(confirmed(meetings2, user1Name).isEmpty(), "User 2 has a rejected meeting in Confirmed.");

        softAssert.assertAll();
    }

    /*
     * Positive: accepted, the meeting is in Confirmed (All Meetings and
     * Upcoming) for both, and its page shows time, person and note.
     * The sender cancels it: it is gone for both.
     */
    @Test
    public void verifyAcceptDetailsAndCancelBySender() {

        start();

        String time = request();
        accept();

        SoftAssert softAssert = new SoftAssert();

        for (String filter : Meetings_Page.CONFIRMED_FILTERS) {

            meetings1.open("confirmed");
            meetings1.chooseFilter(filter);
            String one = meetings1.getMeetingCard(user2Name);

            meetings2.open("confirmed");
            meetings2.chooseFilter(filter);
            String two = meetings2.getMeetingCard(user1Name);

            softAssert.assertTrue(one.contains(time), "User 1's Confirmed > " + filter + ": " + one);
            softAssert.assertTrue(two.contains(time), "User 2's Confirmed > " + filter + ": " + two);
        }

        confirmed(meetings1, user2Name);
        meetings1.openDetails(user2Name);
        String details = new App_Page(driver).pageText();

        System.out.println("Meeting page: " + details);

        for (String part : new String[]{"Meeting Details", time, user2Name, "Cancel", "Reschedule", "[Automation test]"}) {
            softAssert.assertTrue(details.contains(part), "The meeting page does not show '" + part + "': " + details);
        }

        cancel(meetings1, user2Name, softAssert);

        softAssert.assertAll();
    }

    // Go Back keeps the meeting; Yes, Cancel removes it for both users
    private void cancel(Meetings_Page who, String other, SoftAssert softAssert) {

        confirmed(who, other);

        String question = who.askFor(other, "Cancel");
        softAssert.assertTrue(question.contains("Are you sure"), "No question before cancelling: " + question);
        who.answer(false);
        softAssert.assertFalse(confirmed(who, other).isEmpty(), "Go Back still cancelled the meeting.");

        who.clickOnMeetingWith(other, "Cancel");

        softAssert.assertFalse(confirmed(meetings1, user2Name).contains("Reschedule"), "The cancelled meeting is still open for user 1.");
        softAssert.assertFalse(confirmed(meetings2, user1Name).contains("Reschedule"), "The cancelled meeting is still open for user 2.");
    }

    /*
     * Positive: a confirmed meeting gets a new time. It has to be accepted
     * again: until then it is an invitation with the new time and no longer
     * confirmed. The receiver accepts it, and then cancels the meeting.
     */
    @Test
    public void verifyRescheduleAndCancelByReceiver() {

        start();

        String first = request();
        accept();

        SoftAssert softAssert = new SoftAssert();

        confirmed(meetings1, user2Name);
        meetings1.openReschedule(user2Name);

        softAssert.assertTrue(meetings1.isSlotTaken(first), "The old time " + first + " is offered again when rescheduling.");

        String second = meetings1.requestFirstSlot("[Automation test] New time");

        System.out.println("Rescheduled from " + first + " to " + second);

        Assert.assertNotEquals(second, first, "The new time is the old one.");

        softAssert.assertTrue(sent().contains(second), "User 1's Invitation Sent does not show the new time " + second + ".");
        softAssert.assertFalse(confirmed(meetings1, user2Name).contains(first), "The old time is still confirmed for user 1.");
        softAssert.assertTrue(received().contains(second), "User 2 did not get the new time " + second + ".");

        accept();

        softAssert.assertTrue(confirmed(meetings1, user2Name).contains(second), "User 1's meeting is not at the new time.");
        softAssert.assertTrue(confirmed(meetings2, user1Name).contains(second), "User 2's meeting is not at the new time.");

        cancel(meetings2, user1Name, softAssert);

        softAssert.assertAll();
    }
}
