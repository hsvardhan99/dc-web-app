package com.Test.crossmodule;

import java.util.List;

import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.App_Page;
import com.Page.Login_Page;
import com.Page.Module_Page;
import com.Page.Sessions_Page;
import com.Utils.AppNames;
import com.Utils.ConfigReader;

/*
 * Modules that often have nothing to show ("no result" / null outcome):
 * quiz not started, no poll, no chats, no notifications, and so on.
 *
 * Each module must show either its content or a clear message. A blank
 * page fails. The output says which state each module was in.
 */
public class Test_020_EmptyStates extends Base {

    // Each line: address, title, then texts that mean "content is shown"
    private final String[][] MODULES = {
            {"quiz", "Quiz", "Start", "Question"},
            {"event-poll/event", "Event Poll", "Submit", "Vote"},
            {"pages/social-wall", "Social Wall", "#"},
            {"pages/picbot-ai", "AI Gallery", "Download"},
            {"chat/users", "Chats", "Found"},
            {"briefcase", "Briefcase", "Sample", "pdf", "Pdf"},
            {"profile/my-notes", "My Notes", "Note"},
            {"notifications/broadcast", "Notifications", "ago"},
            {"notifications/personal", "Notifications", "ago"},
            {"travel/cab-informations", "Travel Desk", "Pickup"},
            {"my-meetings/confirmed", "My Meetings", "Found"},
            {"my-meetings/invites", "My Meetings", "Found"},
            {"sessions/ai", "Sessions", "Upcoming"},
            {"recommendations/sessions", "AI Matches", "Upcoming"},
            {"resourceCenter", "Resource Center", "Sample", "pdf", "Pdf"},
            {"pages/photo-booth", "Photobooth", "Photo"},
            {"feedback/event", "Feedback", "already submitted", "Submit"},
            {"sponsors", AppNames.PARTNERS, "Platinum", "Gold", "Silver"}
    };

    @Test
    public void verifyModulesShowContentOrEmptyMessage() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        Module_Page page = new Module_Page(driver);

        SoftAssert softAssert = new SoftAssert();

        StringBuilder summary = new StringBuilder("\nModule states:\n");

        for (String[] module : MODULES) {

            page.openModule(module[0]);

            softAssert.assertTrue(page.isTitleShown(module[1]), "Page did not open: " + module[0]);

            String[] expected = new String[module.length - 2 + Module_Page.EMPTY_MESSAGES.length];

            System.arraycopy(module, 2, expected, 0, module.length - 2);
            System.arraycopy(Module_Page.EMPTY_MESSAGES, 0, expected, module.length - 2, Module_Page.EMPTY_MESSAGES.length);

            // Social Wall and AI Gallery show their content in an embedded frame
            boolean ok = page.isAnyTextShown(15, expected) || !new App_Page(driver).frameText(10).isEmpty();

            String empty = page.getEmptyMessage();

            summary.append(String.format("  %-28s %s%n", module[0],
                    !ok ? "BLANK" : empty.isEmpty() ? "content" : "empty (" + empty + ")"));

            softAssert.assertTrue(ok, module[0] + " is blank: no content and no message. Page: "
                    + page.getPageText().replaceAll("\\s+", " "));

            // An empty page must also say what to do or when to come back
            if (!empty.isEmpty() && empty.equals("No Data Found!")) {
                softAssert.assertTrue(page.isAnyTextShown(5, "Sorry", "check back", "To start"),
                        module[0] + " says No Data Found! with no explanation.");
            }
        }

        System.out.println(summary);

        softAssert.assertAll();
    }

    // Each day of the event shows its sessions or "No Data Found!",
    // and at least one day has sessions.
    @Test
    public void verifyEverySessionDay() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        Sessions_Page sessions = new Sessions_Page(driver);

        sessions.open();

        SoftAssert softAssert = new SoftAssert();

        List<String> days = sessions.getDayLabels();

        softAssert.assertFalse(days.isEmpty(), "No days are shown on Sessions.");

        int daysWithSessions = 0;

        for (String day : days) {

            sessions.selectDay(day);

            softAssert.assertTrue(sessions.isDaySelected(day), day + " is not selected after clicking it.");

            int count = sessions.getSessionCount();

            boolean empty = sessions.isNoDataShown();

            System.out.println(day + ": " + (empty ? "no sessions" : count + " session(s)"));

            softAssert.assertTrue(count > 0 || empty, day + " shows neither sessions nor No Data Found!");

            if (count > 0) {
                daysWithSessions++;
            }
        }

        softAssert.assertTrue(daysWithSessions > 0, "No day of the event has any session.");

        softAssert.assertAll();
    }
}
