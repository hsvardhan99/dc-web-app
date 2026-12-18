package com.Page;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.PageFactory;
import org.openqa.selenium.support.ui.Select;
import org.testng.Assert;

import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

public class EditProfile_Page {

    private WebDriver driver;
    private WaitUtils wait;

    // ============================================================
    // LOCATORS
    // ============================================================

    // Edit Profile: the pencil button next to the gear icon on My Profile
    private final By EDIT_PROFILE =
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
        driver.get(ConfigReader.getProperty("url").replace("/home", "/profile/mine"));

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
        // where the Next button is shown again.
        wait.waitForVisible(
                By.xpath("//button[normalize-space()='Next']")
        );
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
    public String getFieldValue(String fieldId) {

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
}