package com.Test.login;

import org.testng.Assert;
import org.testng.annotations.Test;

import com.Base.Base;
import com.Listeners.RetryAnalizer;
import com.Page.Login_Page;
import com.Utils.ConfigReader;

public class Test_001_Login extends Base {

    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifyLogin() {

        Login_Page loginPage =
                new Login_Page(driver);

        // Always use the OTP screen here: this test is about login itself
        loginPage.loginWithOtp(
                ConfigReader.getProperty("username"),
                ConfigReader.getProperty("otp")
        );

        Assert.assertTrue(
                loginPage.isLoggedIn(),
                "My Profile still asks to log in after signing in."
        );

        // Later tests reuse this login instead of asking for a new OTP
        loginPage.rememberSession(ConfigReader.getProperty("username"));

        System.out.println(
                "Login completed successfully."
        );
    }
}