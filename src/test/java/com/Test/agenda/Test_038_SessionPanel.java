package com.Test.agenda;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.App_Page;
import com.Page.Login_Page;
import com.Page.Networking_Page;
import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

/*
 * Inside a session: the tabs of the session panel (Ask A Question,
 * Feedback, Polls), its Add to calendar choices, and the Watch button
 * on sessions that are streamed.
 *
 * Questions and feedback are never sent: the tabs are only opened.
 */
public class Test_038_SessionPanel extends Base {

    private static final String PANEL = Networking_Page.OPEN_PANEL;

    private App_Page app;
    private WaitUtils wait;

    private void login() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        app = new App_Page(driver);
        wait = new WaitUtils(driver);
    }

    private Object js(String script, Object... args) {

        return ((JavascriptExecutor) driver).executeScript(script, args);
    }

    // Opens AI Recommended sessions (always filled for the test user) and the first session in it
    private String openFirstSession() {

        app.open("sessions/ai");

        List<String> titles = app.getSessionTitles();

        if (titles.isEmpty()) {
            throw new SkipException("AI Recommended has no session to open.");
        }

        app.openSessionDetails(titles.get(0));

        return titles.get(0);
    }

    // Clicks the tab in the open panel whose text is exactly this
    private boolean clickPanelTab(String label) {

        Object clicked = js("const p=[...document.querySelectorAll('.offcanvas.show')].pop(); if (!p) return false;"
                + " const e=[...p.querySelectorAll('a,button,li,span,div')].find(e => e.children.length <= 2"
                + "   && e.innerText && e.innerText.trim() === arguments[0] && e.offsetParent);"
                + " if (!e) return false; (e.closest('a,button,li') || e).click(); return true;", label);

        App_Page.sleep(1500);

        return Boolean.TRUE.equals(clicked);
    }

    /*
     * The session panel has three tabs. Each opens its own content:
     *   Ask A Question - a question box (nothing is sent)
     *   Feedback       - the feedback questions, or a note that it was given
     *   Polls          - the session's polls, or "No Active Poll Yet!"
     */
    @Test
    public void verifySessionPanelTabs() {

        login();

        String title = openFirstSession();

        String panel = app.openPanelText();

        System.out.println("Session panel (" + title + "): " + panel);

        SoftAssert softAssert = new SoftAssert();

        for (String tab : new String[]{"Ask A Question", "Feedback", "Polls"}) {
            softAssert.assertTrue(panel.contains(tab), "The session panel has no '" + tab + "' tab.");
        }

        // Ask A Question: a question box appears
        softAssert.assertTrue(clickPanelTab("Ask A Question"), "Could not click 'Ask A Question'.");
        softAssert.assertTrue(wait.isVisible(By.xpath(PANEL + "//textarea"), 8),
                "'Ask A Question' shows no box to type the question.");

        // Feedback and Polls: each shows something (content or a message)
        for (String tab : new String[]{"Feedback", "Polls"}) {

            String before = app.openPanelText();

            softAssert.assertTrue(clickPanelTab(tab), "Could not click '" + tab + "'.");

            String after = app.openPanelText();

            System.out.println(tab + " tab: " + after);

            softAssert.assertTrue(after.length() > title.length(), "The '" + tab + "' tab is empty.");
            softAssert.assertFalse(after.equals(before) && tab.equals("Polls") && !after.contains("Poll"),
                    "The 'Polls' tab did not open.");
        }

        app.closePanel();

        softAssert.assertEquals(app.openPanelCount(), 0, "The session panel did not close.");

        softAssert.assertAll();
    }

    /*
     * The Add button in the session panel offers Google, Outlook and Apple
     * calendars, each pointing at this session.
     */
    @Test
    public void verifySessionPanelCalendarChoices() {

        login();

        openFirstSession();

        List<String> choices = new ArrayList<>();
        List<String> links = new ArrayList<>();

        for (var a : driver.findElements(By.xpath(PANEL + "//a[contains(@href,'/api/calendar/session/')]"))) {
            choices.add(a.getAttribute("textContent").trim().toLowerCase());
            links.add(a.getAttribute("href"));
        }

        System.out.println("Calendar choices: " + choices);

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(Set.copyOf(choices).containsAll(List.of("google", "outlook", "apple")),
                "The panel's Add button does not offer Google, Outlook and Apple: " + choices);

        softAssert.assertEquals(links.stream().map(l -> l.replaceAll(".*/session/[a-z]+/", "")).distinct().count(), 1L,
                "The calendar links point at different sessions: " + links);

        app.closePanel();

        softAssert.assertAll();
    }

    /*
     * A streamed session has a Watch button. It opens the stream: a new page
     * or tab, or a player panel. The test closes it again.
     */
    @Test
    public void verifyWatchOpensTheStream() {

        login();

        app.open("sessions/ai");

        By watch = By.xpath("(" + App_Page.PAGE + "//a[normalize-space()='Watch']" + App_Page.NOT_IN_PANEL + ")[1]");

        if (!wait.isVisible(watch, 10)) {
            app.open("sessions/mine");
        }

        if (!wait.isVisible(watch, 10)) {
            throw new SkipException("No session has a Watch button now.");
        }

        String home = driver.getWindowHandle();
        String url = driver.getCurrentUrl();
        int tabs = driver.getWindowHandles().size();

        wait.jsClick(watch);
        App_Page.sleep(4000);

        boolean newTab = driver.getWindowHandles().size() > tabs;
        boolean moved = !driver.getCurrentUrl().equals(url);
        boolean panel = app.openPanelCount() > 0 || !app.openPanelText().isBlank();

        String where = newTab ? "new tab" : moved ? driver.getCurrentUrl() : panel ? "panel: " + app.openPanelText() : "nothing";

        System.out.println("Watch opened: " + where);

        Assert.assertTrue(newTab || moved || panel, "Watch did nothing.");

        if (newTab) {

            for (String handle : driver.getWindowHandles()) {
                if (!handle.equals(home)) {
                    driver.switchTo().window(handle);
                    Assert.assertFalse(driver.getCurrentUrl().isBlank(), "The stream tab has no address.");
                    driver.close();
                }
            }

            driver.switchTo().window(home);
        }
    }
}
