package com.Test.profile;

import org.jspecify.annotations.NonNull;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Listeners.RetryAnalizer;
import com.Page.EditProfile_Page;
import com.Page.Login_Page;
import com.Utils.ConfigReader;

public class Test_002_EditProfile extends Base {

    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifyEditProfile() {

        // ========================================================
        // LOGIN
        // ========================================================

        Login_Page loginPage =
                new Login_Page(driver);

        loginPage.login(
                ConfigReader.getProperty("username"),
                ConfigReader.getProperty("otp")
        );

        // ========================================================
        // EDIT PROFILE
        // ========================================================

        EditProfile_Page editProfilePage =
                new EditProfile_Page(driver);

        // The user's own details are put back at the end
        EditProfile_Page.Details original = editProfilePage.readDetails();

        try {

            editProfilePage.editProfile(

                    ConfigReader.getProperty("designation"),

                    ConfigReader.getProperty("companyName"),

                    "91",

                    ConfigReader.getProperty("mobile"),

                    ConfigReader.getProperty("website"),

                    ConfigReader.getProperty("bio"),

                    ConfigReader.getProperty("twitter"),

                    ConfigReader.getProperty("facebook"),

                    ConfigReader.getProperty("linkedin")
            );

            // ========================================================
            // CHECK THAT EVERYTHING WAS SAVED
            // ========================================================

            editProfilePage.reopenEditProfile();

            // Each line: field id on the page, expected value
            @NonNull String[][] expectedValues = {
                    {"position", ConfigReader.getProperty("designation")},
                    {"company", ConfigReader.getProperty("companyName")},
                    {"country_code", "91"},
                    {"mobile", ConfigReader.getProperty("mobile")},
                    {"website", ConfigReader.getProperty("website")},
                    {"description", ConfigReader.getProperty("bio")},
                    {"twitter", ConfigReader.getProperty("twitter")},
                    {"facebook", ConfigReader.getProperty("facebook")},
                    {"linkedin", ConfigReader.getProperty("linkedin")}
            };

            // SoftAssert checks every field, then reports all failures together.
            SoftAssert softAssert = new SoftAssert();

            for (@NonNull String[] field : expectedValues) {

                softAssert.assertEquals(
                        editProfilePage.getFieldValue(field[0]),
                        field[1],
                        "Not saved correctly: " + field[0]
                );
            }

            // The interests are random in every run,
            // so this proves that this run was really saved.
            editProfilePage.clickNext();

            softAssert.assertEquals(
                    editProfilePage.getSelectedInterests(),
                    editProfilePage.getChosenInterests(),
                    "Interests were not saved correctly."
            );

            softAssert.assertAll();

        } finally {

            editProfilePage.restoreDetails(original);
        }

        System.out.println(
                "Edit Profile details saved successfully."
        );
    }
}