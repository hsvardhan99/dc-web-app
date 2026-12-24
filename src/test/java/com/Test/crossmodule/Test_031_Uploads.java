package com.Test.crossmodule;

import java.nio.file.Path;
import java.util.List;

import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.EditProfile_Page;
import com.Page.Login_Page;
import com.Page.Travel_Page;
import com.Utils.ConfigReader;
import com.Utils.TestFiles;

/*
 * Uploads outside the Event Wall (the wall is in Test_025 and Test_026).
 * As agreed, whatever is uploaded is removed again at the end.
 */
public class Test_031_Uploads extends Base {

    private void login() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));
    }

    /*
     * Profile photo: upload a Salesforce image (crop and save), see it in
     * Edit Profile and on My Profile, then remove it.
     *
     * Today My Profile keeps showing the initials after the upload, while
     * Edit Profile and other people see the new photo, so the My Profile
     * check fails.
     */
    @Test
    public void verifyProfilePhotoUploadAndRemove() {

        login();

        EditProfile_Page profile = new EditProfile_Page(driver);

        profile.openEditProfile();
        profile.skipIfUserHasPhoto();

        String photoBefore = profile.getPhotoInEditProfile();

        Path photo = TestFiles.salesforceImage("salesforce-profile", "Salesforce Trailblazer");

        SoftAssert softAssert = new SoftAssert();

        try {

            String uploaded = profile.uploadPhoto(photo);

            softAssert.assertTrue(uploaded.contains("profile photo updated successfully"), "Upload message: " + uploaded);

            profile.openEditProfile();

            String inEdit = profile.getPhotoInEditProfile();

            softAssert.assertFalse(inEdit.isEmpty(), "Edit Profile does not show the uploaded photo.");
            softAssert.assertNotEquals(inEdit, photoBefore, "Edit Profile still shows the old photo.");

            String onProfile = profile.getPhotoOnMyProfile();

            softAssert.assertEquals(onProfile, inEdit, "My Profile does not show the uploaded photo"
                    + (onProfile.isEmpty() ? " (it shows the initials)." : "."));

        } finally {

            // Take the test photo away again
            profile.openEditProfile();

            if (!profile.getPhotoInEditProfile().isEmpty()) {

                String removed = profile.removePhoto();

                softAssert.assertTrue(removed.contains("profile photo has been removed"), "Remove message: " + removed);
            }
        }

        profile.openEditProfile();

        softAssert.assertEquals(profile.getPhotoInEditProfile(), "", "The photo is still there after Remove.");

        softAssert.assertAll();
    }

    /*
     * Travel Desk > Add Details: saving an empty form lists the required
     * fields; a Salesforce ticket PDF can be attached. The form is then
     * closed without saving, because saved travel details cannot be
     * deleted again by the user.
     */
    @Test
    public void verifyTravelDetailsFormAndTicketUpload() {

        login();

        Travel_Page travel = new Travel_Page(driver);

        travel.open();
        travel.openAddDetails();

        travel.clickSave();

        List<String> errors = travel.getErrors();

        SoftAssert softAssert = new SoftAssert();

        for (String field : new String[]{"Flight Name", "Flight From", "Flight To", "Flight Date", "Flight Time", "PNR Number"}) {
            softAssert.assertTrue(errors.contains("The " + field + " field is required."),
                    "No 'required' message for " + field + ". Errors: " + errors);
        }

        softAssert.assertEquals(travel.getAcceptedTicketTypes().replace(" ", ""), ".pdf,.png,.jpg,.jpeg", "Ticket file types.");

        travel.type("flight_name", "[Automation test] Salesforce Air SF 2026");
        travel.type("flight_from", "Jaipur (JAI)");
        travel.type("flight_to", "San Francisco (SFO)");
        travel.type("pnr_number", "SFDC26");

        Path ticket = TestFiles.salesforcePdf("salesforce-ticket",
                "[Automation test] Salesforce Dreamforce ticket",
                "Flight: Salesforce Air SF 2026",
                "From: Jaipur (JAI)  To: San Francisco (SFO)",
                "PNR: SFDC26");

        travel.attachTicket(ticket);

        softAssert.assertEquals(travel.getAttachedTicket(), ticket.getFileName().toString(), "The ticket was not attached.");

        // Filled fields no longer show their error
        List<String> left = travel.getErrors();

        softAssert.assertFalse(left.contains("The Flight Name field is required."), "Flight Name still shows an error after typing.");

        travel.closeWithoutSaving();

        travel.open();

        // Nothing new was saved
        Assert.assertFalse(travel.getTicketFiles().contains(ticket.getFileName().toString()),
                "The test ticket was saved although the form was closed.");

        softAssert.assertAll();
    }
}
