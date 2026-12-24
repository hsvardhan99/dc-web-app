package com.Page;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.PageFactory;
import org.openqa.selenium.support.ui.Select;
import org.testng.Assert;
import org.testng.SkipException;

import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

public class EditProfile_Page {

    private WebDriver driver;
    private WaitUtils wait;

    // ============================================================
    // LOCATORS
    // ============================================================

    // Edit Profile: the pencil button next to the gear icon on My Profile
    private final @NonNull By EDIT_PROFILE =
            By.xpath("//a[@href='/eapp/profile/settings']/following-sibling::a[1]");

    // Designation
    @FindBy(xpath = "//input[@id='position']")
    private WebElement designation;

    // Company
    @FindBy(xpath = "//input[@id='company']")
    private WebElement companyName;

    // Country code
    @FindBy(xpath = "//select[@id='country_code']")
    private WebElement countryCode;

    // Mobile
    @FindBy(xpath = "//input[@id='mobile']")
    private WebElement mobileNumber;

    // Website
    @FindBy(xpath = "//input[@id='website']")
    private WebElement website;

    // Description
    @FindBy(xpath = "//textarea[@id='description']")
    private WebElement bioDescription;

    // Twitter
    @FindBy(xpath = "//input[@id='twitter']")
    private WebElement twitter;

    // Facebook
    @FindBy(xpath = "//input[@id='facebook']")
    private WebElement facebook;

    // LinkedIn
    @FindBy(xpath = "//input[@id='linkedin']")
    private WebElement linkedin;

    // Next button
    @FindBy(xpath = "//button[normalize-space()='Next']")
    private WebElement nextButton;

    // Interest checkboxes
    @FindBy(xpath = "//input[@type='checkbox']")
    private List<WebElement> interestCheckboxes;

    // Save Changes
    @FindBy(xpath = "//button[normalize-space()='Save Changes']")
    private WebElement saveChangesButton;

    // The 5 interests chosen in this run (used to check that they were saved)
    private List<String> chosenInterests = new ArrayList<>();

    // ============================================================
    // CONSTRUCTOR
    // ============================================================

    public EditProfile_Page(WebDriver driver) {

        this.driver = driver;

        this.wait = new WaitUtils(driver);

        PageFactory.initElements(driver, this);
    }

    // ============================================================
    // OPEN EDIT PROFILE
    // ============================================================

    public void openEditProfile() {

        // Always start from My Profile, wherever the browser is now
        driver.get(ConfigReader.getPageUrl("/profile/mine"));

        wait.safeClick(EDIT_PROFILE);

        wait.waitForVisible(designation);
    }

    // ============================================================
    // DESIGNATION
    // ============================================================

    public void enterDesignation(String value) {

        wait.clearAndType(
                By.xpath("//input[@id='position']"),
                value
        );
    }

    // ============================================================
    // COMPANY
    // ============================================================

    public void enterCompany(String value) {

        wait.clearAndType(
                By.xpath("//input[@id='company']"),
                value
        );
    }

    // ============================================================
    // COUNTRY
    // ============================================================

    public void selectCountryCode(String value) {

        wait.waitForVisible(countryCode);

        wait.scrollIntoView(countryCode);

        wait.waitForClickable(countryCode);

        Select select = new Select(countryCode);

        select.selectByValue(value);
    }

    // ============================================================
    // MOBILE
    // ============================================================

    public void enterMobile(String value) {

        wait.clearAndType(
                By.xpath("//input[@id='mobile']"),
                value
        );
    }

    // ============================================================
    // WEBSITE
    // ============================================================

    public void enterWebsite(String value) {

        wait.clearAndType(
                By.xpath("//input[@id='website']"),
                value
        );
    }

    // ============================================================
    // BIO
    // ============================================================

    public void enterBio(String value) {

        wait.waitForVisible(bioDescription);

        wait.scrollIntoView(bioDescription);

        // clear() does not work on this box: the app puts the old text back
        // and the new bio is added after it. So select all and delete instead.
        boolean isMac =
                System.getProperty("os.name").contains("Mac");

        bioDescription.sendKeys(
                Keys.chord(isMac ? Keys.COMMAND : Keys.CONTROL, "a"),
                Keys.BACK_SPACE
        );

        bioDescription.sendKeys(value);
    }

    // ============================================================
    // TWITTER
    // ============================================================

    public void enterTwitter(String value) {

        wait.clearAndType(
                By.xpath("//input[@id='twitter']"),
                value
        );

        Assert.assertEquals(
                twitter.getAttribute("value"),
                value,
                "Twitter URL was not entered correctly."
        );
    }

    // ============================================================
    // FACEBOOK
    // ============================================================

    public void enterFacebook(String value) {

        wait.clearAndType(
                By.xpath("//input[@id='facebook']"),
                value
        );

        Assert.assertEquals(
                facebook.getAttribute("value"),
                value,
                "Facebook URL was not entered correctly."
        );
    }

