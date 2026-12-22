package com.Test.home;

import java.util.List;

import org.testng.Assert;
import org.testng.annotations.Test;

import com.Base.Base;
import com.Listeners.RetryAnalizer;
import com.Page.Login_Page;
import com.Page.Module_Page;
import com.Page.Search_Page;
import com.Utils.ConfigReader;

// The app-wide search page, and the search on AI Matches.
public class Test_011_Search extends Base {

    private static final String NO_MATCH = "zzqxwv no such name";

    // Positive: searching for an exhibitor shown on the page finds it
    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifySearchFindsExhibitor() {

        Search_Page searchPage = new Search_Page(driver);

        searchPage.openSearch();

        // Take a name from the page, so this works for any event
        List<String> all = searchPage.getResultNames();

        Assert.assertTrue(all.size() >= 2, "At least 2 exhibitors are needed to test search.");

        String name = all.get(1);

        searchPage.search(name);

        List<String> found = searchPage.getResultNames();

        Assert.assertTrue(found.contains(name), name + " was not found by search.");

        for (String result : found) {

            Assert.assertTrue(
                    result.toLowerCase().contains(name.toLowerCase()),
                    "Search for '" + name + "' also showed '" + result + "'."
            );
        }
    }

    // Negative: text that matches nothing shows "No Data Found!"
    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifySearchWithNoMatch() {

        Search_Page searchPage = new Search_Page(driver);

        searchPage.openSearch();

        searchPage.search(NO_MATCH);

        Assert.assertTrue(searchPage.getResultNames().isEmpty(), "Results were shown for: " + NO_MATCH);

        Assert.assertTrue(searchPage.isNoDataShown(), "\"No Data Found!\" was not shown.");
    }

    // Positive: every search tab opens
    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifySearchTabs() {

        Search_Page searchPage = new Search_Page(driver);

        searchPage.openSearch();

        Assert.assertTrue(searchPage.isTabActive("Exhibitors"), "Exhibitors is not the first tab.");

        for (String tab : new String[] {"Speakers", "Networking", "Sessions", "Exhibitors"}) {

            searchPage.openTab(tab);

            Assert.assertTrue(searchPage.isTabActive(tab), tab + " tab did not open.");
        }
    }

    // Positive and negative: search on AI Matches (needs login)
    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifyAIMatchesSearch() {

        new Login_Page(driver).login(
                ConfigReader.getProperty("username"),
                ConfigReader.getProperty("otp")
        );

        Module_Page modulePage = new Module_Page(driver);

        modulePage.openModule("recommendations/attendees");

        Assert.assertFalse(modulePage.isNoDataShown(), "AI Matches shows no attendees at all.");

        modulePage.searchOnPage(NO_MATCH);

        Assert.assertTrue(
                modulePage.isNoDataShown(),
                "AI Matches did not show \"No Data Found!\" for: " + NO_MATCH
        );
    }
}
