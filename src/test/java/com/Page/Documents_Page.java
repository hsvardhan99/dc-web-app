package com.Page;

import java.util.List;

import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import com.Utils.AppNames;

import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

/*
 * Documents, wherever the app lists them:
 *   Resource Center (/resourceCenter)   documents from the organiser
 *   Briefcase (/briefcase)              documents the user saved
 *   Exhibitor Details > Documents       documents of one exhibitor
 *
 * Each row has the document name and a briefcase button that adds the
 * document to the Briefcase or takes it out (yellow when it is in).
 * Clicking a name in Resource Center opens the "Document" viewer, which
 * draws the PDF and has a download button at the top.
 */
public class Documents_Page {

    private final WebDriver driver;
    private final WaitUtils wait;

    private static final String PAGE = "//section[contains(@class,'wrapper')]";

    // Rows of documents: on the page, or in the open Documents panel of an exhibitor
    private static final String ROWS =
            "//div[contains(@class,'bg-light') and contains(@class,'rounded-1x')]"
            + "/div[contains(@class,'d-flex') and .//p]";

    private static final String VIEWER =
            Networking_Page.OPEN_PANEL + "[.//*[normalize-space()='Document']][.//*[@id='pdfViewerContainer']]";

    public Documents_Page(WebDriver driver) {

        this.driver = driver;
        this.wait = new WaitUtils(driver);
    }

    // ============================================================
    // OPEN
    // ============================================================

    public void openResourceCenter() {

        open("resourceCenter");
    }

    public void openBriefcase() {

        open("briefcase");
    }

    private void open(String page) {

        driver.get(ConfigReader.getPageUrl("/" + page));

        // documents, or the empty message
        wait.until(d -> !d.findElements(By.xpath(PAGE + ROWS)).isEmpty()
                || !d.findElements(By.xpath(PAGE + "//h3[normalize-space()='No Data Found!']")).isEmpty());
    }

    // ============================================================
    // LIST
    // ============================================================

    // Where the rows are: the open panel if there is one, else the page
    private String scope() {

        return driver.findElements(By.xpath(Networking_Page.OPEN_PANEL + ROWS)).isEmpty()
                ? PAGE : Networking_Page.OPEN_PANEL;
    }

    // The list is drawn again when data arrives, so a read is retried if it breaks
    public List<String> getDocumentNames() {

        for (int attempt = 1; ; attempt++) {

            try {
                Thread.sleep(1000);

                return driver.findElements(By.xpath(scope() + ROWS + "//p")).stream()
                        .filter(el -> el.isDisplayed())
                        .map(e -> e.getText().trim())
                        .toList();

            } catch (org.openqa.selenium.StaleElementReferenceException e) {

                if (attempt == 5) {
                    throw e;
                }

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return List.of();
            }
        }
    }

    public boolean isNoDataShown() {

        return wait.isVisible(By.xpath(PAGE + "//h3[normalize-space()='No Data Found!']"), 5);
    }

    private @NonNull By briefcaseButton(String name) {

        return By.xpath(scope() + ROWS + "[.//p[normalize-space()=" + Module_Page.text(name) + "]]//a");
    }

    // True when the document is in the Briefcase (its button is yellow)
    public boolean isInBriefcase(String name) {

        for (int attempt = 1; ; attempt++) {

            try {
                String css = driver.findElement(briefcaseButton(name)).getAttribute("class");

                return css != null && css.contains("text-warning");

            } catch (org.openqa.selenium.StaleElementReferenceException e) {

                if (attempt == 5) {
                    throw e;
                }
            }
        }
    }

    // Adds the document to the Briefcase, or takes it out
    public void toggleBriefcase(String name) {

        boolean before = isInBriefcase(name);

        wait.jsClick(briefcaseButton(name));

        try {
            wait.until(d -> d.findElements(briefcaseButton(name)).isEmpty() || isInBriefcase(name) != before);
            Thread.sleep(1000);
        } catch (Exception ignored) {
            // the test checks the result
        }
    }

    // ============================================================
    // VIEWER
    // ============================================================

    // Clicks the document name: opens the "Document" viewer
    public void openDocument(String name) {

        WebElement row = wait.waitForVisible(By.xpath(scope() + ROWS + "//p[normalize-space()="
                + Module_Page.text(name) + "]/parent::div"));

        wait.safeClick(row);
    }

    public boolean isViewerOpen(int seconds) {

        return wait.isVisible(By.xpath(VIEWER), seconds);
    }

