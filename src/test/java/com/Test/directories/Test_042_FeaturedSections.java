package com.Test.directories;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;
import org.openqa.selenium.JavascriptExecutor;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.App_Page;
import com.Page.Login_Page;
import com.Utils.WaitUtils;
import com.Utils.AppNames;
import com.Utils.ConfigReader;

/*
 * The "Featured Speakers" and "Featured Exhibitors" rows at the top of the
 * Speakers and Exhibitors pages: they show people or companies, and
 * clicking one opens it. Nothing is changed.
 */
public class Test_042_FeaturedSections extends Base {

    // Names in the row under the heading, read from the row's own cards
    private static final String FEATURED_NAMES =
            "const h=[...document.querySelectorAll('section.wrapper h2, section.wrapper h3, section.wrapper h4')]"
            + ".find(e => e.textContent.trim() === arguments[0]); if (!h) return null;"
            + " let row=h.parentElement; while (row && !row.querySelector('h4, h5')) row=row.parentElement;"
            + " while (row && row.querySelectorAll('h4, h5').length < 1) row=row.parentElement;"
            + " window.__featured=row;"
            + " return [...row.querySelectorAll('h4, h5')].map(e => e.textContent.trim()).filter(t => t && t !== arguments[0]);";

    private Object js(@NonNull String script, @Nullable Object @NonNull ... args) {

        return ((JavascriptExecutor) driver).executeScript(script, args);
    }

    private void checkFeatured(App_Page app, String path, String heading, SoftAssert softAssert) {

        app.open(path);

        Object names = js(FEATURED_NAMES, heading);

        System.out.println(heading + ": " + names);

        if (names == null) {
            softAssert.fail(path + " has no '" + heading + "' row.");
            return;
        }

        java.util.List<?> list = (java.util.List<?>) names;

        softAssert.assertFalse(list.isEmpty(), "'" + heading + "' is shown with nothing in it.");

        // Negative: no blank card and no card shown twice
        softAssert.assertFalse(list.stream().anyMatch(n -> n == null || n.toString().isBlank()), "'" + heading + "' has a card with no name.");
        softAssert.assertEquals(list.stream().distinct().count(), (long) list.size(), "'" + heading + "' shows a card twice: " + list);

        if (list.isEmpty()) {
            return;
        }

        String first = String.valueOf(list.get(0));
        String url = driver.getCurrentUrl();

        js("const n=[...window.__featured.querySelectorAll('h4, h5')].find(e => e.textContent.trim() === arguments[0]);"
                + " n.scrollIntoView({block:'center'}); (n.closest('a') || n.parentElement).click();", first);

        App_Page.sleep(3000);

        boolean opened = app.openPanelCount() > 0 || !WaitUtils.currentUrl(driver).equals(url);
        String shown = app.openPanelCount() > 0 ? app.openPanelText() : app.pageText();

        softAssert.assertTrue(opened, "Clicking '" + first + "' in '" + heading + "' opened nothing.");
        softAssert.assertTrue(shown.contains(first), "'" + first + "' opened something that does not name it: " + shown);

        if (app.openPanelCount() > 0) {
            app.closePanel();
        }
    }

    @Test
    public void verifyFeaturedSpeakersAndExhibitors() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        App_Page app = new App_Page(driver);

        SoftAssert softAssert = new SoftAssert();

        checkFeatured(app, "directory/speakers", "Featured Speakers", softAssert);
        checkFeatured(app, "directory/exhibitors", AppNames.FEATURED_EXHIBITORS, softAssert);

        softAssert.assertAll();
    }
}
