package com.Test.login;

import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.App_Page;
import com.Page.LoginOptions_Page;
import com.Page.Login_Page;
import com.Page.Module_Page;
import com.Utils.WaitUtils;

/*
 * The other login screens: password, magic link, forgot and reset password.
 *
 * Only empty and wrong input is sent. No real email is used, so nobody gets
 * an email and no password is changed.
 */
public class Test_054_LoginOptions extends Base {

    private static final String EMAIL_REQUIRED = "The email address field is required.";
    private static final String EMAIL_INVALID = "The email address must be a valid email.";

    // Positive: the password screen has its boxes, and its links open the other screens
    @Test
    public void verifyPasswordLoginScreenAndLinks() {

        LoginOptions_Page page = new LoginOptions_Page(driver);
        SoftAssert softAssert = new SoftAssert();

        page.open(LoginOptions_Page.PASSWORD_LOGIN);

        softAssert.assertEquals(page.getBoxType("password"), "password", "The password can be read while typing.");
        softAssert.assertTrue(page.getLinkAddress("SignUp").startsWith("https://"), "SignUp has no safe address.");

        String[][] links = {
                {"Forgot Password?", LoginOptions_Page.FORGOT_PASSWORD},
                {"Login with OTP", LoginOptions_Page.OTP_LOGIN},
                {"Login with Magic Link", LoginOptions_Page.MAGIC_LINK}
        };

        for (String[] link : links) {

            page.open(LoginOptions_Page.PASSWORD_LOGIN);
            page.clickLink(link[0]);

            softAssert.assertTrue(new Module_Page(driver).isUrlContaining(link[1]),
                    "'" + link[0] + "' opened " + driver.getCurrentUrl());
        }

        softAssert.assertAll();
    }

    // Negative: empty boxes, a wrong email and a short password are refused
    @Test
    public void verifyPasswordLoginRefusesWrongInput() {

        LoginOptions_Page page = new LoginOptions_Page(driver);
        SoftAssert softAssert = new SoftAssert();

        page.open(LoginOptions_Page.PASSWORD_LOGIN);

        page.clickButton("Login");
        checkError(softAssert, page, EMAIL_REQUIRED);
        checkError(softAssert, page, "The password field is required.");

        page.type("email", "plainword");
        page.type("password", "x");
        page.clickButton("Login");
        checkError(softAssert, page, EMAIL_INVALID);
        checkError(softAssert, page, "The password must be at least 6 characters.");

        softAssert.assertFalse(new Login_Page(driver).hasLoginToken(), "Wrong input logged the user in.");
        softAssert.assertAll();
    }

    // Negative: magic link and forgot password refuse an empty or wrong email
    @Test
    public void verifyMagicLinkAndForgotPasswordRefuseWrongEmail() {

        LoginOptions_Page page = new LoginOptions_Page(driver);
        SoftAssert softAssert = new SoftAssert();

        String[][] screens = {
                {LoginOptions_Page.MAGIC_LINK, "Login by Magic Link"},
                {LoginOptions_Page.FORGOT_PASSWORD, "Submit"}
        };

        for (String[] screen : screens) {

            page.open(screen[0]);

            page.clickButton(screen[1]);
            checkError(softAssert, page, EMAIL_REQUIRED);

            page.type("email", "plainword");
            page.clickButton(screen[1]);
            checkError(softAssert, page, EMAIL_INVALID);
        }

        softAssert.assertAll();
    }

    // Negative: the reset page refuses empty passwords and two different ones
    @Test
    public void verifyResetPasswordRefusesWrongInput() {

        LoginOptions_Page page = new LoginOptions_Page(driver);
        SoftAssert softAssert = new SoftAssert();

        // "bad-token" belongs to nobody, so no password can change
        page.open(LoginOptions_Page.RESET_PASSWORD + "bad-token");

        softAssert.assertEquals(page.getBoxType("new_password"), "password", "The new password can be read.");

        page.clickButton("Submit");
        checkError(softAssert, page, "The new password field is required.");
        checkError(softAssert, page, "The confirm password field is required.");

        page.type("new_password", "Abcdef@1");
        page.type("confirm_new_password", "Different@1");
        page.clickButton("Submit");

        App_Page.sleep(1500);
        softAssert.assertTrue(page.getErrors().stream().anyMatch(e -> e.contains("match")),
                "Two different passwords were not refused. Messages: " + page.getErrors());

        softAssert.assertAll();
    }

    // Negative: login links with a made-up code do not log anyone in
    @Test
    public void verifyMadeUpLoginLinksDoNotLogIn() {

        SoftAssert softAssert = new SoftAssert();

        for (String link : new String[] {"onboarding/access-dashboard/bad-token",
                "onboarding/magic-access/bad-token", "onboarding/login/by/linkedin/bad-code"}) {

            new Module_Page(driver).openModule(link);
            App_Page.sleep(5000); // time for the server to answer

            softAssert.assertFalse(new Login_Page(driver).hasLoginToken(), link + " logged someone in.");
            System.out.println(link + " -> " + WaitUtils.currentUrl(driver));
        }

        softAssert.assertAll();

        Assert.assertFalse(new Login_Page(driver).isLoggedIn(), "My Profile opened after a made-up login link.");
    }

    private void checkError(SoftAssert softAssert, LoginOptions_Page page, String message) {

        softAssert.assertTrue(page.isErrorShown(message),
                "Missing message: " + message + " Shown: " + page.getErrors());
    }
}
