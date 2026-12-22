package com.Test.home;

import java.util.List;

import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Listeners.RetryAnalizer;
import com.Page.Login_Page;
import com.Page.Module_Page;
import com.Utils.ConfigReader;

// Opens modules as a logged-in user. It only views pages, it never changes data.
public class Test_005_ViewModules extends Base {

    // Each line: page address, page title, then the tabs on that page.
    // To add a module, just add a line.
    private final String[][] MODULES = {
            {"badge/code", "My Badge", "My Code", "Scan", "My Contacts"},
            {"leaderboard", "Leaderboard", "Leaderboard", "Criteria", "My Points"},
            {"notifications/broadcast", "Notifications", "General", "Personal"},
            {"travel/travel-desk", "Travel Desk", "Flight Details", "Cab Details",
                    "Hotel Details", "Visa Details", "Passport Details"},
            {"briefcase", "Briefcase"},
            {"quiz", "Quiz"},
            {"event-poll/event", "Event Poll"},
            {"feedback/event", "Feedback"},
            {"event-feeds", "Event Feed"},
            {"my-meetings/confirmed", "My Meetings", "Confirmed", "Invites", "All Meetings"},
            {"recommendations/attendees", "AI Matches", "Attendees", "Exhibitors", "Sessions"},
            {"chat/users", "Chats", "Active Chats"},
            {"pages/picbot-ai", "AI Gallery"},
            {"pages/photo-booth", "Photobooth"},
            {"profile/mine", "My Profile"},
            {"profile/my-notes", "My Notes"},
            {"profile/settings", "Profile Settings"}
    };

    // Pages whose content depends on the event (for example a quiz that
    // has not started). Each line: page address, then the texts that may
    // appear. At least one of them must be shown.
    private final String[][] STATUS_PAGES = {
            {"quiz", "Event Quiz"},
            {"event-poll/event", "Polls"},
            {"my-meetings/confirmed", "Found"},
            {"chat/users", "Found"}
    };

    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifyViewModules() {

        Login_Page loginPage = new Login_Page(driver);

        loginPage.login(
                ConfigReader.getProperty("username"),
                ConfigReader.getProperty("otp")
        );

        Module_Page modulePage = new Module_Page(driver);

        // SoftAssert checks every module, then reports all failures together.
        SoftAssert softAssert = new SoftAssert();

        for (String[] module : MODULES) {

            String title = module[1];

            modulePage.openModule(module[0]);

            softAssert.assertTrue(
                    modulePage.isTitleShown(title),
                    "Page did not open: " + title
            );

            // Tabs start from the 3rd value in each line
            for (int i = 2; i < module.length; i++) {

                softAssert.assertTrue(
                        modulePage.isTabShown(module[i]),
                        title + " is missing the tab: " + module[i]
                );
            }

            System.out.println("Checked: " + title);
        }

        // Pages that show either their content or a status message
        for (String[] page : STATUS_PAGES) {

            modulePage.openModule(page[0]);

            boolean shown = false;

            for (int i = 1; i < page.length && !shown; i++) {
                shown = modulePage.isTextShown(page[i]);
            }

            softAssert.assertTrue(
                    shown,
                    page[0] + " shows neither its content nor a status message."
            );
        }

        // My Badge: the badge picture is shown
        modulePage.openModule("badge/code");

        softAssert.assertTrue(
                modulePage.isBadgeImageShown(),
                "Badge image is not shown."
        );

        // Leaderboard: points go from highest to lowest
        modulePage.openModule("leaderboard");

        List<Integer> points = modulePage.getLeaderboardPoints();

        for (int i = 1; i < points.size(); i++) {

            softAssert.assertTrue(
                    points.get(i - 1) >= points.get(i),
                    "Leaderboard order is wrong: " + points
            );
        }

        softAssert.assertAll();
    }
}
