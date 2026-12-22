package com.Test.crossmodule;

import java.util.function.Consumer;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoAlertPresentException;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.App_Page;
import com.Page.Chats_Page;
import com.Page.Exhibitors_Page;
import com.Page.Login_Page;
import com.Page.Module_Page;
import com.Page.Search_Page;
import com.Page.Speakers_Page;
import com.Utils.ConfigReader;

/*
 * Negative scenarios for every search box in the app: input a user should
 * not send, or that is meant to break a page.
 *
 *   symbols     !@#$%^&*()     - no crash, no error page
 *   script      <img onerror>  - shown as text, never run (no XSS)
 *   SQL         ' OR '1'='1    - finds nothing, no server error
 *   very long   300 characters - no crash
 *   spaces only                - treated like an empty search, the list stays
 *
 * Read only: searches change nothing. testng.xml runs each method in the
 * module the search box belongs to.
 */
public class Test_045_SearchNegatives extends Base {

    private static final String MARK = "XSS-AUTOMATION-" + System.currentTimeMillis();

    private static final String[][] ODD_INPUTS = {
            {"symbols", "!@#$%^&*()_+{}|:<>?"},
            {"script", "<img src=x onerror=\"document.title='" + MARK + "'\">"},
            {"SQL", "' OR '1'='1' --"},
            {"very long", "Salesforce ".repeat(28)}
    };

    private App_Page app;

    private void login() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        app = new App_Page(driver);
    }

    private boolean alertShown() {

        try {
            driver.switchTo().alert().dismiss();
            return true;
        } catch (NoAlertPresentException e) {
            return false;
        }
    }

    /*
     * Runs every odd input through one search box.
     *   page   - address of the page with the box
     *   search - types the text and searches
     */
    private void tryOddInputs(String name, String page, Consumer<String> search) {

        login();

        SoftAssert softAssert = new SoftAssert();

        app.open(page);

        String unsearched = app.pageText();
        boolean hadContent = !unsearched.contains("No Data Found!");

        for (String[] input : ODD_INPUTS) {

            app.open(page);

            search.accept(input[1]);
            App_Page.sleep(1500);

            String where = name + " (" + input[0] + ")";
            String text = app.pageText();
            String title = String.valueOf(((JavascriptExecutor) driver).executeScript("return document.title;"));

            System.out.println(where + ": " + text.substring(0, Math.min(160, text.length())));

            softAssert.assertFalse(alertShown(), where + ": the search text ran as a script (alert).");
            softAssert.assertFalse(title.contains(MARK), where + ": the search text ran as a script (title changed).");
            softAssert.assertFalse(text.isBlank(), where + ": the page went blank.");
            softAssert.assertFalse(text.toLowerCase().matches(".*(page not found|server error|exception|sqlstate|syntax error).*"),
                    where + ": the page shows an error: " + text);
        }

        // Spaces only: must not hide everything that was there before
        app.open(page);
        search.accept("     ");
        App_Page.sleep(1500);

        if (hadContent) {
            softAssert.assertFalse(app.pageText().contains("No Data Found!") && !unsearched.contains("No Data Found!"),
                    name + ": searching only spaces hides everything.");
        }

        softAssert.assertAll();
    }

    // 02 Home and Navigation: the global search
    @Test
    public void verifyGlobalSearchOddInput() {

        tryOddInputs("Global search", "search/exhibitors", text -> new Search_Page(driver).search(text));
    }

    // 04 Agenda and Sessions
    @Test
    public void verifySessionSearchOddInput() {

        tryOddInputs("Session search", "sessions/ai", text -> app.searchSessions(text));
    }

    // 05 Speakers, Exhibitors and Partners
    @Test
    public void verifySpeakerSearchOddInput() {

        tryOddInputs("Speaker search", "directory/speakers", text -> new Speakers_Page(driver).searchSpeaker(text));
    }

    @Test
    public void verifyExhibitorSearchOddInput() {

        tryOddInputs("Exhibitor search", "directory/exhibitors", text -> new Exhibitors_Page(driver).searchExhibitor(text));
    }

    @Test
    public void verifyPartnerSearchOddInput() {

        tryOddInputs("Partner search", "sponsors", text -> app.searchPartners(text));
    }

    // 06 Networking and AI Matches
    @Test
    public void verifyAiMatchesSearchOddInput() {

        tryOddInputs("AI Matches search", "recommendations/attendees", text -> new Module_Page(driver).searchOnPage(text));
    }

    // 07 Chats
    @Test
    public void verifyChatSearchOddInput() {

        tryOddInputs("Chat search", "chat/users", text -> new Chats_Page(driver).search(text));
    }

    // 11 Favourites
    @Test
    public void verifyFavouritesSearchOddInput() {

        tryOddInputs("Favourites search", "favourite/agenda", text -> new Module_Page(driver).searchOnPage(text));
    }
}
