package com.Test.login;

import java.util.Objects;
import java.util.Map;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Rectangle;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.App_Page;
import com.Page.Leaderboard_Page;
import com.Page.Login_Page;
import com.Page.Login_Page.Session;
import com.Utils.ConfigReader;

/*
 * ONE USER, SEVERAL DEVICES OR BROWSERS
 *
 * Can the same email be logged in on more than one device at once?
 *
 * How the app works (seen on the live event, Dec 2026): ONE SESSION PER
 * USER. The newest OTP login wins; every older browser of that user is
 * signed out by itself within a few seconds and asks to log in again.
 * Two DIFFERENT users can of course be logged in at the same time.
 *
 * The "devices" are separate Chrome browsers, each with its own cookies:
 *
 *   desktop  a normal Chrome (the test's first browser)
 *   second   another normal Chrome
 *   third    one more, for the test over three devices
 *
 * The tests use user 2 (username2 / otp2 in config.properties). The first
 * device reuses the saved login; only the newer logins the tests are about
 * use an OTP, because each one emails the user. The server sends one OTP
 * about every 30 seconds per email, so a login may wait for its turn.
 *
 * At the end of each test the browser that is still logged in is kept as
 * the saved login, so later tests can reuse it without a new OTP.
 */
public class Test_053_MultiDeviceLogin extends Base {

    // How long an older device may take to notice it was signed out
    private static final int SIGN_OUT_SECONDS = 30;

    // How long a device that must stay logged in is watched
    private static final int WATCH_SECONDS = 15;

    private final String email = ConfigReader.getProperty("username2");
    private final String otp = ConfigReader.getProperty("otp2");

    // ============================================================
    // HELPERS
    // ============================================================

    // The desktop is on the left half of the screen, next to the second device
    @Override
    protected Rectangle firstWindowArea() {

        return LEFT_HALF;
    }

    /*
     * A new browser (another "device"), showing the app on the right
     * half of the screen. A third device opens on top of the second.
     */
    private WebDriver openDevice() {

        WebDriver browser = openBrowser(RIGHT_HALF);

        openApplication(browser);

        return browser;
    }

    /*
     * The device that is logged in before the test really starts. It reuses the
     * saved login, because every OTP login sends the user an email.
     */
    private void useSavedLogin(WebDriver browser) {

        new Login_Page(browser).login(email, otp);
    }

    // A new login on a device: this is what the tests are about
    private void logInWithOtp(WebDriver browser, String asEmail) {

        new Login_Page(browser).loginWithOtp(asEmail, otp);
    }

    /*
     * True when the browser loses its login within the time: the app
     * removes its login token by itself, and My Profile then asks to log in.
     */
    private boolean isSignedOutWithin(WebDriver browser, int seconds) {

        Login_Page login = new Login_Page(browser);

        long end = System.currentTimeMillis() + seconds * 1000L;

        while (login.hasLoginToken() && System.currentTimeMillis() < end) {
            App_Page.sleep(1000);
        }

        if (login.hasLoginToken()) {
            // Not noticed by itself: a reload makes the page ask the server again
            browser.navigate().refresh();
            App_Page.sleep(4000);
        }

        return !login.isLoggedIn();
    }

    // True when the browser is still logged in after watching it for a while
    private boolean staysLoggedIn(WebDriver browser, int seconds) {

        Login_Page login = new Login_Page(browser);

        long end = System.currentTimeMillis() + seconds * 1000L;

        while (System.currentTimeMillis() < end) {
            if (!login.hasLoginToken()) {
                return false;
            }
            App_Page.sleep(1000);
        }

        browser.navigate().refresh();
        App_Page.sleep(3000);

        return login.isLoggedIn();
    }

    // "Name | Email : x@y" from My Profile, to tell which account a browser is in
    private String whoIsLoggedIn(WebDriver browser) {

        App_Page app = new App_Page(browser);

        app.open("profile/mine");

        String name = browser.findElement(By.xpath(
                "//section[contains(@class,'wrapper')]//h3[contains(@class,'ellipsis-1')]")).getText().trim();

        String page = app.pageText();

        int at = page.indexOf("Email :");
        String mail = at < 0 ? "" : page.substring(at + 7).trim().split("\\s+")[0];

        return name + " | " + mail.toLowerCase();
    }

