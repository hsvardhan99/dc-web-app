package com.Test.crossmodule;

import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.Login_Page;
import com.Page.Module_Page;
import com.Utils.AppNames;
import com.Utils.ConfigReader;

/*
 * Every module that has tabs (sub-modules). Each tab is clicked, then
 * the test checks that:
 *   - the tab is selected and the address is right
 *   - the tab shows its content, or an empty-state message such as
 *     "No Data Found!" (the "no result" case). A blank tab fails.
 *
 * Each line of a table: tab name, part of the address, then texts that
 * show the tab worked (any one is enough). Empty-state messages are
 * always accepted as well.
 */
public class Test_019_ModuleTabs extends Base {

    private Module_Page page;

    private void login() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        page = new Module_Page(driver);
    }

    private void checkTabs(String module, String title, String[][] tabs) {

        login();

        SoftAssert softAssert = new SoftAssert();

        page.openModule(module);

        softAssert.assertTrue(page.isTitleShown(title), "Page did not open: " + title);

        for (String[] tab : tabs) {

            page.clickTab(tab[0]);

            String where = title + " > " + tab[0];

            softAssert.assertTrue(page.isTabActive(tab[0]), where + ": the tab is not selected.");

            if (!tab[1].isEmpty()) {
                softAssert.assertTrue(page.isUrlContaining(tab[1]),
                        where + ": wrong address " + page.getCurrentUrl());
            }

            String[] expected = new String[tab.length - 2 + Module_Page.EMPTY_MESSAGES.length];

            System.arraycopy(tab, 2, expected, 0, tab.length - 2);
            System.arraycopy(Module_Page.EMPTY_MESSAGES, 0, expected, tab.length - 2, Module_Page.EMPTY_MESSAGES.length);

            boolean ok = page.isAnyTextShown(15, expected);

            String empty = page.getEmptyMessage();

            System.out.println(where + " -> " + (empty.isEmpty() ? "has content" : "empty: " + empty));

            softAssert.assertTrue(ok, where + " shows neither content nor an empty message. Page: "
                    + page.getPageText().replaceAll("\\s+", " "));
        }

        softAssert.assertAll();
    }

    @Test
    public void verifyTravelDeskTabs() {

        checkTabs("travel/travel-desk", "Travel Desk", new String[][]{
                {"Flight Details", "flight-tickets", "Arrival Details", "PNR Number"},
                {"Cab Details", "cab-informations", "Pickup", "Driver"},
                {"Hotel Details", "hotels-informations", "Hotel Name", "Check-in"},
                {"Visa Details", "visa-informations", "Visa"},
                {"Passport Details", "passport-informations", "Passport Number"}
        });
    }

    @Test
    public void verifyLeaderboardTabs() {

        checkTabs("leaderboard", "Leaderboard", new String[][]{
                {"Leaderboard", "", "You"},
                {"Criteria", "", "Points"},
                {"My Points", "", "Points"}
        });
    }

    @Test
    public void verifyMyBadgeTabs() {

        checkTabs("badge/code", "My Badge", new String[][]{
                // with a camera the page shows the camera view; the tabs are always there
                {"Scan", "badge/scan", "Add Manually"},
                {"My Contacts", "badge/contacts", "Total Count"},
                {"My Code", "badge/code", "My Code"}
        });
    }

    @Test
    public void verifyHelpdeskTabs() {

        checkTabs("faqs", "Helpdesk", new String[][]{
                {"Contact Us", "/sos", "@"},
                {"Support Chat", "/support", "Your query will be resolved"},
                {"FAQs", "/faqs", "?"}
        });
    }

    @Test
    public void verifyInfodeskTabs() {

        checkTabs("info/info", "Infodesk", new String[][]{
                {"User Guide", "info/guide", "User Guide"},
                {"Do's & Don'ts", "info/dos-and-donts", "Don'ts"},
                {"About", "info/info", "About"}
        });
    }

    @Test
    public void verifyAiMatchesTabs() {

        checkTabs("recommendations/attendees", "AI Matches", new String[][]{
                {"Exhibitors", "recommendations/exhibitors", "Booth No."},
                {"Sessions", "recommendations/sessions", "Upcoming", "Live"},
                {"Attendees", "recommendations/attendees", "Dreamcast"}
        });
    }

    @Test
    public void verifyFavouritesTabs() {

        checkTabs("favourite/attendees", "Favourites", new String[][]{
                {"Sessions", "favourite/agenda", "Upcoming", "Live"},
                {"Exhibitors", "favourite/exhibitors", "Booth No."},
                {"Speakers", "favourite/speakers", "Speaker"},
                {"Attendees", "favourite/attendees", "User"}
        });
    }

    @Test
    public void verifySessionsTabs() {

        if (!AppNames.SESSIONS_HAVE_MY_TABS) {

            checkTabs("sessions", "Sessions", new String[][]{
                    {"AI Recommended", "sessions/ai", "Upcoming", "Live"},
                    {"All Sessions", "/sessions", "Day 1"}
            });
            return;
        }

        checkTabs("sessions", "Sessions", new String[][]{
                {"AI Recommended", "sessions/ai", "Upcoming", "Live"},
                {"My Bookings", "sessions/my-bookings", "Booked", "Requested"},
                {"My Favourites", "sessions/mine", "Upcoming", "Live"},
                {"All Sessions", "/sessions", "Day 1"}
        });
    }

    @Test
    public void verifyNotificationsTabs() {

        checkTabs("notifications/broadcast", "Notifications", new String[][]{
                {"Personal", "notifications/personal", "Mark all as read"},
                {"General", "notifications/broadcast", "General"}
        });
    }

    @Test
    public void verifyMyMeetingsTabs() {

        checkTabs("my-meetings/confirmed", "My Meetings", new String[][]{
                {"Invites", "my-meetings/invites", "Found"},
                {"Confirmed", "my-meetings/confirmed", "Found"}
        });
    }
}
