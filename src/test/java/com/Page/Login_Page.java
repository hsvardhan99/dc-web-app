package com.Page;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.Cookie;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

public class Login_Page {

    private WebDriver driver;
    private WaitUtils wait;

    // ============================================================
    // SAVED LOGIN
    // ============================================================

    /*
     * The server sends only one OTP about every 30 seconds per email.
     * When tests log in back to back, the next OTP request is refused
     * and the app silently stays on the email screen.
     *
     * So after the first real login we keep the session here, and
     * later tests in the same run reuse it instead of asking for a
     * new OTP. The app keeps its login in localStorage (and cookies).
     */
    // A browser's login: its localStorage and cookies.
    // One is saved per email, so two users can each reuse their own.
    public record Session(Map<String, String> storage, Set<Cookie> cookies) implements Serializable {}

    private static final String OTP_REFUSED = "The app refused the OTP in config.properties"
            + " (wrong OTP, or the user is not registered on this site): ";

    private static final Map<String, Session> savedLogins = new HashMap<>();

    /*
     * Every OTP login sends the user an email. So the logins are also kept in
     * this folder, and the next run starts with them. It is never committed:
     * a saved login gives access to the account.
     */
    private static final Path LOGIN_FOLDER = Path.of(System.getProperty("user.dir"), ".saved-logins");

    // The browser that holds the newest login of each email
    private static final Map<String, WebDriver> loginOwners = new HashMap<>();

    // Emails whose OTP the app refused in this run. They are not tried again,
    // so a wrong OTP in config.properties cannot lock the account.
    private static final Set<String> refusedLogins = new HashSet<>();

    // How long to keep asking for an OTP while the server says "wait"
    private static final int OTP_REQUEST_TIMEOUT_SECONDS = 90;

    // ============================================================
    // LOCATORS
    // ============================================================

    private final @NonNull By MY_PROFILE =
            By.xpath("//a[contains(normalize-space(.),'My Profile')]");

    private final @NonNull By LOGIN_BUTTON =
            By.xpath("//button[normalize-space()='Login']");

    private final @NonNull By EMAIL =
            By.xpath("//input[@id='loginbyotp-email']");

    private final @NonNull By NEXT_BUTTON =
            By.xpath("//button[normalize-space()='Next']");

    // The 6 single-digit OTP boxes
    private final @NonNull By OTP_FIELDS =
            By.xpath("//input[@maxlength='1' and @inputmode='numeric']");

    private final @NonNull By SIGN_IN =
            By.xpath("//button[normalize-space()='Sign In']");

    // Red message under the email box, e.g. "The email address field is required."
    private final @NonNull By EMAIL_ERROR =
            By.xpath("//form//*[contains(@class,'text-danger')]");

    // Dark pop-up message, e.g. "Invalid or expired OTP. ..."
    private final @NonNull By TOAST =
            By.xpath("//div[contains(@class,'toast') and contains(@class,'show')]");

    // Only shown to a logged-in user (the gear icon on My Profile)
    private final @NonNull By PROFILE_SETTINGS_LINK =
            By.xpath("//a[@href='/eapp/profile/settings']");

    private final @NonNull By LOGOUT =
            By.xpath("//section[contains(@class,'wrapper')]//*[contains(@class,'text-danger')][normalize-space()='Logout']");

    // "Logout? Are you sure you want to Logout." dialog
    private final @NonNull By CONFIRM_LOGOUT =
            By.xpath("//div[contains(@class,'modal') and contains(@class,'show')]//button[normalize-space()='Yes, Logout']");

    private final @NonNull By CANCEL_LOGOUT =
            By.xpath("//div[contains(@class,'modal') and contains(@class,'show')]//button[normalize-space()='Cancel']");

    private final @NonNull By LOGIN_REQUIRED_POPUP =
            By.xpath("//h3[normalize-space()='Login Required']");

    // ============================================================
    // CONSTRUCTOR
    // ============================================================

    public Login_Page(WebDriver driver) {

        this.driver = driver;

        this.wait = new WaitUtils(driver);
    }

    // ============================================================
    // OPEN THE LOGIN SCREEN
    // ============================================================

    public void clickMyProfile() {

        wait.waitForPageLoad();

        wait.safeClick(MY_PROFILE);
    }

    public void clickLogin() {

        wait.safeClick(LOGIN_BUTTON);
    }

    // My Profile -> Login: shows the email box
    public void openLoginScreen() {

        clickMyProfile();

        clickLogin();

        wait.waitForVisible(EMAIL);
    }

    // ============================================================
    // EMAIL
    // ============================================================

    public void enterEmail(String email) {

        wait.clearAndType(EMAIL, email);
    }

    public void clickNext() {

        wait.safeClick(NEXT_BUTTON);
    }

    public String getEmailError() {

        return wait.isVisible(EMAIL_ERROR)
                ? driver.findElement(EMAIL_ERROR).getText().trim()
                : "";
    }