    /*
     * What a document that is no PDF opened: the address of the new tab (which is
     * closed again) or of the content in the picture viewer. "" when nothing is shown.
     */
    public String openedInsteadOfViewer(String page) {

        for (String handle : driver.getWindowHandles()) {

            if (!handle.equals(page)) {

                driver.switchTo().window(handle);
                String address = WaitUtils.currentUrl(driver);
                driver.close();
                driver.switchTo().window(page);

                return address.startsWith("http") ? address : "";
            }
        }

        By content = By.cssSelector(".fancybox__container img, .fancybox__container iframe");

        return wait.isVisible(content, 10) ? WaitUtils.attribute(driver.findElement(content), "src") : "";
    }

    // Pages of the PDF drawn in the viewer
    public int getViewerPageCount() {

        try {
            wait.until(d -> !d.findElements(By.xpath(VIEWER + "//canvas")).isEmpty());
        } catch (Exception e) {
            return 0;
        }

        return driver.findElements(By.xpath(VIEWER + "//canvas")).size();
    }

    // The link above the PDF (the header link next to the title is Close)
    private final @NonNull By VIEWER_DOWNLOAD = By.xpath(VIEWER
            + "//div[contains(@class,'offcanvas-body')]//div[contains(@class,'justify-content-end')]//a");

    // Width x height of the download button, e.g. "24x24" ("0x0" when it cannot be seen)
    public String getDownloadButtonSize() {

        List<WebElement> link = driver.findElements(VIEWER_DOWNLOAD);

        if (link.isEmpty()) {
            return "missing";
        }

        return link.get(0).getRect().getWidth() + "x" + link.get(0).getRect().getHeight();
    }

    /*
     * Clicks the download button with JavaScript. A user cannot click it
     * while it has no size (see the agenda bug), but the code behind it
     * can still be checked this way.
     */
    public void clickDownloadInViewer() {

        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", wait.waitForPresence(VIEWER_DOWNLOAD));
    }

    public void closeViewer() {

        wait.jsClick(By.xpath(VIEWER + "//a[@aria-label='Close']"));

        wait.waitForInvisible(By.xpath(VIEWER));
    }

    // ============================================================
    // EXHIBITOR DETAILS
    // ============================================================

    // Opens the exhibitor from the Exhibitors page by clicking its name
    public void openExhibitor(String name) {

        driver.get(ConfigReader.getPageUrl("/directory/exhibitors"));

        // Compared without capitals: the page shows some names with other capitals than it stores
        String anyCase = "translate(normalize-space(),'ABCDEFGHIJKLMNOPQRSTUVWXYZ','abcdefghijklmnopqrstuvwxyz')";
        By card = By.xpath("(" + PAGE + "//*[self::h4 or self::h5 or self::h3 or self::p or self::b]"
                + "[" + anyCase + "=" + Module_Page.text(name.toLowerCase()) + "])[1]");

        // Load More repeats some exhibitors and never shows others, so the exhibitor is searched
        if (!wait.isVisible(card, 3)) {

            By search = By.xpath("//main//input[@name='text']");

            wait.clearAndType(search, name);
            driver.findElement(search).sendKeys(Keys.ENTER);
        }

        wait.jsClick(card);

        wait.until(d -> WaitUtils.currentUrl(d).contains("/directory/exhibitor/"));

        wait.waitForVisible(By.xpath(PAGE + "//h1[normalize-space()='" + AppNames.EXHIBITOR_DETAILS + "']"));
    }

    public String getExhibitorName() {

        return wait.waitForVisible(By.xpath(PAGE + "//h5")).getText().trim();
    }

    // "Booth No. 09 | Hall No. 3"
    public String getExhibitorBooth() {

        return wait.waitForVisible(By.xpath(PAGE + "//h5/following-sibling::p")).getText().trim();
    }

    // The buttons under the banner: Videos, Documents, Ask A Question, Feedback
    public List<String> getExhibitorSections() {

        return driver.findElements(By.xpath("//ul[@id='scrolling']/li")).stream()
                .map(e -> WaitUtils.attribute(e, "textContent").trim())
                .toList();
    }

    public void openExhibitorSection(String section) {

        wait.jsClick(By.xpath("//ul[@id='scrolling']/li[normalize-space()=" + Module_Page.text(section) + "]/div"));
    }

    // Text of the side panel with this title (Videos, Documents, ...)
    public String getPanelText(String title) {

        By panel = By.xpath(Networking_Page.OPEN_PANEL + "[.//*[contains(@class,'offcanvas-title') and normalize-space()="
                + Module_Page.text(title) + "]]");

        wait.waitForVisible(panel);

        // wait for the placeholders to be replaced by content
        try {
            wait.until(d -> d.findElements(By.xpath(Networking_Page.OPEN_PANEL + "//*[contains(@class,'placeholder')]")).isEmpty());
        } catch (Exception ignored) {
            // empty panels keep no placeholders either
        }

        return driver.findElement(panel).getText().trim();
    }
}
