package com.Test.login;

import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Listeners.RetryAnalizer;
import com.Page.Module_Page;

public class Test_004_LoginRequired extends Base {

    // Modules a guest must not be able to use.
    // To add or remove a module, just edit this list.
    private final String[] MODULES = {
            "profile/mine",
            "my-meetings/confirmed",
            "badge/code",
            "favourite/attendees",
            "quiz",
            "event-poll/event",
            "feedback/event",
            "leaderboard",
            "travel/travel-desk",
            "event-feeds",
            "briefcase",
            "recommendations/attendees",
            "chat/users",
            "notifications/broadcast",
            "pages/picbot-ai",
            "pages/photo-booth",
            "profile/my-notes",
            "profile/settings"
    };

    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifyGuestIsAskedToLogin() {

        Module_Page modulePage =
                new Module_Page(driver);

        // SoftAssert checks every module, then reports all failures together.
        SoftAssert softAssert = new SoftAssert();

        for (String module : MODULES) {

            modulePage.openModule(module);

            softAssert.assertTrue(
                    modulePage.isLoginRequiredShown(),
                    "Login popup was not shown for: " + module
            );

            System.out.println("Checked: " + module);
        }

        softAssert.assertAll();
    }
}
