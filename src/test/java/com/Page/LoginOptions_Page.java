package com.Page;

import java.util.List;

import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

/*
 * The other ways to log in, besides the email OTP (see Login_Page):
 * password, magic link, and "Forgot Password?" with its reset page.
 */
public class LoginOptions_Page {

    public static final String PASSWORD_LOGIN = "onboarding/login";
    public static final String OTP_LOGIN = "onboarding/login/by/otp";
    public static final String MAGIC_LINK = "onboarding/login/by/magic-link";
    public static final String FORGOT_PASSWORD = "password-assistance/forgot";
    public static final String RESET_PASSWORD = "forgot-password/";

    private final WebDriver driver;
    private final WaitUtils wait;

    // Red messages under the boxes
    private final @NonNull By ERRORS = By.xpath("//*[contains(@class,'text-danger')][normalize-space()]");

    public LoginOptions_Page(WebDriver driver) {

        this.driver = driver;
        this.wait = new WaitUtils(driver);
    }

    // Opens the page and waits for its first box
    public void open(String path) {

        driver.get(ConfigReader.getPageUrl("/" + path));

        wait.waitForVisible(By.xpath("//input"));
    }

    // Box names: email, password, new_password, confirm_new_password
    public void type(String box, String value) {

        wait.clearAndType(By.name(box), value);
    }

    // What kind of box it is: "password" hides what is typed
    public String getBoxType(String box) {

        return WaitUtils.attribute(wait.waitForVisible(By.name(box)), "type");
    }

    public void clickButton(String label) {

        wait.safeClick(By.xpath("//button[normalize-space()=" + Module_Page.text(label) + "]"));
    }

    public void clickLink(String label) {

        wait.safeClick(By.xpath("//a[normalize-space()=" + Module_Page.text(label) + "]"));
    }

    public String getLinkAddress(String label) {

        return WaitUtils.attribute(wait.waitForVisible(
                By.xpath("//a[normalize-space()=" + Module_Page.text(label) + "]")), "href");
    }

    // True when this red message is shown
    public boolean isErrorShown(String message) {

        return wait.isVisible(By.xpath("//*[contains(@class,'text-danger')][normalize-space()="
                + Module_Page.text(message) + "]"), 8);
    }

    // All red messages shown now (for the report)
    public List<String> getErrors() {

        return driver.findElements(ERRORS).stream()
                .filter(WebElement::isDisplayed)
                .map(e -> e.getText().trim())
                .toList();
    }
}