    // ============================================================
    // LINKEDIN
    // ============================================================

    public void enterLinkedIn(String value) {

        wait.clearAndType(
                By.xpath("//input[@id='linkedin']"),
                value
        );

        Assert.assertEquals(
                linkedin.getAttribute("value"),
                value,
                "LinkedIn URL was not entered correctly."
        );
    }

    // ============================================================
    // NEXT
    // ============================================================

    public void clickNext() {

        wait.safeClick(nextButton);
    }

    // ============================================================
    // WAIT FOR INTERESTS
    // ============================================================

    public List<WebElement> waitForInterestCheckboxes() {

        return wait.waitForAllVisible(
                By.xpath("//input[@type='checkbox']")
        );
    }

    // ============================================================
    // REMOVE EXISTING INTERESTS
    // ============================================================

    public void clearExistingInterests() {

        List<WebElement> checkboxes =
                waitForInterestCheckboxes();

        for (WebElement checkbox : checkboxes) {

            if (checkbox.isSelected()) {

                wait.scrollIntoView(checkbox);

                wait.waitForClickable(checkbox);

                checkbox.click();
            }
        }
    }

    // ============================================================
    // SELECT RANDOM INTERESTS
    // ============================================================

    public void selectFiveRandomInterests() {

        List<WebElement> checkboxes =
                waitForInterestCheckboxes();

        Assert.assertTrue(
                checkboxes.size() >= 5,
                "Less than 5 interest checkboxes are available."
        );

        List<Integer> indexes =
                new ArrayList<>();

        for (int i = 0; i < checkboxes.size(); i++) {

            indexes.add(i);
        }

        Collections.shuffle(indexes);

        for (int i = 0; i < 5; i++) {

            WebElement checkbox =
                    checkboxes.get(indexes.get(i));

            wait.scrollIntoView(checkbox);

            wait.waitForClickable(checkbox);

            if (!checkbox.isSelected()) {

                checkbox.click();
            }
        }
    }

    // ============================================================
    // VERIFY INTERESTS
    // ============================================================

    public void verifyFiveInterestsSelected() {

        List<WebElement> checkboxes =
                waitForInterestCheckboxes();

        int selectedCount = 0;

        for (WebElement checkbox : checkboxes) {

            if (checkbox.isSelected()) {

                selectedCount++;
            }
        }

        Assert.assertEquals(
                selectedCount,
                5,
                "Exactly 5 interests should be selected."
        );
    }

    // ============================================================
    // SAVE
    // ============================================================

    public void saveChanges() {

        wait.safeClick(saveChangesButton);

        // After a successful save, the app goes back to the first step,
        // where the Next button is shown again. Staging sometimes needs
        // more than 20 seconds to save.
        By next = By.xpath("//button[normalize-space()='Next']");

        if (!wait.isVisible(next, 60)) {
            throw new org.openqa.selenium.TimeoutException("The profile was not saved within 60 seconds.");
        }
    }

    // ============================================================
    // CHECK SAVED VALUES
    // ============================================================

    // Reloads the page, so the form shows what is really saved
    public void reopenEditProfile() {

        driver.navigate().refresh();

        openEditProfile();
    }

    // Example: getFieldValue("company")
    public String getFieldValue(@NonNull String fieldId) {

        return wait.waitForVisible(By.id(fieldId))
                .getAttribute("value");
    }

    public List<String> getSelectedInterests() {

        List<String> interests = new ArrayList<>();

        for (WebElement checkbox : waitForInterestCheckboxes()) {

            if (checkbox.isSelected()) {

                interests.add(checkbox.getAttribute("value"));
            }
        }

        return interests;
    }

    public List<String> getChosenInterests() {

        return chosenInterests;
    }

    // ============================================================
    // COMPLETE EDIT PROFILE
    // ============================================================

    public void editProfile(
            String designationValue,
            String companyValue,
            String countryValue,
            String mobileValue,
            String websiteValue,
            String bioValue,
            String twitterValue,
            String facebookValue,
            String linkedinValue) {

        openEditProfile();

        enterDesignation(designationValue);

        enterCompany(companyValue);

        selectCountryCode(countryValue);

        enterMobile(mobileValue);

        enterWebsite(websiteValue);

        enterBio(bioValue);

        enterTwitter(twitterValue);

        enterFacebook(facebookValue);

        enterLinkedIn(linkedinValue);

        clickNext();

        clearExistingInterests();

        selectFiveRandomInterests();

        verifyFiveInterestsSelected();

        chosenInterests = getSelectedInterests();

        saveChanges();
    }

    // ============================================================
    // KEEP AND PUT BACK THE USER'S OWN DETAILS
    // ============================================================

    private static final @NonNull String[] TEXT_FIELDS =
            {"position", "company", "mobile", "website", "twitter", "facebook", "linkedin"};

