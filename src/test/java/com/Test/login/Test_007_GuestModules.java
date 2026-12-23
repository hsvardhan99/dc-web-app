package com.Test.login;

import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Listeners.RetryAnalizer;
import com.Page.Module_Page;
import com.Utils.AppNames;

// Opens the modules that a guest can use. No login needed.
public class Test_007_GuestModules extends Base {

    // Each line: page address, page title, then the tabs on that page.
    // To add a module, just add a line.
    private final String[][] MODULES = {
            {"directory/exhibitors", AppNames.EXHIBITORS, "AI Matches"},
            {"sessions", "Sessions", "All Sessions", "AI Recommended"},
            {"sponsors", AppNames.PARTNERS},
            {"faqs", "Helpdesk", "FAQs", "Contact Us", "Support Chat"},
            {"directory/networking", "Networking", "AI Matches"},
            {"resourceCenter", "Resource Center"},
            {"directory/speakers", "Speakers"},
            {"pages/social-wall", "Social Wall"},
            {"pages/floor-plan", "Floor Plan"},
            {"near-by-attractions", "Nearby Attractions"},
            {"agenda", "Agenda"},
            {"info/info", "Infodesk", "About", "User Guide", "Do's & Don'ts"}
    };

    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifyGuestModules() {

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

        // Production also shows a guest these two tabs; staging does not
        if (!AppNames.STAGING) {
            modulePage.openModule("sessions");
            softAssert.assertTrue(modulePage.isTabShown("My Bookings"), "Sessions is missing the tab: My Bookings");
            softAssert.assertTrue(modulePage.isTabShown("My Favourites"), "Sessions is missing the tab: My Favourites");
        }

        softAssert.assertAll();
    }
}
