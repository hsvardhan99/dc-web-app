package com.Test.login;

import org.testng.Assert;
import org.testng.annotations.Test;

import com.Base.Base;
import com.Listeners.RetryAnalizer;
import com.Page.Login_Page;
import com.Page.Module_Page;
import com.Utils.ConfigReader;

public class Test_010_Logout extends Base {

    /*
     * Positive: Logout removes the login.
     * Negative: after logging out, private pages ask to log in again.
     *
     * This test logs in with its own OTP, so logging out does not
     * affect the login that other tests reuse.
     */
    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifyLogout() {

        Login_Page loginPage = new Login_Page(driver);

        loginPage.loginWithOtp(
                ConfigReader.getProperty("username"),
                ConfigReader.getProperty("otp")
        );

        Assert.assertTrue(
                loginPage.isLoggedIn(),
                "Could not log in before testing logout."
        );

        loginPage.logout();

        Assert.assertFalse(
                loginPage.hasLoginToken(),
                "The login is still stored after Logout."
        );

        Module_Page modulePage = new Module_Page(driver);

        for (String page : new String[] {"profile/mine", "profile/settings", "badge/code"}) {

            modulePage.openModule(page);

            Assert.assertTrue(
                    modulePage.isLoginRequiredShown(),
                    "After Logout, " + page + " did not ask to log in."
            );
        }
    }

    // Negative: Cancel on "Are you sure?" keeps the user logged in
    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifyLogoutCanBeCancelled() {

        Login_Page loginPage = new Login_Page(driver);

        loginPage.login(
                ConfigReader.getProperty("username"),
                ConfigReader.getProperty("otp")
        );

        loginPage.clickLogout();

        loginPage.cancelLogout();

        Assert.assertTrue(
                loginPage.hasLoginToken(),
                "The login was removed even though Logout was cancelled."
        );

        Assert.assertTrue(
                loginPage.isLoggedIn(),
                "My Profile asks to log in after Logout was cancelled."
        );
    }
}
