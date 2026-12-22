package com.Test.login;

import org.testng.Assert;
import org.testng.annotations.Test;

import com.Base.Base;
import com.Listeners.RetryAnalizer;
import com.Page.Login_Page;
import com.Utils.ConfigReader;

// Wrong input on the login screen. None of these tests should log in.
public class Test_009_LoginValidation extends Base {

    // Negative: Next with an empty email box
    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifyEmptyEmailIsRejected() {

        Login_Page loginPage = new Login_Page(driver);

        loginPage.openLoginScreen();

        loginPage.clickNext();

        Assert.assertEquals(
                loginPage.getEmailError(),
                "The email address field is required."
        );

        Assert.assertFalse(
                loginPage.isOtpScreenShown(),
                "The OTP screen opened without an email."
        );
    }

    // Negative: emails in the wrong format
    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifyInvalidEmailIsRejected() {

        Login_Page loginPage = new Login_Page(driver);

        loginPage.openLoginScreen();

        for (String email : new String[] {"plainword", "abc@", "abc@domain", "@dreamcast.co"}) {

            loginPage.enterEmail(email);

            loginPage.clickNext();

            Assert.assertEquals(
                    loginPage.getEmailError(),
                    "The email address must be a valid email.",
                    "Wrong or missing message for: " + email
            );
        }

        Assert.assertFalse(
                loginPage.isOtpScreenShown(),
                "The OTP screen opened for an invalid email."
        );
    }

    /*
     * Positive: a registered email opens the OTP screen.
     * Negative: a wrong OTP shows an error and does not log in.
     *
     * Only one wrong OTP is tried, so the account is never locked.
     */
    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifyWrongOtpIsRejected() {

        Login_Page loginPage = new Login_Page(driver);

        loginPage.openLoginScreen();

        loginPage.requestOtp(ConfigReader.getProperty("username"));

        Assert.assertTrue(
                loginPage.isOtpScreenShown(),
                "The OTP screen did not open for a registered email."
        );

        // Any 6 digits that differ from the real OTP
        String realOtp = ConfigReader.getProperty("otp");
        String wrongOtp = realOtp.equals("111111") ? "222222" : "111111";

        loginPage.enterOTP(wrongOtp);

        loginPage.clickSignIn();

        Assert.assertTrue(
                loginPage.getToastMessage().contains("Invalid or expired OTP"),
                "No error was shown for a wrong OTP."
        );

        Assert.assertFalse(
                loginPage.hasLoginToken(),
                "The user was logged in with a wrong OTP."
        );
    }
}
