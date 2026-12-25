package com.Page;

import java.nio.file.Path;
import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

/*
 * Travel Desk > Flight Details. Arrival and Departure cards. A card with a
 * ticket shows the file name with view and download icons. "Add Details"
 * opens a form (flight, PNR, terminals and a ticket PDF/photo).
 */
public class Travel_Page {

    private final WebDriver driver;
    private final WaitUtils wait;

    private static final String PAGE = "//section[contains(@class,'wrapper')]";

    private static final String FORM = Networking_Page.OPEN_PANEL + "[.//input[@name='flight_name']]";

    public Travel_Page(WebDriver driver) {

        this.driver = driver;
        this.wait = new WaitUtils(driver);
    }

    public void open() {

        driver.get(ConfigReader.getPageUrl("/travel/travel-desk"));

        wait.waitForVisible(By.xpath(PAGE + "//*[normalize-space()='Arrival Details' or normalize-space()='Departure Details']"));
    }

    // File names of the tickets shown, e.g. "1796965421-6b1b842dcca68.pdf"
    public List<String> getTicketFiles() {

        // The titles show first; the ticket, or "No Details Found!", comes a moment later
        wait.isVisible(By.xpath(PAGE + "//p[contains(@class,'text-break')] | " + PAGE
                + "//*[normalize-space()='No Details Found!']"), 15);

        return driver.findElements(By.xpath(PAGE + "//p[contains(@class,'text-break')]")).stream()
                .filter(el -> el.isDisplayed())
                .map(e -> e.getText().trim())
                .filter(t -> t.matches("(?i).+\\.(pdf|png|jpe?g)"))
                .toList();
    }

    // The last icon on the ticket row is the download
    public void downloadTicket(String fileName) {

        WebElement icon = wait.waitForPresence(By.xpath(PAGE + "//p[normalize-space()=" + Module_Page.text(fileName)
                + "]/ancestor::div[contains(@class,'gap-2')][1]/*[name()='svg'][last()]"));

        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].dispatchEvent(new MouseEvent('click', {bubbles: true}));", icon);
    }

    // ============================================================
    // ADD DETAILS FORM
    // ============================================================

    public void openAddDetails() {

        wait.jsClick(By.xpath(PAGE + "//a[normalize-space()='Add Details']"));

        wait.waitForVisible(By.xpath(FORM));
    }

    public void clickSave() {

        wait.jsClick(By.xpath(FORM + "//button[normalize-space()='Save Changes']"));
    }

    // Error messages under the fields
    public List<String> getErrors() {

        wait.isVisible(By.xpath(FORM + "//*[contains(@class,'text-danger')]"), 5);

        return driver.findElements(By.xpath(FORM + "//*[contains(@class,'text-danger')]")).stream()
                .filter(el -> el.isDisplayed())
                .map(e -> e.getText().trim())
                .filter(t -> !t.isEmpty())
                .toList();
    }

    public void type(String field, String value) {

        WebElement box = wait.waitForVisible(By.xpath(FORM + "//input[@name=" + Module_Page.text(field) + "]"));

        box.clear();
        box.sendKeys(value);
    }

    public void attachTicket(Path file) {

        driver.findElement(By.xpath(FORM + "//input[@name='ticket_pdf']")).sendKeys(file.toAbsolutePath().toString());
    }

    // Name of the file chosen in the ticket field, or ""
    public String getAttachedTicket() {

        Object name = ((JavascriptExecutor) driver).executeScript(
                "const i = arguments[0]; return i.files.length ? i.files[0].name : '';",
                driver.findElement(By.xpath(FORM + "//input[@name='ticket_pdf']")));

        return String.valueOf(name);
    }

    // File types the ticket field accepts, e.g. ".pdf, .png, .jpg, .jpeg"
    public String getAcceptedTicketTypes() {

        return driver.findElement(By.xpath(FORM + "//input[@name='ticket_pdf']")).getAttribute("accept");
    }

    // Closes the form without saving (reloads the page)
    public void closeWithoutSaving() {

        driver.navigate().refresh();
    }
}
