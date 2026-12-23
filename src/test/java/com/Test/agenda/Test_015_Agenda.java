package com.Test.agenda;

import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.testng.Assert;
import org.testng.annotations.Test;

import com.Base.Base;
import com.Listeners.RetryAnalizer;
import com.Page.Module_Page;
import com.Utils.AppNames;
import com.Utils.WaitUtils;

// Agenda in the side menu. No login needed.
// It shows the agenda PDF: staging on its own page (/agenda), production in a
// panel on top of the page.
public class Test_015_Agenda extends Base {

    private final @NonNull By AGENDA_MENU = By.xpath("//aside//a[normalize-space()='Agenda']");

    // The PDF is drawn on a canvas inside this box
    private final @NonNull By PDF_PAGE = By.xpath("//div[@id='pdfViewerContainer']//canvas");

    // "Agenda" at the top of the page or panel
    private final @NonNull By TITLE = By.xpath("//*[self::h1 or self::h2][normalize-space()='Agenda']");

    // The download button, just above the PDF
    private final @NonNull By DOWNLOAD = By.xpath("//div[@id='pdfViewerContainer']"
            + "/preceding-sibling::div[contains(@class,'justify-content-end')]//a");

    // Production only: the back arrow of the panel
    private final @NonNull By CLOSE_PANEL =
            By.xpath("//div[contains(@class,'offcanvas') and contains(@class,'show')]//a[@aria-label='Close']");

    // The PDF is sometimes slow to download and draw
    private static final int PDF_WAIT_SECONDS = 45;

    // Clicks Agenda in the side menu and waits for it
    private WaitUtils openAgenda() {

        WaitUtils wait = new WaitUtils(driver);

        wait.waitForPageLoad();

        wait.safeClick(AGENDA_MENU);

        Assert.assertTrue(wait.isVisible(TITLE), "Agenda did not open.");

        return wait;
    }

    // Positive: Agenda opens and the PDF is drawn
    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifyAgendaOpens() {

        WaitUtils wait = openAgenda();

        Assert.assertTrue(
                wait.isVisible(PDF_PAGE, PDF_WAIT_SECONDS),
                "The agenda PDF did not appear within " + PDF_WAIT_SECONDS + " seconds."
        );

        WebElement page = driver.findElement(PDF_PAGE);

        Assert.assertTrue(
                page.getSize().getHeight() > 0 && page.getSize().getWidth() > 0,
                "The agenda PDF was not drawn."
        );
    }

    // Positive: the agenda can be downloaded (the button must be visible)
    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifyAgendaDownloadButtonIsShown() {

        WaitUtils wait = openAgenda();

        Assert.assertTrue(
                wait.isVisible(PDF_PAGE, PDF_WAIT_SECONDS),
                "The agenda PDF did not appear within " + PDF_WAIT_SECONDS + " seconds."
        );

        Assert.assertTrue(wait.isVisible(DOWNLOAD, 5), "The download button is not visible.");
    }

    // Positive: closing Agenda (staging: the browser's Back button) shows Home again
    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifyAgendaCloses() {

        WaitUtils wait = openAgenda();

        if (AppNames.STAGING) {
            driver.navigate().back();
        } else {
            wait.safeClick(CLOSE_PANEL);
        }

        Assert.assertTrue(new Module_Page(driver).isUrlContaining("/home"), "Home is not shown after closing Agenda.");

        Assert.assertTrue(wait.waitForInvisible(PDF_PAGE), "The agenda PDF is still shown on Home.");
    }
}
