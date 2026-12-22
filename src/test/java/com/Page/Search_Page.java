package com.Page;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

// The search page opened from the magnifier icon at the top of the app.
// It has four tabs: Exhibitors, Speakers, Networking and Sessions.
public class Search_Page {

    private WebDriver driver;
    private WaitUtils wait;

    // ============================================================
    // LOCATORS
    // ============================================================

    private final @NonNull By SEARCH_BOX =
            By.xpath("//section[contains(@class,'wrapper')]//input[@name='search_text']");

    // Names on the result cards
    private final @NonNull By RESULT_NAMES =
            By.xpath("//section[contains(@class,'wrapper')]//h5[contains(@class,'text-capitalize')]");

    private final @NonNull By NO_DATA =
            By.xpath("//section[contains(@class,'wrapper')]//h3[normalize-space()='No Data Found!']");

    private @NonNull By tab(String name) {

        return By.xpath("//section[contains(@class,'wrapper')]//a[contains(@class,'search-tab')]"
                + "[normalize-space()='" + name + "']");
    }

    // ============================================================
    // CONSTRUCTOR
    // ============================================================

    public Search_Page(WebDriver driver) {

        this.driver = driver;
        this.wait = new WaitUtils(driver);
    }

    // ============================================================
    // ACTIONS
    // ============================================================

    public void openSearch() {

        driver.get(ConfigReader.getPageUrl("/search/exhibitors"));

        wait.waitForVisible(SEARCH_BOX);
    }

    public void search(String text) {

        wait.clearAndType(SEARCH_BOX, text);

        driver.findElement(SEARCH_BOX).sendKeys(Keys.ENTER);

        // The search text is added to the address, e.g. ?search_text=Google
        wait.until(d -> WaitUtils.currentUrl(d).contains("search_text="));
    }

    public void openTab(String name) {

        wait.safeClick(tab(name));

        wait.until(d -> isTabActive(name));
    }

    // ============================================================
    // CHECKS
    // ============================================================

    public boolean isTabShown(String name) {

        return wait.isVisible(tab(name));
    }

    // The selected tab is shown in the primary colour
    public boolean isTabActive(String name) {

        List<WebElement> found = driver.findElements(tab(name));

        return !found.isEmpty()
                && WaitUtils.attribute(found.get(0), "class").contains("text-primary");
    }

    // Waits until results (or the "No Data Found!" message) are shown
    public List<String> getResultNames() {

        wait.until(d -> !d.findElements(RESULT_NAMES).isEmpty()
                || !d.findElements(NO_DATA).isEmpty());

        List<String> names = new ArrayList<>();

        for (WebElement name : driver.findElements(RESULT_NAMES)) {

            if (name.isDisplayed()) {
                names.add(name.getText().trim());
            }
        }

        return names;
    }

    public boolean isNoDataShown() {

        return wait.isVisible(NO_DATA);
    }

    public String getCurrentUrl() {

        return driver.getCurrentUrl();
    }
}
