package com.Test.organiser;

import java.util.List;

import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.organiser.OrganiserLogin_Page;
import com.Page.organiser.Organiser_Page;

/*
 * Every page of the organiser panel that feeds the web app opens and shows its
 * list or form. Pages for the mobile app and for developers are left out.
 * The pages are only read.
 */
public class Test_060_OrganiserPages extends Base {

    @BeforeMethod
    public void openPanel() {

        new OrganiserLogin_Page(driver).login();
    }

    // Each entry: address, and a column or field the page must have ("" = any content)
    private void check(String[][] pages) {

        Organiser_Page panel = new Organiser_Page(driver);
        SoftAssert softAssert = new SoftAssert();

        for (String[] page : pages) {

            panel.open(page[0]);

            List<String> columns = panel.columns();
            String text = panel.text();

            System.out.println(page[0] + ": " + columns + ", rows " + panel.cells().size());

            softAssert.assertEquals(panel.currentPage(), page[0], "The panel left the page.");
            softAssert.assertTrue(panel.hasContent(), page[0] + " shows neither a list nor a form.");
            softAssert.assertFalse(text.contains("[object") || text.contains("undefined") || text.contains("404"),
                    page[0] + " shows broken text.");

            if (!page[1].isEmpty()) {
                softAssert.assertTrue(columns.contains(page[1]) || text.contains(page[1]), page[0] + " does not show '" + page[1] + "'. Columns: " + columns);
            }
        }

        softAssert.assertAll();
    }

    // Behind Networking, Speakers, Partners and Sponsors
    @Test
    public void verifyPeopleAndCompanies() {

        check(new String[][]{
                {"user-hub/attendees", "Designation"},
                {"user-hub/support-users", "Contacts"},
                {"user-hub/sponsors/all", "Display Order"},
                {"exhibitor-hub/exhibitors", "Profile Status"},
                {"webinar-hub/speakers", "Designation"}
        });
    }

    // Behind Sessions and the Ask A Question, Feedback, Poll and Quiz of a session
    @Test
    public void verifySessionPages() {

        check(new String[][]{
                {"webinar-hub/auditorium/sessions", "Interactive Elements"},
                {"webinar-hub/auditoriums", ""},
                {"webinar-hub/keywords", ""},
                {"webinar-hub/user-bookings", "Session Name"},
                {"webinar-hub/webinar/controls/feedback", ""},
                {"webinar-hub/webinar/controls/poll", ""},
                {"webinar-hub/webinar/controls/quiz", ""},
                {"webinar-hub/webinar/controls/asked-questions", ""}
        });
    }

    // Behind Feedback, Poll, Quiz, My Meetings, Agenda, Floor Plan, Gallery, Leaderboard ...
    @Test
    public void verifyEngagementPages() {

        check(new String[][]{
                {"engagement-hub/event/controls/feedback", "Question"},
                {"engagement-hub/event/controls/poll", "Options"},
                {"engagement-hub/event/controls/quiz", "Quiz Name"},
                {"engagement-hub/event/controls/asked-questions", "User Details"},
                {"engagement-hub/b2b-meeting-slots", "Single Slot Duration"},
                {"engagement-hub/agenda-setting", "Agenda Title Message"},
                {"engagement-hub/floorplan-setting", "Floor Plan Title Message"},
                {"engagement-hub/social-wall", ""},
                {"engagement-hub/photobooth-setting", ""},
                {"engagement-hub/picbot-setting", ""},
                {"engagement-hub/gallery/gallery", "Media Type"},
                {"engagement-hub/leaderboard-config", "Points"},
                {"engagement-hub/digital-certificate", ""}
        });
    }

    // Behind Home, the side menu, FAQs, Resource Center, Infodesk, Travel Desk, Notifications and the login messages
    @Test
    public void verifyHomeMenuAndSupportPages() {

        check(new String[][]{
                {"help-desk-hub/faqs", "Description"},
                {"help-desk-hub/event/controls/document", ""},
                {"help-desk-hub/guide/controls/document", ""},
                {"help-desk-hub/tips", ""},
                {"help-desk-hub/sos-contacts/all", ""},
                {"travel-hub/passport", "Visa Status"},
                {"notifications-hub/app-push-notifications", "Category"},
                {"launch-screen/event-basic", "Event Name"},
                {"launch-screen/event-location", ""},
                {"launch-screen/banners/home_banner", ""},
                {"launch-screen/welcome-content", "Welcome Title"},
                {"event/app-navigation", "App Menu Label"},
                {"system-message/login-signup", "Invalid OTP"}
        });
    }

    // Reports about what the users did in the web app
    @Test
    public void verifyReportPages() {

        check(new String[][]{
                {"analytics/leaderboard", "Points"},
                {"analytics/meeting-scheduled", "Meeting Status"},
                {"analytics/chat-connections", "Receiver Name"},
                {"analytics/contact-card-scanned", "Receiver Name"},
                {"analytics/feeds", "Total Reaction"},
                {"analytics/favourites/user", ""},
                {"analytics/auditorium-feedbacks", "Attempt Questions"},
                {"analytics/booked-seats", ""},
                {"analytics/user-quiz-report", ""},
                {"analytics/certificate-downloads", ""}
        });
    }
}
