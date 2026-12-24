package com.Test.crossmodule;

import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.App_Page;
import com.Page.Documents_Page;
import com.Page.Login_Page;
import com.Page.Networking_Page;
import com.Utils.ConfigReader;

/*
 * Pages and panels of the app that no menu leads to and no other test opens:
 * the second Home, SOS, Coming Soon, Favourites > Representatives, the embed
 * pages, and an exhibitor's Quiz, Products and Services.
 */
public class Test_059_RemainingPages extends Base {

    private App_Page login() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        return new App_Page(driver);
    }

    // {page, text it must show}
    private static final String[][] PAGES = {
            {"home2", "Features"},
            {"sos", "Medical Emergency"},
            {"comming-soon", "Coming Soon"},
            {"favourite/representatives", "Favourites"},
            {"embed-speakers", "Speakers"},
            {"embed-sessions", "Sessions"},
            {"help-desk", "FAQs"},
            {"support", "Your query will be resolved"},
            {"certificate", "Certificate"},
            {"travel/travel-desk", "Travel Desk"}
    };

    @Test
    public void verifyUnlinkedPagesOpen() {

        App_Page app = login();

        SoftAssert softAssert = new SoftAssert();

        for (String[] page : PAGES) {

            app.open(page[0]);

            boolean shown = app.waitForPageText(page[1], 10);
            String text = app.pageText();

            System.out.println(page[0] + ": " + text.substring(0, Math.min(120, text.length())));

            softAssert.assertTrue(shown, page[0] + " does not show '" + page[1] + "': " + text);
            softAssert.assertFalse(text.contains("undefined") || text.contains("[object"), page[0] + " shows broken text: " + text);
        }

        softAssert.assertAll();
    }

    // The exhibitor's Quiz panel shows questions or says that there are none. Nothing is answered.
    @Test
    public void verifyExhibitorQuizProductsAndServices() {

        App_Page app = login();
        Documents_Page documents = new Documents_Page(driver);

        documents.openExhibitor("Salesforce");

        String id = app.currentPath().replaceAll(".*/", "");

        SoftAssert softAssert = new SoftAssert();

        if (documents.getExhibitorSections().contains("Quiz")) {

            documents.openExhibitorSection("Quiz");
            softAssert.assertTrue(app.waitForPanelText("Quiz", 10), "The exhibitor Quiz did not open.");
            App_Page.sleep(2500);

            String quiz = new Networking_Page(driver).getTopPanelText().replaceAll("\\s+", " ");

            System.out.println("Exhibitor quiz: " + quiz);

            softAssert.assertTrue(quiz.contains("Salesforce"), "The quiz does not name the exhibitor: " + quiz);
            softAssert.assertTrue(quiz.contains("No quiz questions available") || quiz.contains("1"),
                    "The quiz shows neither questions nor a message: " + quiz);
        }

        for (String page : new String[]{"products", "services"}) {

            app.open("directory/exhibitor/" + page + "/" + id);
            App_Page.sleep(2500);

            String text = app.pageText();

            System.out.println("Exhibitor " + page + ": " + text);

            softAssert.assertFalse(text.contains("undefined") || text.contains("[object"), page + " shows broken text: " + text);
        }

        softAssert.assertAll();
    }
}