    /*
     * Enters the email and clicks Next until the OTP boxes appear.
     * If the server asks us to wait (rate limit), it shows nothing,
     * so we simply try again every few seconds.
     */
    public void requestOtp(String email) {

        enterEmail(email);

        long deadline = System.currentTimeMillis()
                + OTP_REQUEST_TIMEOUT_SECONDS * 1000L;

        while (true) {

            clickNext();

            if (isOtpScreenShown()) {
                return;
            }

            if (System.currentTimeMillis() > deadline) {

                throw new IllegalStateException(
                        "The OTP screen did not appear after "
                        + OTP_REQUEST_TIMEOUT_SECONDS
                        + " seconds. The server may be limiting OTP requests."
                );
            }

            System.out.println("OTP not sent yet (server asked to wait). Trying again...");

            pause(5);
        }
    }

    public boolean isOtpScreenShown() {

        return wait.isVisibleCount(OTP_FIELDS, 6, 8);
    }

    // ============================================================
    // OTP
    // ============================================================

    public void enterOTP(String otp) {

        if (otp == null || otp.trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "OTP cannot be null or empty."
            );
        }

        String otpValue = otp.trim();

        List<WebElement> fields =
                wait.waitForVisibleCount(OTP_FIELDS, otpValue.length());

        for (int i = 0; i < otpValue.length(); i++) {

            WebElement field = fields.get(i);

            wait.scrollIntoView(field);

            wait.waitForClickable(field);

            field.clear();

            field.sendKeys(String.valueOf(otpValue.charAt(i)));
        }
    }

    public void clickSignIn() {

        wait.safeClick(SIGN_IN);
    }

    public String getToastMessage() {

        return wait.isVisible(TOAST)
                ? driver.findElement(TOAST).getText().trim()
                : "";
    }

    private boolean isOtpRefused() {

        return driver.findElements(TOAST).stream()
                .anyMatch(toast -> toast.getText().contains("Invalid or expired OTP"));
    }

    // After several wrong OTPs the app locks the email for 5 minutes
    private boolean isLockedOut() {

        return driver.findElements(TOAST).stream()
                .anyMatch(toast -> toast.getText().contains("Too many failed attempts"));
    }

    // ============================================================
    // LOGIN STATE
    // ============================================================

    // True when the app has stored a login token
    public boolean hasLoginToken() {

        Object found = ((JavascriptExecutor) driver).executeScript(
                "return Object.keys(localStorage)"
                + ".some(k => k.endsWith(':webapp:token') && localStorage.getItem(k));"
        );

        return Boolean.TRUE.equals(found);
    }

    public void waitForLoginCompletion() {

        wait.until(d -> hasLoginToken()
                && !WaitUtils.currentUrl(d).contains("/onboarding/"));
    }

    // Opens My Profile and checks that it is not asking us to log in
    public boolean isLoggedIn() {

        openPage("profile/mine");

        return wait.isVisible(PROFILE_SETTINGS_LINK);
    }

    public boolean isLoginRequiredShown() {

        return wait.isVisible(LOGIN_REQUIRED_POPUP);
    }

    // ============================================================
    // LOGOUT (Profile Settings -> Logout)
    // ============================================================

    public void logout() {

        clickLogout();

        wait.safeClick(CONFIRM_LOGOUT);

        wait.until(d -> !hasLoginToken());
    }

    // Opens Profile Settings and clicks Logout, which asks "Are you sure?"
    public void clickLogout() {

        openPage("profile/settings");

        wait.safeClick(LOGOUT);

        wait.waitForVisible(CONFIRM_LOGOUT);
    }

    public void cancelLogout() {

        wait.safeClick(CANCEL_LOGOUT);

        wait.waitForInvisible(CANCEL_LOGOUT);
    }

    // ============================================================
    // COMPLETE LOGIN
    // ============================================================

    /*
     * Logs in with the OTP screen every time.
     * Use this when the test is about the login itself.
     */
    public void loginWithOtp(String email, String otp) {

        if (refusedLogins.contains(email)) {
            throw new IllegalStateException(OTP_REFUSED + email);
        }

        openLoginScreen();

        requestOtp(email);

        enterOTP(otp);

        clickSignIn();

        wait.until(d -> hasLoginToken() || isOtpRefused() || isLockedOut());

        // Not tried again in this run: every new try can make the lock last longer
        if (!hasLoginToken() && isLockedOut()) {
            refusedLogins.add(email);
            throw new IllegalStateException(
                    "The app locked this email after too many failed logins. Wait 5 minutes, then run again: " + email);
        }

        if (!hasLoginToken()) {
            refusedLogins.add(email);
            throw new IllegalStateException(OTP_REFUSED + email);
        }

        waitForLoginCompletion();

        loginOwners.put(email, driver);

        System.out.println("Logged in with OTP as: " + email);
    }

    /*
     * Logs in, reusing the session from an earlier test or run
     * when there is one. Use this when the test only needs a
     * logged-in user. The browser ends on the My Profile page.
     */
    public void login(String email, String otp) {

        if (!savedLogins.containsKey(email)) {
            readSavedLogin(email);
        }

        if (savedLogins.containsKey(email) && restoreSession(email)) {

            loginOwners.put(email, driver);

            System.out.println("Reused saved login for: " + email);
            return;
        }

        loginWithOtp(email, otp);

        saveSession(email);

        openPage("profile/mine");
    }

    // ============================================================
    // SESSION HELPERS
    // ============================================================

    private void saveSession(String email) {

        Session session = copySession();

        savedLogins.put(email, session);

        try {
            if (!Files.exists(LOGIN_FOLDER)) {
                Files.createDirectory(LOGIN_FOLDER);
                Files.setPosixFilePermissions(LOGIN_FOLDER, PosixFilePermissions.fromString("rwx------"));
            }

            try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(loginFile(email)))) {
                out.writeObject(session);
            }
        } catch (IOException | UnsupportedOperationException e) {
            System.out.println("The login could not be kept for the next run: " + e);
        }
    }

    // One file per site and user
    private static Path loginFile(String email) {

        String site = URI.create(ConfigReader.getProperty("url")).getHost();

        return LOGIN_FOLDER.resolve((site + "_" + email.toLowerCase()).replaceAll("[^a-z0-9.@_-]", "_"));
    }

    // Takes over the login kept by an earlier run, when there is one
    private static void readSavedLogin(String email) {

        if (!Files.exists(loginFile(email))) {
            return;
        }

        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(loginFile(email)))) {
            savedLogins.put(email, (Session) in.readObject());
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            System.out.println("The login kept by an earlier run could not be read: " + e);
        }
    }

    /*
     * Keeps this browser's login as the one later tests reuse for this email.
     * Call it after a test that logged the user in again elsewhere, which
     * ends every older session of that user (one session per user).
     */
    public void rememberSession(String email) {

        loginOwners.put(email, driver);

        saveSession(email);
    }

    /*
     * The app renews a login every 60 minutes, and the renewed one replaces the
     * saved copy. So every test ends by saving its login as it is now; otherwise
     * a long run would ask for a new OTP (and send an email) every hour.
     */
    public static void keepRenewedLogins(WebDriver browser) {

        for (Map.Entry<String, WebDriver> owner : loginOwners.entrySet()) {

            if (owner.getValue() != browser) {
                continue;
            }

            try {
                Login_Page page = new Login_Page(browser);

                if (page.hasLoginToken()) {
                    page.saveSession(owner.getKey());
                }
            } catch (Exception e) {
                System.out.println("The login could not be saved after the test: " + e.getMessage());
            }
        }

        loginOwners.values().removeIf(owner -> owner == browser);
    }

    // This browser's login as it is now (localStorage and cookies)
    @SuppressWarnings("unchecked")
    public Session copySession() {

        Map<String, String> storage = new HashMap<>((Map<String, String>)
                ((JavascriptExecutor) driver).executeScript(
                        "const s = {};"
                        + "for (const k of Object.keys(localStorage)) s[k] = localStorage.getItem(k);"
                        + "return s;"
                ));

        return new Session(storage, driver.manage().getCookies());
    }

    /*
     * Puts a copied login into this browser (which must already show the
     * app, so the cookies land on the right site). Does not check that the
     * login still works: call isLoggedIn() for that.
     */
    public void pasteSession(Session saved) {

        /*
         * The login itself is kept in httpOnly cookies named "__Host-...".
         * Browsers refuse such a cookie when a domain is given, so each
         * one is re-created without a domain (it then belongs to this site).
         */
        for (Cookie cookie : saved.cookies()) {

            Cookie hostOnly = new Cookie.Builder(cookie.getName(), cookie.getValue())
                    .path("/")
                    .isSecure(true)
                    .isHttpOnly(cookie.isHttpOnly())
                    .expiresOn(cookie.getExpiry())
                    .sameSite(cookie.getSameSite())
                    .build();

            try {
                driver.manage().addCookie(hostOnly);
            } catch (Exception e) {
                System.out.println("Could not restore cookie: " + cookie.getName());
            }
        }

        for (Map.Entry<String, String> item : saved.storage().entrySet()) {

            ((JavascriptExecutor) driver).executeScript(
                    "localStorage.setItem(arguments[0], arguments[1]);",
                    item.getKey(),
                    item.getValue()
            );
        }
    }

    private boolean restoreSession(String email) {

        pasteSession(savedLogins.get(email));

        // The app deletes the token of a dead login. If the token is still there,
        // the page was only slow: look once more before asking for a new OTP.
        if (isLoggedIn() || (hasLoginToken() && isLoggedIn())) {
            return true;
        }

        // The saved login stopped working (for example after a logout).
        System.out.println("Saved login no longer works. Logging in with OTP again.");

        ((JavascriptExecutor) driver).executeScript("localStorage.clear();");
        driver.manage().deleteAllCookies();
        savedLogins.remove(email);

        driver.get(ConfigReader.getProperty("url"));

        return false;
    }

    private void openPage(String page) {

        driver.get(ConfigReader.getPageUrl("/" + page));
    }

    private void pause(int seconds) {

        try {
            Thread.sleep(seconds * 1000L);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