    // Everything the Edit Profile test changes
    public record Details(Map<String, String> texts, String countryCode, String bio, List<String> interests) {
    }

    // The details that are saved now
    public Details readDetails() {

        openEditProfile();

        Map<String, String> texts = new LinkedHashMap<>();

        for (@NonNull String field : TEXT_FIELDS) {
            texts.put(field, getFieldValue(field));
        }

        String code = getFieldValue("country_code");
        String bio = getFieldValue("description");

        clickNext();

        return new Details(texts, code, bio, getSelectedInterests());
    }

    public void restoreDetails(Details details) {

        openEditProfile();

        for (@NonNull String field : TEXT_FIELDS) {
            wait.clearAndType(By.id(field), details.texts().get(field));
        }

        if (details.countryCode() != null && !details.countryCode().isBlank()) {
            selectCountryCode(details.countryCode());
        }

        enterBio(details.bio());

        clickNext();

        for (WebElement checkbox : waitForInterestCheckboxes()) {

            if (checkbox.isSelected() != details.interests().contains(checkbox.getAttribute("value"))) {
                wait.scrollIntoView(checkbox);
                wait.waitForClickable(checkbox);
                checkbox.click();
            }
        }

        saveChanges();
    }

    // The app cannot give a removed photo back, so the photo tests must not touch a user's own photo
    public void skipIfUserHasPhoto() {

        if (!getPhotoInEditProfile().isEmpty()) {
            throw new SkipException("The test user has a profile photo of their own. It is not replaced.");
        }
    }

    // ============================================================
    // PROFILE PHOTO
    // ============================================================
    //
    // The round photo at the top of Edit Profile has a menu with
    // "Upload" and "Remove". After choosing a file the app asks to crop
    // it ("Crop & Save"); the photo is saved straight away.

    private final @NonNull By PHOTO_CIRCLE = By.xpath(EDIT_PANEL + "//div[contains(@class,'circle-6x')]");

    private final @NonNull By PHOTO_FILE = By.xpath(EDIT_PANEL + "//div[contains(@class,'dropdown-menu')]/input[@type='file']");

    private static final String EDIT_PANEL =
            "//div[contains(concat(' ', normalize-space(@class), ' '), ' offcanvas ')"
            + " and contains(concat(' ', normalize-space(@class), ' '), ' show ')][.//input[@id='position']]";

    // Address of the photo shown in Edit Profile, or "" when only initials are shown
    public String getPhotoInEditProfile() {

        wait.waitForVisible(PHOTO_CIRCLE);

        return photoIn(EDIT_PANEL);
    }

    /*
     * Reads the photo inside the round avatar, waiting up to 10 s for the
     * avatar to settle (it is drawn again when the profile data arrives).
     */
    private String photoIn(String scope) {

        String script = "const c = document.evaluate(arguments[0], document, null, 9, null).singleNodeValue;"
                + "if (!c) return null; const i = c.querySelector('img'); return i ? i.src : '';";

        String last = null;

        for (int i = 0; i < 10; i++) {

            Object now = ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(script,
                    scope + "//div[contains(@class,'circle-6x')]");

            if (now != null && now.equals(last)) {
                return (String) now;
            }

            last = now == null ? null : String.valueOf(now);

            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        return last == null ? "" : last;
    }

    // Uploads the photo, crops it and returns the message shown
    public String uploadPhoto(java.nio.file.Path photo) {

        driver.findElement(PHOTO_FILE).sendKeys(photo.toAbsolutePath().toString());

        By crop = By.xpath("//button[normalize-space()='Crop & Save']");

        wait.waitForVisible(crop);

        try {
            Thread.sleep(2500); // the crop tool needs a moment to load the picture
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        wait.jsClick(crop);

        return getToast();
    }

    // Removes the photo and returns the message shown
    public String removePhoto() {

        wait.jsClick(By.xpath(EDIT_PANEL + "//div[contains(@class,'dropdown-menu')]/a[contains(normalize-space(),'Remove')]"));

        return getToast();
    }

    // The pop-up message, read straight from the page (it only shows for a few seconds)
    private String getToast() {

        for (int i = 0; i < 30; i++) {

            Object text = ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
                    "return [...document.querySelectorAll('[class*=toast]')].map(e => e.textContent.trim())"
                    + ".find(t => t.length > 0) || '';");

            if (text != null && !String.valueOf(text).isEmpty()) {
                return String.valueOf(text).replaceAll("\\s+", " ").trim();
            }

            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        return "";
    }

    // Address of the photo on the My Profile page, or "" when it shows initials
    public String getPhotoOnMyProfile() {

        driver.get(ConfigReader.getPageUrl("/profile/mine"));

        wait.waitForVisible(By.xpath("//section[contains(@class,'wrapper')]//div[contains(@class,'circle-6x')]"));

        return photoIn("//section[contains(@class,'wrapper')]");
    }
}