package com.Test.directories;

import java.util.List;

import org.testng.Assert;
import org.testng.annotations.Test;

import com.Base.Base;
import com.Listeners.RetryAnalizer;
import com.Page.Exhibitors_Page;
import com.Page.Module_Page;

// Searches for one exhibitor. No login needed.
public class Test_008_ExhibitorSearch extends Base {

    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifyExhibitorSearch() {

        new Module_Page(driver).openModule("directory/exhibitors");

        Exhibitors_Page exhibitorsPage = new Exhibitors_Page(driver);

        List<String> allExhibitors = exhibitorsPage.getExhibitorNames();

        // Choose a name that is different from the first one,
        // so the list must change after searching.
        String exhibitorName = "";

        for (String name : allExhibitors) {

            if (!allExhibitors.get(0).contains(name)) {
                exhibitorName = name;
                break;
            }
        }

        Assert.assertFalse(
                exhibitorName.isEmpty(),
                "At least 2 different exhibitors are needed to test search."
        );

        exhibitorsPage.searchExhibitor(exhibitorName);

        for (String name : exhibitorsPage.getExhibitorNames()) {

            Assert.assertTrue(
                    name.contains(exhibitorName),
                    "Search for '" + exhibitorName
                    + "' also showed '" + name + "'."
            );
        }

        System.out.println("Exhibitor search verified for: " + exhibitorName);
    }

    // Negative: a name that does not exist shows "No Data Found!" and no exhibitors.
    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifyExhibitorSearchWithNoMatch() {

        new Module_Page(driver).openModule("directory/exhibitors");

        Exhibitors_Page exhibitorsPage = new Exhibitors_Page(driver);

        // Wait for the list first, so we know the search really changed it
        exhibitorsPage.getExhibitorNames();

        Assert.assertTrue(
                exhibitorsPage.searchShowsNoData("zzqxwv no such exhibitor"),
                "\"No Data Found!\" was not shown for an exhibitor that does not exist."
        );

        Assert.assertEquals(
                exhibitorsPage.getVisibleCount(),
                0,
                "Exhibitors were listed for a search that should match nothing."
        );
    }
}