    // Text the signed-out device shows (pop-up or toast), for the report
    private String whatTheDeviceShows(WebDriver browser) {

        App_Page app = new App_Page(browser);

        app.open("leaderboard");
        App_Page.sleep(2000);

        return (app.openPanelText() + " " + app.getToast(2)).trim();
    }

    // Keeps this browser's login for later tests
    private void keepLogin(WebDriver browser) {

        if (new Login_Page(browser).hasLoginToken()) {
            new Login_Page(browser).rememberSession(email);
        }
    }

    private String wrongOtp() {

        return otp.equals("111111") ? "222222" : "111111";
    }

    // ============================================================
    // POSITIVE
    // ============================================================

    /*
     * Positive: a user logged in on the desktop can log in with the same
     * email on a second device. The second device opens the same account (same name and
     * email) and can use the app (the Leaderboard opens).
     */
    @Test
    public void verifySameEmailCanLogInOnASecondDevice() {

        useSavedLogin(driver);

        String desktopAccount = whoIsLoggedIn(driver);

        WebDriver second = openDevice();

        logInWithOtp(second, email);

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(new Login_Page(second).isLoggedIn(), "The second device is not logged in with " + email + ".");

        String secondAccount = whoIsLoggedIn(second);

        System.out.println("Desktop: " + desktopAccount + "   Second device: " + secondAccount);

        softAssert.assertEquals(secondAccount, desktopAccount, "The second device opened a different account.");
        softAssert.assertTrue(secondAccount.endsWith(email.toLowerCase()), "The second device's profile shows another email: " + secondAccount);

        Leaderboard_Page leaderboard = new Leaderboard_Page(second);
        leaderboard.open();

        softAssert.assertNotNull(leaderboard.getMyRow(), "The second device cannot use the app (no 'You' row on the Leaderboard).");

        keepLogin(second);

        softAssert.assertAll();
    }

    /*
     * Positive: two DIFFERENT users can be logged in at the same time on
     * two browsers; neither signs the other out.
     */
    @Test
    public void verifyDifferentUsersStayLoggedInTogether() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        WebDriver second = openDevice();

        new Login_Page(second).login(email, otp);

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(staysLoggedIn(driver, WATCH_SECONDS), "User 1 was signed out when user 2 logged in elsewhere.");
        softAssert.assertTrue(staysLoggedIn(second, 5), "User 2 is not logged in on the second device.");

