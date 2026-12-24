package com.Test.downloads;

import java.util.Objects;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.Badge_Page;
import com.Page.Documents_Page;
import com.Page.Login_Page;
import com.Page.Travel_Page;
import com.Utils.ConfigReader;
import com.Utils.DownloadUtils;
import com.Utils.WaitUtils;

/*
 * Everything the app lets you download. Each test checks that a real
 * file arrives in the browser's download folder, and what is in it.
 */
public class Test_029_Downloads extends Base {

    private void login() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));
    }

    /*
     * Resource Center: every document opens in the viewer (the PDF is
     * drawn), and its download button gives a real PDF.
     *
     * The button is also checked for size: today it is 0 x 0, so users
     * cannot see it (same as the Agenda bug), and that check fails.
     */
    @Test
    public void verifyResourceCenterDocumentsOpenAndDownload() {

        login();

        Documents_Page docs = new Documents_Page(driver);

        docs.openResourceCenter();

        List<String> names = docs.getDocumentNames();

        Assert.assertFalse(names.isEmpty(), "Resource Center has no documents.");

        SoftAssert softAssert = new SoftAssert();

        Path folder = downloadFolder(driver);

        for (String name : names) {

            docs.openResourceCenter();

            String page = driver.getWindowHandle();
            List<Path> earlier = DownloadUtils.files(folder);

            docs.openDocument(name);

            // A link document opens in a new tab, a picture in the picture viewer
            if (!docs.isViewerOpen(8)) {

                // This Chrome saves a linked PDF instead of showing it in its tab
                Path linked = DownloadUtils.waitForNewFile(folder, earlier, ".pdf", 5);

                String opened = linked != null ? linked.getFileName().toString() : docs.openedInsteadOfViewer(page);

                System.out.println(name + " -> " + opened);
                softAssert.assertFalse(opened.isEmpty(), name + ": neither a document, a new tab nor a picture opened.");
                continue;
            }

            softAssert.assertTrue(docs.getViewerPageCount() > 0, name + ": the PDF is not drawn in the viewer.");

            String size = docs.getDownloadButtonSize();

            softAssert.assertFalse(size.equals("0x0") || size.equals("missing"),
                    name + ": the download button cannot be seen (size " + size + ").");

            List<Path> before = DownloadUtils.files(folder);

            docs.clickDownloadInViewer();

            Path file = DownloadUtils.waitForNewFile(folder, before, ".pdf", 30);

            if (file == null) {
                softAssert.fail(name + ": nothing was downloaded.");
            } else {
                softAssert.assertTrue(DownloadUtils.isPdf(file), name + ": the download is not a PDF: " + file.getFileName());
                softAssert.assertTrue(DownloadUtils.size(file) > 500, name + ": the PDF is almost empty: " + DownloadUtils.size(file) + " bytes");
                System.out.println(name + " -> " + file.getFileName() + " (" + DownloadUtils.size(file) + " bytes)");
            }

            docs.closeViewer();
        }

        softAssert.assertAll();
    }

    // Agenda (side menu) opens the agenda PDF; its download gives a real PDF
    @Test
    public void verifyAgendaDownloadsAPdf() {

        login();

        driver.get(ConfigReader.getProperty("url"));

        WaitUtils wait = new WaitUtils(driver);

        wait.jsClick(By.xpath("//aside//a[normalize-space()='Agenda']"));

        Documents_Page docs = new Documents_Page(driver);

        Assert.assertTrue(docs.isViewerOpen(20) || wait.isVisible(By.id("pdfViewerContainer"), 5),
                "Agenda did not open the PDF.");

        List<Path> before = DownloadUtils.files(downloadFolder(driver));

        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", wait.waitForPresence(
                By.xpath("//*[@id='pdfViewerContainer']/preceding-sibling::div[contains(@class,'justify-content-end')]//a")));

        Path file = DownloadUtils.waitForNewFile(downloadFolder(driver), before, ".pdf", 30);

        Assert.assertNotNull(file, "Agenda: nothing was downloaded.");
        Assert.assertTrue(DownloadUtils.isPdf(file), "Agenda: the download is not a PDF: " + file.getFileName());
    }

    // Travel Desk: the flight ticket downloads with its own file name, as a real file
    @Test
    public void verifyTravelTicketDownloads() {

        login();

        Travel_Page travel = new Travel_Page(driver);

        travel.open();

        List<String> tickets = travel.getTicketFiles();

        if (tickets.isEmpty()) {
            throw new SkipException("This user has no flight ticket in Travel Desk.");
        }

        SoftAssert softAssert = new SoftAssert();

        for (String ticket : tickets) {

            List<Path> before = DownloadUtils.files(downloadFolder(driver));

            travel.downloadTicket(ticket);

            String ending = ticket.substring(ticket.lastIndexOf('.'));

            Path file = DownloadUtils.waitForNewFile(downloadFolder(driver), before, ending, 30);

            if (file == null) {
                softAssert.fail("Ticket " + ticket + " was not downloaded.");
                continue;
            }

            softAssert.assertEquals(file.getFileName().toString(), ticket, "Downloaded ticket file name.");

            if (ending.equalsIgnoreCase(".pdf")) {
                softAssert.assertTrue(DownloadUtils.isPdf(file), "Ticket " + ticket + " is not a real PDF.");
            }

            softAssert.assertTrue(DownloadUtils.size(file) > 0, "Ticket " + ticket + " is empty.");
        }

        softAssert.assertAll();
    }

    // My Contacts > Export gives a CSV with a header row and one row per contact
    @Test
    public void verifyContactsExportCsv() {

        login();

        Badge_Page badge = new Badge_Page(driver);

        badge.open("contacts");

        String count = badge.getContactCountText();

        List<String> emails = badge.getContactEmails();

        List<Path> before = DownloadUtils.files(downloadFolder(driver));

        badge.clickExport();

        Path file = DownloadUtils.waitForNewFile(downloadFolder(driver), before, ".csv", 30);

        Assert.assertNotNull(file, "Export did not download a CSV.");

        String csv = DownloadUtils.read(file);

        System.out.println(count + "\n" + csv);

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(csv.startsWith("Name,Company,Position,Email,Mobile,Note"), "CSV header row: " + csv.lines().findFirst().orElse(""));

        softAssert.assertEquals(csv.strip().lines().count() - 1, (long) emails.size(),
                "CSV rows vs contacts on the page (" + count + ").");

        for (String email : emails) {
            softAssert.assertTrue(csv.contains(email), "CSV is missing the contact " + email);
        }

        softAssert.assertAll();
    }

    /*
     * My Contacts > Add saves a contact card (.vcf). The card must carry
     * the person's name.
     *
     * Today it does not: the file is "undefined_undefined.vcf" and the name
     * inside is "undefined undefined", so this test fails until it is fixed.
     */
    @Test
    public void verifyContactCardHasTheName() {

        login();

        Badge_Page badge = new Badge_Page(driver);

        badge.open("contacts");

        badge.getContactCountText();

        List<String> emails = badge.getContactEmails();

        if (emails.isEmpty()) {
            throw new SkipException("This user has no contacts.");
        }

        String email = emails.get(0);

        // The name on that card
        String name = driver.findElement(By.xpath("//a[@href='mailto:" + email + "']/ancestor::div[.//h4 or .//h5][1]//*[self::h4 or self::h5][1]"))
                .getText().trim();

        List<Path> before = DownloadUtils.files(downloadFolder(driver));

        badge.clickAddOnContact(email);

        Path file = DownloadUtils.waitForNewFile(downloadFolder(driver), before, ".vcf", 30);

        Assert.assertNotNull(file, "Add did not download a contact card.");

        String card = DownloadUtils.read(file);

        System.out.println(file.getFileName() + "\n" + card);

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(card.contains("BEGIN:VCARD") && card.contains("END:VCARD"), "Not a vCard: " + card);
        softAssert.assertTrue(card.contains("EMAIL:" + email), "The card has no email " + email);
        softAssert.assertTrue(card.contains("FN:" + name), "The card does not carry the name '" + name + "':\n" + card);
        softAssert.assertFalse(card.contains("undefined"), "The card contains 'undefined':\n" + card);
        softAssert.assertFalse(file.getFileName().toString().contains("undefined"), "File name: " + file.getFileName());

        softAssert.assertAll();
    }

    /*
     * Favourites > Sessions > Add: Google, Outlook and Apple. Outlook and
     * Apple give an .ics calendar file for that session; Google opens
     * Google Calendar.
     */
    @Test
    @SuppressWarnings("unchecked")
    public void verifyAddSessionToCalendar() {

        login();

        driver.get(ConfigReader.getPageUrl("/favourite/agenda"));

        WaitUtils wait = new WaitUtils(driver);

        By addButton = By.xpath("(//section[contains(@class,'wrapper')]//*[self::a or self::button][normalize-space()='Add'])[1]");

        if (!wait.isVisible(addButton, 15)) {
            throw new SkipException("No favourite session with an Add button.");
        }

        String page = driver.findElement(By.xpath("//section[contains(@class,'wrapper')]")).getText();

        wait.jsClick(addButton);

        By links = By.xpath("//*[contains(@class,'dropdown-menu') and contains(@class,'show')]//a[contains(@href,'/api/calendar/')]");

        wait.isVisibleCount(links, 3, 10);

        Map<String, String> hrefs = new java.util.LinkedHashMap<>();

        driver.findElements(links).forEach(a -> hrefs.put(a.getText().trim(), a.getAttribute("href")));

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertEquals(List.copyOf(hrefs.keySet()), List.of("Google", "Outlook", "Apple"), "Calendar choices.");

        for (String app : new String[]{"Outlook", "Apple"}) {

            String href = hrefs.get(app);

            if (href == null) {
                continue;
            }

            Map<String, Object> answer = (Map<String, Object>) ((JavascriptExecutor) driver).executeAsyncScript(
                    "const done = arguments[arguments.length - 1];"
                    + "fetch(arguments[0]).then(async r => done({status: r.status, type: r.headers.get('content-type') || '',"
                    + " name: r.headers.get('content-disposition') || '', body: await r.text()}))"
                    + ".catch(e => done({status: -1, type: '', name: '', body: String(e)}));", href);

            Objects.requireNonNull(answer, app + ": the download check got no answer.");

            String body = String.valueOf(answer.get("body"));

            softAssert.assertEquals(((Number) answer.get("status")).intValue(), 200, app + ": status.");
            softAssert.assertTrue(String.valueOf(answer.get("type")).startsWith("text/calendar"), app + ": not a calendar file: " + answer.get("type"));
            softAssert.assertTrue(String.valueOf(answer.get("name")).contains(".ics"), app + ": not offered as an .ics file: " + answer.get("name"));
            softAssert.assertTrue(body.contains("BEGIN:VEVENT") && body.contains("DTSTART"), app + ": no event in the file.");

            String summary = body.lines().filter(l -> l.startsWith("SUMMARY:")).findFirst().orElse("SUMMARY:").substring(8).trim();

            softAssert.assertTrue(!summary.isEmpty() && page.contains(summary),
                    app + ": the event title '" + summary + "' is not a session on the page.");
        }

        String google = hrefs.get("Google");

        if (google != null) {

            driver.get(google);

            boolean opened = wait.isVisible(By.tagName("body"), 15)
                    && (WaitUtils.currentUrl(driver).contains("calendar.google.com") || WaitUtils.currentUrl(driver).contains("accounts.google.com")
                        // not signed in to Google: it shows the Google Calendar product page
                        || WaitUtils.currentUrl(driver).contains("workspace.google.com") && WaitUtils.currentUrl(driver).contains("calendar"));

            softAssert.assertTrue(opened, "Google did not open Google Calendar: " + driver.getCurrentUrl());
        }

        softAssert.assertAll();
    }
}
