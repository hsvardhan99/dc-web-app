package com.Test.agenda;

import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.testng.Assert;
import org.testng.annotations.Test;

import com.Base.Base;
import com.Listeners.RetryAnalizer;
import com.Utils.WaitUtils;

// Agenda, from the side menu. No login needed.
// It opens a full-screen panel that shows the agenda PDF on the same page.
public class Test_015_Agenda extends Base {

    private final @NonNull By AGENDA_MENU =
            By.xpath("//aside//a[normalize-space()='Agenda']");

    // The open panel with the title "Agenda"
    private static final String PANEL =
            "//div[contains(concat(' ', normalize-space(@class), ' '), ' offcanvas ')"
            + " and contains(concat(' ', normalize-space(@class), ' '), ' show ')]"
            + "[.//h2[normalize-space()='Agenda']]";

    private final @NonNull By AGENDA_PANEL = By.xpath(PANEL);

    // The PDF is drawn on a canvas inside this box
    private final @NonNull By PDF_PAGE = By.xpath(PANEL + "//div[@id='pdfViewerContainer']//canvas");

    private final @NonNull By DOWNLOAD = By.xpath(PANEL + "//icon[@src='download']/parent::a");

    private final @NonNull By CLOSE = By.xpath(PANEL + "//a[@aria-label='Close']");

    // The PDF is sometimes slow to download and draw
    private static final int PDF_WAIT_SECONDS = 45;

    // Positive: Agenda opens the panel and the PDF is drawn
    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifyAgendaOpens() {

        WaitUtils wait = new WaitUtils(driver);

        wait.waitForPageLoad();

        wait.safeClick(AGENDA_MENU);

        Assert.assertTrue(wait.isVisible(AGENDA_PANEL), "The Agenda panel did not open.");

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

        WaitUtils wait = new WaitUtils(driver);

        wait.waitForPageLoad();

        wait.safeClick(AGENDA_MENU);

        Assert.assertTrue(
                wait.isVisible(PDF_PAGE, PDF_WAIT_SECONDS),
                "The agenda PDF did not appear within " + PDF_WAIT_SECONDS + " seconds."
        );

        Assert.assertTrue(
                wait.isVisible(DOWNLOAD, 5),
                "The download button is in the page but has no visible icon (0 x 0 pixels), "
                        + "so users cannot see or click it."
        );
    }

    // Positive: the back arrow closes the Agenda panel
    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifyAgendaCloses() {

        WaitUtils wait = new WaitUtils(driver);

        wait.waitForPageLoad();

        wait.safeClick(AGENDA_MENU);

        wait.waitForVisible(AGENDA_PANEL);

        wait.safeClick(CLOSE);

        Assert.assertTrue(
                wait.waitForInvisible(AGENDA_PANEL),
                "The Agenda panel did not close."
        );
    }
}
