package com.Test.networking;

import java.util.Objects;
import java.util.ArrayList;
import java.util.List;

import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.Login_Page;
import com.Page.Networking_Page;
import com.Utils.ConfigReader;

// Networking: search (positive, partial, negative), filters and sorting
public class Test_024_Networking extends Base {

    private Networking_Page open() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        Networking_Page networking = new Networking_Page(driver);

        networking.open();

        return networking;
    }

    // Positive: part of a name finds only people whose card matches
    @Test
    public void verifyPartialNameSearch() {

        Networking_Page networking = open();

        int total = networking.getResultCount();

        networking.search("Amit");

        int found = networking.getResultCount();

        Assert.assertTrue(found > 0 && found < total, "Searching 'Amit' found " + found + " of " + total);

        // Search also looks at company and job title, so check that the
        // names found include people called Amit
        Assert.assertTrue(networking.getVisibleNames().stream().anyMatch(n -> n.toLowerCase().contains("amit")),
                "No one called Amit in the results: " + networking.getVisibleNames());
    }

    // Negative: a search with no match shows "No Data Found!"
    @Test
    public void verifySearchWithNoMatch() {

        Networking_Page networking = open();

        networking.search("zzqqxx123");

        Assert.assertTrue(networking.isNoDataShown(15), "No empty message for a search with no match.");

        Assert.assertTrue(networking.getResultCount() <= 0, "Count is not 0: " + networking.getResultCountText());
    }

    // Negative: special characters do not break the page
    @Test
    public void verifySearchWithSpecialCharacters() {

        Networking_Page networking = open();

        networking.search("<script>'\"%;");

        Assert.assertTrue(networking.isNoDataShown(15) || networking.getResultCount() >= 0,
                "The page broke after searching special characters.");

        Assert.assertFalse(Objects.requireNonNull(driver.getPageSource(), "No page source").contains("<script>'\"%;</"),
                "The search text was put into the page as code.");
    }

    // Clearing the search shows everyone again
    @Test
    public void verifyClearSearchShowsEveryone() {

        Networking_Page networking = open();

        int total = networking.getResultCount();

        networking.search("Amit");
        networking.search("");

        Assert.assertEquals(networking.getResultCount(), total, "Clearing the search did not show everyone again.");
    }

    // The filter panel has all its options
    @Test
    public void verifyFilterOptions() {

        Networking_Page networking = open();

        networking.openFilters();

        SoftAssert softAssert = new SoftAssert();

        for (String option : new String[]{"A-Z", "Z-A", "Randomize", "Show Blocked Users", "With Notes"}) {
            softAssert.assertTrue(networking.isFilterOptionShown(option), "Filter option missing: " + option);
        }

        softAssert.assertAll();
    }

    private List<String> names(Networking_Page networking) {

        List<String> names = new ArrayList<>();

        for (String name : networking.getVisibleNames()) {
            if (!name.isBlank()) {
                names.add(name.trim());
            }
        }

        return names;
    }

    // Sorting A-Z and Z-A puts the names in order
    @Test
    public void verifySortByName() {

        Networking_Page networking = open();

        networking.applySort("A-Z");

        List<String> az = names(networking);
        List<String> azSorted = new ArrayList<>(az);
        azSorted.sort(String.CASE_INSENSITIVE_ORDER);

        networking.applySort("Z-A");

        List<String> za = names(networking);
        List<String> zaSorted = new ArrayList<>(za);
        zaSorted.sort(String.CASE_INSENSITIVE_ORDER.reversed());

        System.out.println("A-Z: " + az.subList(0, Math.min(6, az.size())));
        System.out.println("Z-A: " + za.subList(0, Math.min(6, za.size())));

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertEquals(az, azSorted, "A-Z order is wrong.");
        softAssert.assertEquals(za, zaSorted, "Z-A order is wrong.");

        softAssert.assertAll();
    }
}
