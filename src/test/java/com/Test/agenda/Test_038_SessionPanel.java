package com.Test.agenda;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.App_Page;
import com.Page.Sessions_Page;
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

    private Object js(@NonNull String script, @Nullable Object @NonNull ... args) {

        return ((JavascriptExecutor) driver).executeScript(script, args);
    }

    // How many sessions are opened, at most, to find one with a button
    private static final int SESSIONS_TO_TRY = 15;

    private int sessionsTried;

    /*
     * Opens a session whose panel has this button and returns its title.
     * Not every session has every button, so AI Recommended is tried first,
     * then each day of the event. Skips the test when none has it.
     */
    private String openSessionWith(String button) {

        sessionsTried = 0;

        app.open("sessions/ai");

        String title = openShownSessionWith(button);

        if (title.isEmpty()) {

            Sessions_Page sessions = new Sessions_Page(driver);
            sessions.open();

            for (String day : sessions.getDayLabels()) {

                app.selectSessionDay(day);
                title = openShownSessionWith(button);

                if (!title.isEmpty() || sessionsTried >= SESSIONS_TO_TRY) {
                    break;
                }
            }
        }

        if (title.isEmpty()) {
            throw new SkipException("None of the " + sessionsTried + " sessions opened has '" + button + "'.");
        }

        return title;
    }

    // The same, for the sessions listed now. Returns "" when none has the button.
    private String openShownSessionWith(String button) {

        for (String title : app.getSessionTitles()) {

            if (sessionsTried++ >= SESSIONS_TO_TRY) {
                break;
            }

            app.openSessionDetails(title);

            if (app.waitForPanelText(button, 3)) {
                return title;
            }

            app.closePanel();
        }

        return "";
    }

    // Clicks the tab in the open panel whose text is exactly this
    private boolean clickPanelTab(String label) {

        // Click the innermost element with the text: the click then reaches the
        // element that listens for it, whatever wraps the text
        Object clicked = js("const p=[...document.querySelectorAll('.offcanvas.show')].pop(); if (!p) return false;"
                + " const e=[...p.querySelectorAll('*')].find(e => e.children.length === 0"
                + "   && e.textContent.trim() === arguments[0] && e.offsetParent);"
                + " if (!e) return false; e.click(); return true;", label);

        App_Page.sleep(1500);

        return Boolean.TRUE.equals(clicked);
    }

    /*
     * The session panel has three buttons. Each opens its own panel on top:
     *   Ask A Question - the questions asked so far and an "Ask Question" button (nothing is sent)
     *   Feedback       - "Session Feedback": the form, or when it becomes available
     *   Polls          - "Session Poll": the polls, or when they open
     * Closing that panel goes back to the session.
     */
    @Test
    public void verifySessionPanelTabs() {

        login();

        String title = openSessionWith("Ask A Question");

        String panel = app.openPanelText();

        System.out.println("Session panel (" + title + "): " + panel);

        SoftAssert softAssert = new SoftAssert();

        String[][] tabs = {
                {"Ask A Question", "Ask Question"},
                {"Feedback", "Session Feedback"},
                {"Polls", "Session Poll"}
        };

        for (String[] tab : tabs) {

            softAssert.assertTrue(panel.contains(tab[0]), "The session panel has no '" + tab[0] + "' button.");

            if (!clickPanelTab(tab[0])) {
                softAssert.fail("Could not click '" + tab[0] + "'.");
                continue;
            }

            boolean opened = app.waitForPanelText(tab[1], 10);

            String top = String.valueOf(js("const p=[...document.querySelectorAll('.offcanvas.show')].pop();"
                    + " return p ? p.innerText.replace(/\\s+/g,' ').trim() : '';"));

            System.out.println(tab[0] + " -> " + top);

            softAssert.assertTrue(opened && app.openPanelCount() >= 2, "'" + tab[0] + "' did not open its panel.");
            if (tab[0].equals("Ask A Question")) {
                softAssert.assertTrue(top.contains(title), "'Ask A Question' does not name the session: " + top);
                softAssert.assertTrue(top.contains("No Question Found!") || top.matches(".*\\?.*"),
                        "'Ask A Question' shows neither questions nor 'No Question Found!': " + top);
            }

            app.closePanel();

            softAssert.assertEquals(app.openPanelCount(), 1, "Closing '" + tab[0] + "' did not go back to the session.");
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

        openSessionWith("Add");

        List<String> choices = new ArrayList<>();
        List<String> links = new ArrayList<>();

        for (var a : driver.findElements(By.xpath(PANEL + "//a[contains(@href,'/api/calendar/session/')]"))) {
            choices.add(WaitUtils.attribute(a, "textContent").trim().toLowerCase());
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
        boolean moved = !WaitUtils.currentUrl(driver).equals(url);
        boolean panel = app.openPanelCount() > 0 || !app.openPanelText().isBlank();

        String where = newTab ? "new tab" : moved ? driver.getCurrentUrl() : panel ? "panel: " + app.openPanelText() : "nothing";

        System.out.println("Watch opened: " + where);

        Assert.assertTrue(newTab || moved || panel, "Watch did nothing.");

        if (newTab) {

            for (String handle : driver.getWindowHandles()) {
                if (!handle.equals(home)) {
                    driver.switchTo().window(handle);
                    Assert.assertFalse(WaitUtils.currentUrl(driver).isBlank(), "The stream tab has no address.");
                    driver.close();
                }
            }

            driver.switchTo().window(home);
        }
    }

    // ============================================================
    // NEGATIVE
    // ============================================================

    // Text of the panel on top ("" when none is open)
    private String topPanel() {

        return String.valueOf(js("const p=[...document.querySelectorAll('.offcanvas.show')].pop();"
                + " return p ? p.innerText.replace(/\\s+/g,' ').trim() : '';"));
    }

    // Opens a session, its Ask A Question list, then the question form
    private String openQuestionForm() {

        openSessionWith("Ask A Question");

        Assert.assertTrue(clickPanelTab("Ask A Question") && app.waitForPanelText("Ask Question", 10),
                "'Ask A Question' did not open.");

        String list = topPanel();

        wait.jsClick(By.xpath("(" + PANEL + "//a[normalize-space()='Ask Question'])[last()]"));

        Assert.assertTrue(app.waitForPanelText("Submit Question", 10), "The question form did not open.");

        return list;
    }

    /*
     * Negative: an empty question is not sent. The form stays open (or an
     * error is shown) and no question is added to the list.
     */
    @Test
    public void verifyEmptyQuestionIsNotSubmitted() {

        login();

        String listBefore = openQuestionForm();

        js("const p=[...document.querySelectorAll('.offcanvas.show')].pop(); p.querySelector('textarea').value='';");

        wait.jsClick(By.xpath("(" + PANEL + "//a[normalize-space()='Submit Question'])[last()]"));

        String toast = app.getToast(5);
        App_Page.sleep(1500);

        System.out.println("Empty question: toast='" + toast + "', panel: " + topPanel());

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(topPanel().contains("Question is required") || !toast.isBlank(),
                "An empty question gives no message. Panel: " + topPanel());
        softAssert.assertTrue(topPanel().contains("Submit Question"), "An empty question closed the form.");
        softAssert.assertFalse(toast.toLowerCase().matches(".*(success|submitted|added).*"),
                "An empty question was accepted: " + toast);

        // Back on the list: nothing new
        // The form closes with its × button, not a back arrow
        for (int i = 0; i < 3 && topPanel().contains("Submit Question"); i++) {
            js("const p=[...document.querySelectorAll('.offcanvas.show')].pop();"
                    + " const b=p.querySelector('.btn-close') || p.querySelector('.offcanvas-header a'); if (b) b.click();");
            App_Page.sleep(1500);
        }

        System.out.println("List after: " + topPanel());

        String listAfter = topPanel();

        if (listBefore.contains("No Question Found!")) {
            softAssert.assertTrue(listAfter.contains("No Question Found!"), "An empty question was added to the list: " + listAfter);
        } else {
            softAssert.assertEquals(listAfter, listBefore, "The question list changed after an empty question.");
        }

        softAssert.assertAll();
    }

    /*
     * Negative: the question box takes no more than its limit
     * ("0 / 2043 characters"). Nothing is sent.
     */
    @Test
    public void verifyQuestionLengthLimit() {

        login();

        openQuestionForm();

        String counter = topPanel().replaceAll(".*?(\\d+) / (\\d+) characters.*", "$2");

        Assert.assertTrue(counter.matches("\\d+"), "The question form shows no character limit: " + topPanel());

        int limit = Integer.parseInt(counter);

        By box = By.xpath("(" + PANEL + "//textarea)[last()]");

        driver.findElement(box).sendKeys("Salesforce Einstein question ".repeat(limit / 29 + 5));
        App_Page.sleep(1000);

        int typed = WaitUtils.attribute(driver.findElement(box), "value").length();

        System.out.println("Limit " + limit + ", box holds " + typed + ": " + topPanel().replaceAll(".*?(\\d+ / \\d+ characters).*", "$1"));

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(typed <= limit, "The question box took " + typed + " characters, over the limit of " + limit + ".");
        softAssert.assertTrue(topPanel().contains(Math.min(typed, limit) + " / " + limit), "The counter does not show the typed length.");

        // Leave without sending
        js("const p=[...document.querySelectorAll('.offcanvas.show')].pop(); p.querySelector('textarea').value='';");
        app.closePanel();

        softAssert.assertAll();
    }

    // A day label such as "22 Dec" that is earlier than today (labels it cannot read count as not past)
    private static boolean isBeforeToday(String label) {

        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(\\d{1,2})\\D*(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)", java.util.regex.Pattern.CASE_INSENSITIVE)
                .matcher(label);

        if (!m.find()) {
            return false;
        }

        java.time.LocalDate today = java.time.LocalDate.now();
        java.time.Month month = java.time.Month.from(java.time.format.DateTimeFormatter.ofPattern("MMM", java.util.Locale.ENGLISH)
                .parse(m.group(2).substring(0, 1).toUpperCase() + m.group(2).substring(1, 3).toLowerCase()));

        return java.time.LocalDate.of(today.getYear(), month, Integer.parseInt(m.group(1))).isBefore(today);
    }

    /*
     * Negative: before a session has ended its feedback cannot be given, and
     * before it is live its poll cannot be answered: no rating, choice or
     * submit button is offered.
     */
    @Test
    public void verifyFeedbackAndPollClosedBeforeTheSession() {

        login();

        app.open("sessions/ai");

        // An upcoming session
        String upcoming = String.valueOf(js("const c=[...document.querySelectorAll('section.wrapper .timeline-event')]"
                + ".find(c => !c.closest('.offcanvas') && c.innerText.includes('Upcoming'));"
                + " return c ? c.querySelector('h4').textContent.trim() : '';"));

        // AI Recommended changes from day to day: look on the event days from today on.
        // Past days are left out, since the app also labels some past sessions Upcoming.
        if (upcoming.isBlank()) {

            Sessions_Page sessions = new Sessions_Page(driver);
            sessions.open();

            for (String day : sessions.getDayLabels()) {

                if (isBeforeToday(day)) {
                    continue;
                }

                app.selectSessionDay(day);

                upcoming = String.valueOf(js("const c=[...document.querySelectorAll('section.wrapper .timeline-event')]"
                        + ".find(c => !c.closest('.offcanvas') && c.innerText.includes('Upcoming'));"
                        + " return c ? c.querySelector('h4').textContent.trim() : '';"));

                if (!upcoming.isBlank()) {
                    break;
                }
            }
        }

        if (upcoming.isBlank()) {
            throw new SkipException("No upcoming session to check.");
        }

        app.openSessionDetails(upcoming);

        SoftAssert softAssert = new SoftAssert();

        String[][] tabs = {{"Feedback", "Session Feedback"}, {"Polls", "Session Poll"}};

        for (String[] tab : tabs) {

            clickPanelTab(tab[0]);
            app.waitForPanelText(tab[1], 10);

            Object controls = js("const p=[...document.querySelectorAll('.offcanvas.show')].pop();"
                    + " return [...p.querySelectorAll('input[type=radio], input[type=checkbox], textarea, button, a.btn')]"
                    + ".filter(e => e.offsetParent && !e.classList.contains('btn-close'))"
                    + ".map(e => (e.innerText || e.type || '').trim()).filter(t => /submit|vote|send|radio|checkbox|textarea/i.test(t));");

            System.out.println(upcoming + " > " + tab[0] + ": " + topPanel() + " | answer controls: " + controls);

            softAssert.assertTrue(((java.util.List<?>) controls).isEmpty(),
                    tab[0] + " can be answered before the session: " + controls);

            app.closePanel();
        }

        app.closePanel();

        softAssert.assertAll();
    }
}
