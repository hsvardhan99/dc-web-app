package com.Page;

import java.util.List;

import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

/*
 * My Badge: three tabs.
 *   My Code      the user's QR code
 *   Scan         camera scanner, and "Add Manually" to type a QR code
 *   My Contacts  people added by scanning or after a 1-on-1. Each card has
 *                "Add" (saves the contact as a .vcf file). "Export" saves
 *                all contacts as a .csv file.
 */
public class Badge_Page {

    private final WebDriver driver;
    private final WaitUtils wait;

    private static final String PAGE = "//section[contains(@class,'wrapper')]";

    private static final String OPEN_MODAL =
            "//div[contains(concat(' ', normalize-space(@class), ' '), ' modal ')"
            + " and contains(concat(' ', normalize-space(@class), ' '), ' show ')]";

    public Badge_Page(WebDriver driver) {

        this.driver = driver;
        this.wait = new WaitUtils(driver);
    }

    public void open(String tab) {

        driver.get(ConfigReader.getPageUrl("/badge/" + tab));
    }

    // ============================================================
    // MY CODE
    // ============================================================

    // The QR code is drawn as an image or a canvas
    public boolean isQrCodeShown() {

        return wait.isVisible(By.xpath(PAGE + "//*[self::img or self::canvas or self::*[name()='svg' and @width > 100]]"
                + "[not(ancestor::a[contains(@class,'circle')])]"), 15);
    }

    // ============================================================
    // SCAN > ADD MANUALLY
    // ============================================================

    private final @NonNull By QR_CODE_BOX = By.id("qrcode");

    public void openAddManually() {

        wait.jsClick(By.xpath(PAGE + "//button[normalize-space()='Add Manually']"));

        wait.waitForVisible(QR_CODE_BOX);
    }

    // Types the code and presses Submit. Returns what the app says
    // (an error under the box, or a pop-up message), or "".
    public String submitQrCode(String code) {

        wait.clearAndType(QR_CODE_BOX, code);

        wait.jsClick(By.xpath(OPEN_MODAL + "//button[normalize-space()='Submit']"));

        By feedback = By.xpath(OPEN_MODAL + "//*[contains(@class,'text-danger') or contains(@class,'invalid-feedback')]"
                + "[string-length(normalize-space()) > 0]"
                + " | //div[contains(@class,'toast')][string-length(normalize-space()) > 0]");

        return wait.getTextIfVisible(feedback, 8).replaceAll("\\s+", " ").trim();
    }

    public boolean isAddManuallyOpen() {

        return wait.isVisible(By.xpath(OPEN_MODAL + "//input[@id='qrcode']"), 2);
    }

    // ============================================================
    // MY CONTACTS
    // ============================================================

    private final @NonNull By FILTER_BUTTON = By.xpath(PAGE + "//a[@data-bs-toggle='dropdown' and contains(@class,'mw-150')]");

    // "Total Count (1)"
    public String getContactCountText() {

        return wait.getTextIfVisible(By.xpath(PAGE + "//*[starts-with(normalize-space(),'Total Count')]"), 15);
    }

    public String getFilter() {

        return wait.waitForVisible(FILTER_BUTTON).getText().trim();
    }

    public List<String> getFilterChoices() {

        wait.jsClick(FILTER_BUTTON);

        By options = By.xpath(PAGE + "//ul[contains(@class,'dropdown-menu')]//a");

        wait.isVisibleCount(options, 1, 5);

        List<String> choices = driver.findElements(options).stream()
                .map(e -> WaitUtils.attribute(e, "textContent").trim()).toList();

        wait.jsClick(FILTER_BUTTON);

        return choices;
    }

    public void chooseFilter(String choice) {

        wait.jsClick(FILTER_BUTTON);

        wait.jsClick(By.xpath(PAGE + "//ul[contains(@class,'dropdown-menu')]//a[normalize-space()="
                + Module_Page.text(choice) + "]"));

        try {
            wait.until(d -> getFilter().equals(choice));
            Thread.sleep(2000);
        } catch (Exception ignored) {
            // the test checks getFilter()
        }
    }

    // Emails on the contact cards
    public List<String> getContactEmails() {

        return driver.findElements(By.xpath(PAGE + "//a[starts-with(@href,'mailto:')]")).stream()
                .filter(el -> el.isDisplayed())
                .map(e -> e.getText().trim())
                .toList();
    }

    // Clicks "Add" on the card of this email (downloads a .vcf)
    public void clickAddOnContact(String email) {

        wait.jsClick(By.xpath(PAGE + "//a[@href=" + Module_Page.text("mailto:" + email)
                + "]/ancestor::div[.//a[normalize-space()='Add']][1]//a[normalize-space()='Add']"));
    }

    public void clickExport() {

        wait.jsClick(By.xpath(PAGE + "//button[normalize-space()='Export']"));
    }
}
