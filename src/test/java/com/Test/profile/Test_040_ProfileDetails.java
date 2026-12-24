package com.Test.profile;

import java.util.Objects;
import java.util.List;

import org.openqa.selenium.By;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.App_Page;
import com.Page.Login_Page;
import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

/*
 * My Profile, the parts not covered by Edit Profile: the Info, Bio,
 * Keywords and Social Media sections, the social links, and the gear
 * button that opens Profile Settings. Nothing is changed.
 */
public class Test_040_ProfileDetails extends Base {

    @Test
    public void verifyProfileSectionsAndLinks() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        App_Page app = new App_Page(driver);

        app.open("profile/mine");

        String text = app.pageText();

        System.out.println("My Profile: " + text);

        SoftAssert softAssert = new SoftAssert();

        for (String section : new String[]{"Info", "Bio", "Keywords", "Social Media"}) {
            softAssert.assertTrue(text.contains(section), "My Profile has no " + section + " section.");
        }

        softAssert.assertTrue(text.contains("Email") && text.contains(ConfigReader.getProperty("username")),
                "Info does not show the user's email.");

        // Keywords: the text between "Keywords" and "Social Media" is not empty
        int k = text.indexOf("Keywords");
        int s = text.indexOf("Social Media");
        softAssert.assertTrue(k >= 0 && s > k && text.substring(k + 8, s).trim().length() > 0,
                "The Keywords section is empty.");

        List<String> external = app.getExternalLinks();

        System.out.println("Profile links: " + external);

        for (String site : new String[]{"linkedin", "twitter", "facebook"}) {
            softAssert.assertTrue(external.stream().anyMatch(l -> l.contains(site)), "My Profile has no " + site + " link.");
        }

        // The gear button next to the name opens Profile Settings
        new WaitUtils(driver).jsClick(By.xpath(App_Page.PAGE + "//a[@href='/eapp/profile/settings']"));
        app.waitForContent(20);

        softAssert.assertTrue(WaitUtils.currentUrl(driver).contains("/profile/settings"),
                "The settings button opened " + driver.getCurrentUrl());

        softAssert.assertAll();
    }

    /*
     * Negative: another attendee's profile cannot be changed. Their panel
     * has no edit button, no settings link and no form fields to type in.
     */
    @Test
    public void verifyOtherProfilesCannotBeEdited() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        App_Page app = new App_Page(driver);
        com.Page.Networking_Page networking = new com.Page.Networking_Page(driver);

        networking.open();

        List<String> people = networking.getVisibleNames();

        org.testng.Assert.assertFalse(people.isEmpty(), "Networking lists nobody.");

        networking.openProfile(people.get(0));
        app.waitForPanelText(" Profile", 10);

        Object editable = ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
                "const p=[...document.querySelectorAll('.offcanvas.show')].pop();"
                + " return [...p.querySelectorAll('a,button,input[type=text],input[type=email],textarea')]"
                // Edit next to "Notes" is for the user's own notes about this person
                + ".filter(e => e.offsetParent && !/^Notes/.test(e.parentElement.innerText.trim()))"
                + ".map(e => (e.innerText || e.placeholder || e.getAttribute('href') || e.tagName).trim())"
                + ".filter(t => /edit|save|settings|update/i.test(t) || t === 'INPUT' || t === 'TEXTAREA');");

        System.out.println(people.get(0) + " panel, edit controls: " + editable);

        org.testng.Assert.assertTrue(((List<?>) Objects.requireNonNull(editable, "No edit-control list")).isEmpty(),
                "Another attendee's profile offers edit controls: " + editable);

        app.closePanel();
    }
}
