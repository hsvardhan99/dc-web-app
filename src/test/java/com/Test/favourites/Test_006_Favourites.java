package com.Test.favourites;

import org.testng.Assert;
import org.testng.annotations.Test;

import com.Base.Base;
import com.Listeners.RetryAnalizer;
import com.Page.Favourites_Page;
import com.Page.Login_Page;
import com.Page.Module_Page;
import com.Utils.ConfigReader;

// Adds one speaker to Favourites, checks it, then removes it again.
public class Test_006_Favourites extends Base {

    private final String SPEAKERS = "directory/speakers";
    private final String FAVOURITES = "favourite/speakers";

    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifyAddAndRemoveFavourite() {

        Login_Page loginPage = new Login_Page(driver);

        loginPage.login(
                ConfigReader.getProperty("username"),
                ConfigReader.getProperty("otp")
        );

        Module_Page modulePage = new Module_Page(driver);
        Favourites_Page favouritesPage = new Favourites_Page(driver);

        // 1. Choose a speaker who is not a favourite yet
        modulePage.openModule(SPEAKERS);

        String speaker = favouritesPage.findSpeakerToAdd();

        modulePage.openModule(FAVOURITES);

        Assert.assertFalse(
                favouritesPage.isInFavourites(speaker),
                speaker + " is already in Favourites."
        );

        try {

            // 2. Add the speaker and check the Favourites page
            modulePage.openModule(SPEAKERS);
            favouritesPage.addFavourite(speaker);

            modulePage.openModule(FAVOURITES);

            Assert.assertTrue(
                    favouritesPage.isInFavourites(speaker),
                    speaker + " was added but is not in Favourites."
            );

        } finally {

            // 3. Always remove the speaker, even if the check above failed
            modulePage.openModule(SPEAKERS);
            favouritesPage.removeFavourite(speaker);
        }

        // 4. Check that the speaker is gone
        modulePage.openModule(FAVOURITES);

        Assert.assertFalse(
                favouritesPage.isInFavourites(speaker),
                speaker + " was removed but is still in Favourites."
        );

        System.out.println("Favourites verified with: " + speaker);
    }
}
