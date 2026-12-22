package com.Test.meetings;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.TwoUserBase;
import com.Page.App_Page;
import com.Page.Meetings_Page;
import com.Page.Networking_Page;

/*
 * The other answer to a meeting request: user 1 asks user 2 for a meeting
 * and user 2 declines it. The request then no longer waits for an answer,
 * and it never reaches either user's Confirmed list.
 *
 * Only between the two test users. Anything left over is cancelled.
 */
public class Test_041_MeetingDecline extends TwoUserBase {

    // Buttons on the meeting card that names this person ("Accept | Decline | ...")
    private String cardButtons(WebDriver browser, String person) {

        Object buttons = ((JavascriptExecutor) browser).executeScript(
                "const n=[...document.querySelectorAll('section.wrapper *')].find(e => e.children.length===0 && e.textContent.trim()===arguments[0]);"
                + " if (!n) return '';"
                + " let c=n; while (c && !c.querySelector('a.btn,button')) c=c.parentElement;"
                + " return c ? [...c.querySelectorAll('a,button')].map(b => b.innerText.trim()).filter(t => t).join(' | ') : '';", person);

        return buttons == null ? "" : buttons.toString();
    }

    @Test
    public void verifyMeetingRequestDecline() {

        Networking_Page networking = new Networking_Page(driver);

        networking.openScheduleMeetingWith(user2Name);

        if (networking.isNoSlotsShown()) {
            throw new SkipException("No meeting slots are set up for " + user2Name + ", so a meeting cannot be requested.");
        }

        Meetings_Page booking = new Meetings_Page(driver);

        Assert.assertFalse(booking.getSlots().isEmpty(), "The schedule panel shows no slots. Panel: " + networking.getTopPanelText());

        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM HH:mm:ss"));

        System.out.println("Meeting request: " + booking.requestFirstSlot("[Automation test] Salesforce Data Cloud walkthrough - " + stamp));

        Meetings_Page meetings1 = new Meetings_Page(driver);
        Meetings_Page meetings2 = new Meetings_Page(driver2);

        SoftAssert softAssert = new SoftAssert();

        try {

            // Negative: the sender cannot accept or decline their own request
            meetings1.open("invites");
            meetings1.chooseFilter("Invitation Sent");

            String senderButtons = cardButtons(driver, user2Name);

            System.out.println("Buttons on the sent request: " + senderButtons);

            softAssert.assertFalse(senderButtons.contains("Accept") || senderButtons.contains("Decline"),
                    "The sender can answer their own request: " + senderButtons);

            meetings2.open("invites");
            meetings2.chooseFilter("Invitation Received");

            Assert.assertTrue(meetings2.getPageText().contains(user1Name),
                    "User 2's Invitation Received does not show the request. Page: " + meetings2.getPageText());

            String buttons = cardButtons(driver2, user1Name);

            System.out.println("Buttons on the received request: " + buttons);

            Assert.assertTrue(buttons.contains("Decline") || buttons.contains("Reject"),
                    "The received request has no Decline button: " + buttons);

            meetings2.clickOnMeetingWith(user1Name, buttons.contains("Decline") ? "Decline" : "Reject");

            // A reason box may be asked for: fill it and send
            new App_Page(driver2).answerDialog("Submit");

            meetings2.open("invites");
            meetings2.chooseFilter("Invitation Received");

            String after = cardButtons(driver2, user1Name);

            System.out.println("After Decline, user 2 sees: " + (after.isEmpty() ? "(request gone)" : after));

            softAssert.assertFalse(after.contains("Accept"), "The declined request can still be accepted: " + after);

            meetings1.open("invites");
            meetings1.chooseFilter("Invitation Sent");

            String sent = meetings1.getPageText();

            System.out.println("User 1's Invitation Sent: " + sent);

            softAssert.assertTrue(!sent.contains(user2Name) || sent.matches("(?s).*(Declined|Rejected|declined|rejected).*"),
                    "User 1 still sees the request as waiting after it was declined: " + sent);

            for (Meetings_Page meetings : new Meetings_Page[]{meetings1, meetings2}) {

                meetings.open("confirmed");

                String other = meetings == meetings1 ? user2Name : user1Name;

                softAssert.assertFalse(meetings.getPageText().contains(other),
                        "A declined meeting appears in Confirmed: " + meetings.getPageText());
            }

        } finally {

            // Leave nothing booked
            for (String tab : new String[]{"confirmed", "invites"}) {

                meetings1.open(tab);

                if (tab.equals("invites")) {
                    meetings1.chooseFilter("Invitation Sent");
                }

                if (cardButtons(driver, user2Name).contains("Cancel")) {
                    meetings1.clickOnMeetingWith(user2Name, "Cancel");
                }
            }

            // Close any panel left open
            driver.findElements(By.cssSelector(".offcanvas.show .offcanvas-header a")).forEach(a -> {
                try { a.click(); } catch (Exception ignored) { }
            });
        }

        softAssert.assertAll();
    }
}
