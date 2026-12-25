package com.Page.organiser;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import com.Page.App_Page;
import com.Page.Login_Page;
import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

/*
 * Login of the organiser panel (the site where the event is set up).
 *
 * Every OTP login sends the organiser an email, so the login is kept in
 * .saved-logins/organiser and reused. The panel renews it every 15 minutes;
 * Organiser_Page saves it again after every page, so it stays usable.
 */
public class OrganiserLogin_Page {

    private static final Path LOGIN_FILE = Path.of(System.getProperty("user.dir"), ".saved-logins", "organiser");

    // After one refused OTP the panel is not tried again in this run
    private static boolean refused;

    private final WebDriver driver;
    private final WaitUtils wait;

    private final @NonNull By EMAIL = By.id("email");

    private final @NonNull By NEXT = By.cssSelector("#emailForm button[type=submit]");

    private final @NonNull By OTP_BOXES = By.cssSelector("input.ops-otp-box");

    // The menu, only there for somebody who is logged in
    static final @NonNull By MENU = By.cssSelector("a[href*='/ops/user-hub/attendees']");

    public OrganiserLogin_Page(WebDriver driver) {

        this.driver = driver;
        this.wait = new WaitUtils(driver);
    }

    // Address of a panel page, e.g. "webinar-hub/speakers"
    static @NonNull String address(String page) {

        return ConfigReader.getProperty("organiser_url").replaceAll("/ops/.*", "/ops/") + page;
    }

    public void login() {

        String url = ConfigReader.getProperty("organiser_url");

        if (!url.contains("staging")) {
            throw new IllegalStateException("The organiser tests run on staging only. Check organiser_url: " + url);
        }

        driver.get(url);

        if (restoreLogin()) {
            System.out.println("Reused the saved organiser login.");
            return;
        }

        loginWithOtp();
        saveLogin(driver);
    }

    private boolean isLoggedIn() {

        driver.get(address("user-hub/attendees"));

        if (!wait.isVisible(MENU, 20)) {
            return false;
        }

        // With an expired login the menu still shows for a moment, but without
        // the role of the user: "Dreamcast 2026 CMS ()" instead of "CMS (admin)"
        for (int i = 0; i < 10; i++) {

            if (driver.findElement(By.tagName("body")).getText().matches("(?s).*CMS \\(\\w+\\).*")) {
                return true;
            }
            App_Page.sleep(1000);
        }

        return false;
    }

    private boolean restoreLogin() {

        if (!Files.exists(LOGIN_FILE)) {
            return false;
        }

        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(LOGIN_FILE))) {
            new Login_Page(driver).pasteSession((Login_Page.Session) in.readObject());
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            System.out.println("The saved organiser login could not be read: " + e);
            return false;
        }

        // Look twice: a slow page must not cost a new OTP
        return isLoggedIn() || isLoggedIn();
    }

    private void loginWithOtp() {

        if (refused) {
            throw new IllegalStateException("The organiser panel refused the OTP earlier in this run.");
        }

        driver.manage().deleteAllCookies();
        driver.get(ConfigReader.getProperty("organiser_url"));

        wait.waitForVisible(EMAIL).sendKeys(ConfigReader.getProperty("organiser_username"));
        wait.safeClick(NEXT);

        String otp = ConfigReader.getProperty("organiser_otp");
        List<WebElement> boxes = wait.waitForVisibleCount(OTP_BOXES, otp.length());

        for (int i = 0; i < otp.length(); i++) {
            boxes.get(i).sendKeys(String.valueOf(otp.charAt(i)));
        }

        // The panel does not always sign in by itself after the last digit
        By verify = By.xpath("//button[contains(normalize-space(),'Verify & Sign In')]");
        App_Page.sleep(1500);

        if (WaitUtils.currentUrl(driver).contains("begin-adventure") && wait.isVisible(verify, 2)) {
            wait.jsClick(verify);
        }

        for (int i = 0; i < 40 && WaitUtils.currentUrl(driver).contains("begin-adventure"); i++) {
            App_Page.sleep(500);
        }

        if (WaitUtils.currentUrl(driver).contains("begin-adventure") || !isLoggedIn()) {
            refused = true;
            throw new IllegalStateException("The organiser panel did not accept the login. Check organiser_otp in config.properties.");
        }

        System.out.println("Logged in to the organiser panel with OTP.");
    }

    // Keeps the login as it is now for the next test or run
    static void saveLogin(WebDriver driver) {

        try {
            Login_Page.Session session = new Login_Page(driver).copySession();

            // Without its login cookies the copy would be worthless
            if (session.cookies().stream().noneMatch(cookie -> cookie.getName().contains("org_refresh_token"))) {
                return;
            }

            Files.createDirectories(LOGIN_FILE.getParent());

            try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(LOGIN_FILE))) {
                out.writeObject(session);
            }
        } catch (IOException e) {
            System.out.println("The organiser login could not be kept: " + e);
        }
    }
}