        softAssert.assertAll();
    }

    /*
     * Positive: after being signed out by a newer login, the first device
     * can log in again, and then it is the one that stays logged in.
     * Back and forth over three devices: desktop -> second -> third -> desktop.
     *
     * Negative: logging in on several devices never pays the "Login Only
     * once" leaderboard reward more than once (stays 100).
     */
    @Test
    public void verifyLatestLoginWinsAcrossThreeDevices() {

        WebDriver second = openDevice();
        WebDriver third = openDevice();

        SoftAssert softAssert = new SoftAssert();

        useSavedLogin(driver);
        logInWithOtp(second, email);

        softAssert.assertTrue(isSignedOutWithin(driver, SIGN_OUT_SECONDS), "Desktop still logged in after the second device logged in.");

        logInWithOtp(third, email);

        softAssert.assertTrue(isSignedOutWithin(second, SIGN_OUT_SECONDS), "Second device still logged in after the third device logged in.");
        softAssert.assertTrue(new Login_Page(third).isLoggedIn(), "The third device is not logged in.");

        // The desktop takes over again
        driver.get(ConfigReader.getProperty("url"));
        logInWithOtp(driver, email);

        softAssert.assertTrue(new Login_Page(driver).isLoggedIn(), "The desktop could not log in again after being signed out.");
        softAssert.assertTrue(isSignedOutWithin(third, SIGN_OUT_SECONDS), "Third device still logged in after the desktop logged in again.");
        softAssert.assertFalse(new Login_Page(second).isLoggedIn(), "The second device came back to life.");

        // Four logins, one Login reward
        Map<String, Integer> myPoints = new Leaderboard_Page(driver).getMyPoints();

        softAssert.assertEquals(Leaderboard_Page.earnedFrom(myPoints, Leaderboard_Page.LOGIN), 100,
                "The 'Login Only once' reward after logging in on 3 devices 4 times. My Points: " + myPoints);

        keepLogin(driver);

        softAssert.assertAll();
    }

    /*
     * Positive: logging out on one device and logging in on another works,
     * and the logout leaves no login behind on the first device.
     */
    @Test
    public void verifyLogoutOnOneDeviceThenLoginOnAnother() {

        WebDriver second = openDevice();

        useSavedLogin(second);

        new Login_Page(second).logout();

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertFalse(new Login_Page(second).hasLoginToken(), "The second device kept its login token after Logout.");
        softAssert.assertFalse(new Login_Page(second).isLoggedIn(), "The second device is still logged in after Logout.");

        logInWithOtp(driver, email);

        softAssert.assertTrue(staysLoggedIn(driver, WATCH_SECONDS), "The desktop could not stay logged in after the second device logged out.");

        keepLogin(driver);

        softAssert.assertAll();
    }

    /*
     * Positive: the email is not case-sensitive. Logging in on the second device as
     * MUKESH@... opens the same account as mukesh@... on the desktop (and,
     * being the same user, signs the desktop out).
     */
    @Test
    public void verifyEmailInCapitalsOpensTheSameAccount() {

        useSavedLogin(driver);

        String desktopAccount = whoIsLoggedIn(driver);

        WebDriver second = openDevice();

        logInWithOtp(second, email.toUpperCase());

        String secondAccount = whoIsLoggedIn(second);

        System.out.println("Lower case: " + desktopAccount + "   Capitals: " + secondAccount);

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertEquals(secondAccount, desktopAccount, "The email in capitals opened a different account.");
        softAssert.assertTrue(isSignedOutWithin(driver, SIGN_OUT_SECONDS),
                "The desktop stayed logged in: the capitals email was treated as another user.");

        keepLogin(second);

        softAssert.assertAll();
    }

    // ============================================================
    // NEGATIVE
    // ============================================================

    /*
     * Negative: once the same user logs in on a second device, the desktop is
     * signed out by itself (one session per user). It loses its login,
     * My Profile asks to log in, and the Leaderboard shows "Login Required"
     * instead of the user's data.
     */
    @Test
    public void verifyOlderDeviceIsSignedOutAfterNewLogin() {

        useSavedLogin(driver);

        WebDriver second = openDevice();

        logInWithOtp(second, email);

        SoftAssert softAssert = new SoftAssert();

        long start = System.currentTimeMillis();

        boolean signedOut = isSignedOutWithin(driver, SIGN_OUT_SECONDS);

        System.out.println("Desktop signed out: " + signedOut + " after " + (System.currentTimeMillis() - start) / 1000 + " s");

        softAssert.assertTrue(signedOut, "The desktop is still logged in after the same user logged in on a second device.");

        String shown = whatTheDeviceShows(driver);

        System.out.println("The signed-out desktop shows: " + shown);

        softAssert.assertTrue(shown.contains("Login Required"), "The signed-out desktop does not ask to log in: " + shown);

        Object rows = ((JavascriptExecutor) driver).executeScript("return document.querySelectorAll('#ranking li, #mypoints > div').length;");

        softAssert.assertEquals(((Number) Objects.requireNonNull(rows, "No row count")).intValue(), 0, "The signed-out desktop still shows the user's Leaderboard.");

        softAssert.assertTrue(staysLoggedIn(second, 5), "The second device, the newest login, is not logged in.");

        keepLogin(second);

        softAssert.assertAll();
    }

    /*
     * Negative (security): the login of a signed-out device is dead on the
     * server. Its cookies and storage, copied into a fresh browser, do not
     * log anyone in.
     */
    @Test
    public void verifySignedOutSessionCannotBeReused() {

        useSavedLogin(driver);

        Session oldDesktopLogin = new Login_Page(driver).copySession();

        WebDriver second = openDevice();

        logInWithOtp(second, email);

        Assert.assertTrue(isSignedOutWithin(driver, SIGN_OUT_SECONDS), "The desktop was not signed out by the second device's login.");

        // A fresh browser with the desktop's old login pasted in
        WebDriver copy = openDevice();

        new Login_Page(copy).pasteSession(oldDesktopLogin);

        copy.navigate().refresh();
        App_Page.sleep(3000);

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertFalse(new Login_Page(copy).isLoggedIn(), "The old desktop login still works when copied to another browser.");
        softAssert.assertTrue(staysLoggedIn(second, 5), "The second device was signed out by the copied old login.");

        keepLogin(second);

        softAssert.assertAll();
    }

    /*
     * Negative: a wrong OTP on a second device logs nobody in there and
     * does not sign out the device that is already logged in.
     */
    @Test
    public void verifyWrongOtpOnSecondDeviceKeepsFirstLoggedIn() {

        useSavedLogin(driver);

        WebDriver second = openDevice();

        Login_Page secondLogin = new Login_Page(second);

        secondLogin.openLoginScreen();
        secondLogin.requestOtp(email);
        secondLogin.enterOTP(wrongOtp());
        secondLogin.clickSignIn();

        String error = secondLogin.getToastMessage();

        System.out.println("Wrong OTP on the second device: " + error);

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(error.contains("Invalid or expired OTP"), "No error for the wrong OTP on the second device: " + error);
        softAssert.assertFalse(secondLogin.hasLoginToken(), "The second device was logged in with a wrong OTP.");
        softAssert.assertTrue(staysLoggedIn(driver, WATCH_SECONDS), "A wrong OTP on the second device signed the desktop out.");

        keepLogin(driver);

        softAssert.assertAll();
    }

    /*
     * Negative: only asking for an OTP on a second device (and never
     * entering it) does not sign out the device that is logged in.
     */
    @Test
    public void verifyUnfinishedLoginOnSecondDeviceKeepsFirstLoggedIn() {

        useSavedLogin(driver);

        WebDriver second = openDevice();

        Login_Page secondLogin = new Login_Page(second);

        secondLogin.openLoginScreen();
        secondLogin.requestOtp(email);

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(secondLogin.isOtpScreenShown(), "The second device did not get to the OTP screen.");
        softAssert.assertTrue(staysLoggedIn(driver, WATCH_SECONDS), "Asking for an OTP on the second device signed the desktop out.");
        softAssert.assertFalse(secondLogin.hasLoginToken(), "The second device is logged in without entering the OTP.");

        keepLogin(driver);

        softAssert.assertAll();
    }

    /*
     * Negative: an email with spaces around it on a second device is either
     * refused with a message, or trimmed and opens the same account. It must
     * never open another account. When refused, the desktop stays logged in.
     */
    @Test
    public void verifyEmailWithSpacesOnSecondDevice() {

        useSavedLogin(driver);

        String desktopAccount = whoIsLoggedIn(driver);

        WebDriver second = openDevice();

        Login_Page secondLogin = new Login_Page(second);

        secondLogin.openLoginScreen();
        secondLogin.enterEmail("  " + email + "  ");
        ((JavascriptExecutor) second).executeScript(
                "[...document.querySelectorAll('button')].find(b => b.innerText.trim() === 'Next').click();");
        App_Page.sleep(4000);

        SoftAssert softAssert = new SoftAssert();

        if (secondLogin.isOtpScreenShown()) {

            // Trimmed: it must be the same account
            secondLogin.enterOTP(otp);
            secondLogin.clickSignIn();
            secondLogin.waitForLoginCompletion();

            softAssert.assertEquals(whoIsLoggedIn(second), desktopAccount, "The email with spaces opened another account.");

            keepLogin(second);

        } else {

            String error = secondLogin.getEmailError() + " " + secondLogin.getToastMessage();

            System.out.println("Email with spaces refused: " + error.trim());

            softAssert.assertFalse(error.isBlank(), "The email with spaces was refused without any message.");
            softAssert.assertFalse(secondLogin.hasLoginToken(), "The second device is logged in.");
            softAssert.assertTrue(staysLoggedIn(driver, 5), "The desktop was signed out.");

            keepLogin(driver);
        }

        softAssert.assertAll();
    }
}
