package com.Test.crossmodule;

import java.util.List;
import java.util.function.Consumer;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.NoAlertPresentException;
import org.openqa.selenium.WebElement;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.App_Page;
import com.Page.Login_Page;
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

    /*
     * Types into the page's own search box and presses Enter. The page
     * objects' search methods wait for matching results, which odd input
     * never has, so the box is used directly here.
     */
    private void typeInSearch(String text) {

        By box = By.xpath("(" + App_Page.PAGE + "//input[@type='text' or not(@type)]"
                + "[contains(translate(@placeholder,'SEARCH','search'),'search') or @name='search_text' or @name='search' or @name='text']"
                + "[not(ancestor::div[contains(@class,'offcanvas')])])");

        List<WebElement> boxes = driver.findElements(box).stream().filter(WebElement::isDisplayed).toList();

        if (boxes.isEmpty()) {
            // Some pages show the box only after the magnifier is clicked
            ((JavascriptExecutor) driver).executeScript(
                    "const b=document.querySelector('section.wrapper button.circle-md'); if (b) b.click();");
            App_Page.sleep(800);
            boxes = driver.findElements(box).stream().filter(WebElement::isDisplayed).toList();
        }

        if (boxes.isEmpty()) {
            // A box with no placeholder or name (Partners): the page's only text box
            boxes = driver.findElements(By.xpath(App_Page.PAGE + "//input[@type='text']"
                    + "[not(ancestor::div[contains(@class,'offcanvas')])]")).stream().filter(WebElement::isDisplayed).toList();
        }

        Assert.assertFalse(boxes.isEmpty(), "No search box on " + driver.getCurrentUrl());

        WebElement input = boxes.get(0);
        input.click();
        input.sendKeys(Keys.chord(Keys.COMMAND, "a"), Keys.chord(Keys.CONTROL, "a"), Keys.BACK_SPACE);
        input.sendKeys(text, Keys.ENTER);

        App_Page.sleep(2500);
        app.waitForContent(15);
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

        tryOddInputs("Global search", "search/exhibitors", this::typeInSearch);
    }

    // 04 Agenda and Sessions
    @Test
    public void verifySessionSearchOddInput() {

        tryOddInputs("Session search", "sessions", this::typeInSearch);
    }

    // 05 Speakers, Exhibitors and Partners
    @Test
    public void verifySpeakerSearchOddInput() {

        tryOddInputs("Speaker search", "directory/speakers", this::typeInSearch);
    }

    @Test
    public void verifyExhibitorSearchOddInput() {

        tryOddInputs("Exhibitor search", "directory/exhibitors", this::typeInSearch);
    }

    @Test
    public void verifyPartnerSearchOddInput() {

        tryOddInputs("Partner search", "sponsors", this::typeInSearch);
    }

    // 06 Networking and AI Matches
    @Test
    public void verifyAiMatchesSearchOddInput() {

        tryOddInputs("AI Matches search", "recommendations/attendees", this::typeInSearch);
    }

    // 07 Chats
    @Test
    public void verifyChatSearchOddInput() {

        tryOddInputs("Chat search", "chat/users", this::typeInSearch);
    }

    // 11 Favourites
    @Test
    public void verifyFavouritesSearchOddInput() {

        tryOddInputs("Favourites search", "favourite/agenda", this::typeInSearch);
    }
}
