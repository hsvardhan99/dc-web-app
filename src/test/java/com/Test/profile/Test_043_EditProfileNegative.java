package com.Test.profile;

import java.nio.file.Path;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.App_Page;
import com.Page.EditProfile_Page;
import com.Page.Login_Page;
import com.Utils.ConfigReader;
import com.Utils.TestFiles;
import com.Utils.WaitUtils;

/*
 * Negative scenarios for Edit Profile: values the app must refuse.
 *
 * Step 1 of Edit Profile takes anything; the check happens on
 * "Save Changes" in step 2. Each test tries one bad value, checks that it
 * is refused and that the saved profile did not change. If a bad value is
 * saved after all, the test fails and puts the original value back.
 */
public class Test_043_EditProfileNegative extends Base {

    private static final String PANEL = "const p=[...document.querySelectorAll('.offcanvas.show')].pop();";

    private EditProfile_Page profile;
    private App_Page app;

    private void login() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        profile = new EditProfile_Page(driver);
        app = new App_Page(driver);
    }

    private Object js(@NonNull String script, @Nullable Object @NonNull ... args) {

        return ((JavascriptExecutor) driver).executeScript(script, args);
    }

    private void type(String field, String value) {

        switch (field) {
            case "mobile" -> profile.enterMobile(value);
            case "website" -> profile.enterWebsite(value);
            case "linkedin" -> profile.enterLinkedIn(value);
            default -> throw new IllegalArgumentException(field);
        }
    }

    // Next, then Save Changes. Returns the error messages and toast shown.
    private String save() {

        profile.clickNext();
        App_Page.sleep(1500);

        js(PANEL + " [...p.querySelectorAll('button')].filter(b => b.offsetParent)"
                + ".find(b => b.innerText.trim() === 'Save Changes').click();");

        String toast = app.getToast(6);
        App_Page.sleep(1500);

        Object errors = js("return [...document.querySelectorAll('.offcanvas.show .text-danger, .offcanvas.show .invalid-feedback')]"
                + ".filter(e => e.offsetParent).map(e => e.innerText.trim()).filter(t => t).join(' | ');");

        return errors + (toast.isBlank() ? "" : " ## toast: " + toast);
    }

    /*
     * Tries a bad value for one field. It must be refused with a message,
     * and the saved value must stay the same.
     */
    private void tryBadValue(@NonNull String field, String bad, String expectedError, SoftAssert softAssert) {

        profile.openEditProfile();

        String original = profile.getFieldValue(field);

        try {
            type(field, bad);

            String shown = save();

            System.out.println(field + " = '" + bad + "': " + shown);

            softAssert.assertTrue(shown.contains(expectedError) || shown.toLowerCase().contains("valid"),
                    field + " '" + bad + "' gave no error. Shown: " + shown);
            softAssert.assertFalse(shown.toLowerCase().contains("success"),
                    field + " '" + bad + "' was saved: " + shown);

            profile.reopenEditProfile();

            softAssert.assertEquals(profile.getFieldValue(field), original, field + " '" + bad + "' was stored.");

        } finally {

            // Put the original back if the bad value got through
            profile.openEditProfile();

            if (!profile.getFieldValue(field).equals(original)) {
                type(field, original);
                System.out.println("Restoring " + field + ": " + save());
            }
        }
    }

    // Negative: a mobile number with letters is refused
    @Test
    public void verifyMobileWithLettersIsRefused() {

        login();

        SoftAssert softAssert = new SoftAssert();

        tryBadValue("mobile", "98765abcde", "valid mobile", softAssert);

        softAssert.assertAll();
    }

    // Negative: a mobile number must have 6 to 14 digits (boundaries 5 and 15)
    @Test
    public void verifyMobileLengthLimits() {

        login();

        SoftAssert softAssert = new SoftAssert();

        tryBadValue("mobile", "98765", "valid mobile", softAssert);
        tryBadValue("mobile", "987654321012345", "valid mobile", softAssert);

        softAssert.assertAll();
    }

    // Negative: a website and a LinkedIn link that are not web addresses are refused
    @Test
    public void verifyInvalidLinksAreRefused() {

        login();

        SoftAssert softAssert = new SoftAssert();

        tryBadValue("website", "not a web address", "valid", softAssert);
        tryBadValue("linkedin", "salesforce linkedin", "valid", softAssert);

        softAssert.assertAll();
    }

    /*
     * Negative: a file that is not a picture (a PDF) is not taken as the
     * profile photo. The photo stays as it was.
     */
    @Test
    public void verifyNonImageFileIsNotUsedAsPhoto() {

        login();

        profile.openEditProfile();

        String before = profile.getPhotoInEditProfile();

        Path pdf = TestFiles.salesforcePdf("salesforce-not-a-photo", "Salesforce Dreamforce brochure");

        WaitUtils wait = new WaitUtils(driver);

        By file = By.xpath("//div[contains(concat(' ', normalize-space(@class), ' '), ' offcanvas ')"
                + " and contains(concat(' ', normalize-space(@class), ' '), ' show ')][.//input[@id='position']]"
                + "//div[contains(@class,'dropdown-menu')]/input[@type='file']");

        String accept = String.valueOf(driver.findElement(file).getAttribute("accept"));

        SoftAssert softAssert = new SoftAssert();

        try {
            driver.findElement(file).sendKeys(pdf.toAbsolutePath().toString());

            String toast = app.getToast(6);
            boolean cropShown = wait.isVisible(By.xpath("//button[normalize-space()='Crop & Save']"), 4);

            System.out.println("Photo input accepts '" + accept + "'; PDF chosen: toast='" + toast + "', crop tool shown: " + cropShown);

            softAssert.assertFalse(cropShown, "A PDF was opened in the photo crop tool.");

            profile.openEditProfile();

            softAssert.assertEquals(profile.getPhotoInEditProfile(), before, "A PDF changed the profile photo.");

        } finally {

            profile.openEditProfile();

            if (before.isEmpty() && !profile.getPhotoInEditProfile().isEmpty()) {
                profile.removePhoto();
            }
        }

        softAssert.assertAll();
    }
}
