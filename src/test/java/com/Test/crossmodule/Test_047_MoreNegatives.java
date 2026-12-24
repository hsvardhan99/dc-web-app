package com.Test.crossmodule;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.By;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.App_Page;
import com.Page.Login_Page;
import com.Page.Module_Page;
import com.Page.Travel_Page;
import com.Utils.AppNames;
import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

/*
 * Negative scenarios for the modules that had only positive checks:
 * things that must NOT happen or must be refused.
 *
 * Nothing is saved: the travel form is closed without saving and every
 * other check only reads. testng.xml runs each method in its own module.
 */
public class Test_047_MoreNegatives extends Base {

    private App_Page app;

    private void login() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        app = new App_Page(driver);
    }

    private Object js(@NonNull String script, @Nullable Object @NonNull ... args) {

        return ((JavascriptExecutor) driver).executeScript(script, args);
    }

    // ============================================================
    // 13 TRAVEL DESK
    // ============================================================

    /*
     * Negative: the ticket field takes only PDF, PNG and JPG. A text file
     * is refused (not attached, or an error is shown). Never saved.
     */
    @Test
    public void verifyWrongTicketFileTypeIsRefused() throws Exception {

        login();

        Travel_Page travel = new Travel_Page(driver);

        travel.open();
        travel.openAddDetails();

        Path folder = Files.createDirectories(Path.of(System.getProperty("user.dir"), "test-output", "test-files"));
        Path text = folder.resolve("salesforce-ticket-notes.txt");
        Files.writeString(text, "[Automation test] Salesforce ticket notes, not a ticket file");

        travel.attachTicket(text);
        App_Page.sleep(1000);

        String attached = travel.getAttachedTicket();

        travel.clickSave();   // the required fields are empty, so nothing can be saved

        List<String> errors = travel.getErrors();
        String toast = app.getToast(3);

        System.out.println("Text file as ticket: attached='" + attached + "', errors=" + errors + ", toast=" + toast);

        boolean refused = attached.isEmpty()
                || errors.stream().anyMatch(e -> e.toLowerCase().matches(".*(type|must be a file|pdf|png|jpg).*"))
                || toast.toLowerCase().matches(".*(type|format|pdf).*");

        travel.closeWithoutSaving();

        Assert.assertTrue(refused, "A .txt file was accepted as the travel ticket. Errors: " + errors);
    }

    // ============================================================
    // 14 LEADERBOARD
    // ============================================================

    /*
     * Negative: nobody lower on the leaderboard has more points than
     * someone above them.
     */
    @Test
    public void verifyLeaderboardHasNoRankOutOfOrder() {

        login();

        app.open("leaderboard");

        List<Integer> points = new Module_Page(driver).getLeaderboardPoints();

        System.out.println("Leaderboard points from rank 4: " + points);

        Assert.assertFalse(points.isEmpty(), "The leaderboard shows no points.");

        SoftAssert softAssert = new SoftAssert();

        for (int i = 1; i < points.size(); i++) {
            softAssert.assertTrue(points.get(i) <= points.get(i - 1),
                    "Rank " + (i + 4) + " has " + points.get(i) + " points, more than rank " + (i + 3) + " (" + points.get(i - 1) + ").");
        }

        softAssert.assertTrue(points.stream().allMatch(p -> p >= 0), "A leaderboard score is negative: " + points);

        softAssert.assertAll();
    }

    // ============================================================
    // 05 SPEAKERS AND EXHIBITORS
    // ============================================================

    // Names in the main list (below the "Speakers (N)" / "Exhibitors (N)" heading)
    @SuppressWarnings("unchecked")
    private List<String> listNames() {

        return (List<String>) js("const h=[...document.querySelectorAll('section.wrapper h3, section.wrapper h4')]"
                + ".find(e => /^(Speakers|" + AppNames.EXHIBITORS + ") \\(\\d+\\)$/.test(e.textContent.trim()));"
                + " if (!h) return [];"
                + " const all=[...document.querySelectorAll('section.wrapper h4, section.wrapper h5')]"
                + ".filter(e => !e.closest('.offcanvas') && (h.compareDocumentPosition(e) & 4));"
                + " return all.map(e => e.textContent.trim()).filter(t => t);");
    }

    private int listTotal() {

        Object n = js("const h=[...document.querySelectorAll('section.wrapper h3, section.wrapper h4')]"
                + ".find(e => /^(Speakers|" + AppNames.EXHIBITORS + ") \\(\\d+\\)$/.test(e.textContent.trim()));"
                + " return h ? parseInt(h.textContent.replace(/\\D/g,'')) : -1;");

        return ((Number) n).intValue();
    }

    /*
     * Negative: "With Notes" on Speakers and Exhibitors lists nobody while
     * the user has written no notes (My Notes is empty).
     */
    @Test
    public void verifyWithNotesOnSpeakersAndExhibitorsShowsNobody() {

        login();

        SoftAssert softAssert = new SoftAssert();

        int checked = 0;

        for (String page : new String[]{"directory/speakers", "directory/exhibitors"}) {

            // My Notes has one list for each kind: only an empty one can be checked
            app.open("profile/my-notes");
            new WaitUtils(driver).jsClick(By.xpath(App_Page.PAGE + "//div[normalize-space()='"
                    + (page.endsWith("speakers") ? "Speakers" : "Exhibitors") + "' and not(*)]"));
            App_Page.sleep(2500);

            if (!app.pageText().contains("No Data Found!")) {
                System.out.println(page + ": the user has notes here, not checked. " + app.pageText());
                continue;
            }

            checked++;

            app.open(page);

            app.applyNetworkingFilter("With Notes");

            List<String> names = listNames();

            System.out.println(page + " with notes: " + names);

            softAssert.assertTrue(names.isEmpty() || app.pageText().contains("No Data Found!"),
                    page + ": 'With Notes' lists people although there are no notes: " + names);
        }

        if (checked == 0) {
            throw new SkipException("The user has notes on speakers and exhibitors, so 'With Notes' is expected to list them.");
        }

        softAssert.assertAll();
    }

    /*
     * Negative: pressing Load More never lists more exhibitors than the
     * total in the heading, never starts the list over, and once Load More
     * is gone every exhibitor is listed.
     */
    @Test
    public void verifyLoadMoreNeverExceedsTheTotal() {

        login();

        app.open("directory/exhibitors");

        int total = listTotal();

        Assert.assertTrue(total > 0, "The exhibitor total is not shown.");

        List<String> first = new ArrayList<>(listNames());

        Assert.assertFalse(first.isEmpty(), "No exhibitor names could be read from the list.");

        // Press "Load More" until it is gone (all exhibitors loaded) or 15 times
        int presses = 0;

        for (; presses < 15; presses++) {

            Object clicked = js("const b=[...document.querySelectorAll('section.wrapper a, section.wrapper button, section.wrapper span')]"
                    + ".find(e => e.textContent.trim() === 'Load More' && e.offsetParent);"
                    + " if (!b) return false; b.scrollIntoView({block:'center'}); b.click(); return true;");

            if (!Boolean.TRUE.equals(clicked)) {
                break;
            }

            App_Page.sleep(2000);
        }

        System.out.println("Load More pressed " + presses + " times");

        List<String> loaded = listNames();

        System.out.println("Exhibitors: total " + total + ", first " + first.size() + ", after scrolling " + loaded.size());

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(loaded.size() <= total, "More exhibitors are listed (" + loaded.size() + ") than the total " + total + ".");
        softAssert.assertTrue(presses == 0 || loaded.size() > first.size(), "Load More did not add exhibitors.");
        softAssert.assertTrue(presses == 15 || presses == 0 || loaded.size() == total,
                "Load More is gone but only " + loaded.size() + " of " + total + " exhibitors are listed.");
        softAssert.assertEquals(loaded.subList(0, Math.min(first.size(), loaded.size())), first,
                "After loading more, the start of the list changed (it started over or repeated).");

        softAssert.assertAll();
    }

    // ============================================================
    // 02 / 15 EXTERNAL LINKS
    // ============================================================

    /*
     * Negative: no link to another site is empty, broken ("undefined",
     * "null") or plain http, on the pages that have them.
     */
    @Test
    public void verifyNoBrokenOrInsecureExternalLinks() {

        login();

        SoftAssert softAssert = new SoftAssert();

        for (String page : new String[]{"home", "info/info", "near-by-attractions", "profile/mine", "faqs"}) {

            app.open(page);
            App_Page.sleep(1500);

            @SuppressWarnings("unchecked")
            List<String> links = (List<String>) js("return [...document.querySelectorAll('section.wrapper a[href]')]"
                    + ".map(a => a.getAttribute('href').trim())"
                    + ".filter(h => !h.startsWith('/') && !h.startsWith('#') && !h.toLowerCase().startsWith('javascript')"
                    + " && !h.startsWith('mailto:') && !h.startsWith('tel:'));");

            for (String link : links) {
                softAssert.assertTrue(link.startsWith("https://"), page + " has a link that is not https: '" + link + "'");
                softAssert.assertFalse(link.matches(".*(undefined|null)$") || link.equals("https://"),
                        page + " has a broken link: '" + link + "'");
            }

            System.out.println(page + ": " + links.size() + " external links checked");
        }

        softAssert.assertAll();
    }

    // ============================================================
    // 15 QUIZ AND POLL
    // ============================================================

    /*
     * Negative: while the quiz has not started and no poll is active,
     * nothing can be answered: no Start, Submit or Vote button and no choices.
     */
    @Test
    public void verifyQuizAndPollCannotBeAnsweredWhenClosed() {

        login();

        SoftAssert softAssert = new SoftAssert();

        String[][] pages = {{"quiz", "hasn't started"}, {"event-poll/event", "No Active Poll"}};

        int closed = 0;

        for (String[] page : pages) {

            app.open(page[0]);

            if (!app.pageText().contains(page[1])) {
                System.out.println(page[0] + " is open now; the closed state cannot be checked.");
                continue;
            }

            closed++;

            Object controls = js("return [...document.querySelectorAll('section.wrapper button, section.wrapper a.btn, section.wrapper input[type=radio], section.wrapper input[type=checkbox]')]"
                    + ".filter(e => e.offsetParent && !e.closest('.offcanvas') && !e.closest('.modal'))"
                    + ".map(e => (e.innerText || e.type).trim()).filter(t => /start|submit|vote|next|radio|checkbox/i.test(t));");

            System.out.println(page[0] + " (closed) answer controls: " + controls);

            softAssert.assertTrue(((List<?>) controls).isEmpty(), page[0] + " can be answered while it is closed: " + controls);
        }

        if (closed == 0) {
            throw new SkipException("The quiz and a poll are both open now.");
        }

        softAssert.assertAll();
    }

    // ============================================================
    // 04 SESSIONS AND 11 FAVOURITES
    // ============================================================

    private List<String> cardsWhere(String condition) {

        @SuppressWarnings("unchecked")
        List<String> cards = (List<String>) js("return [...document.querySelectorAll('section.wrapper .timeline-event')]"
                + ".filter(c => !c.closest('.offcanvas')).filter(c => " + condition + ")"
                + ".map(c => (c.querySelector('h4') || c).textContent.trim());");

        return cards;
    }

    /*
     * Negative: My Bookings lists no session the user has not booked
     * (no card offers "Book Now").
     */
    @Test
    public void verifyMyBookingsHasNoUnbookedSession() {

        login();

        app.open("sessions/my-bookings");

        List<String> all = cardsWhere("true");
        List<String> unbooked = cardsWhere("[...c.querySelectorAll('button')].some(b => b.innerText.trim() === 'Book Now')");

        System.out.println("My Bookings: " + all + ", offering Book Now: " + unbooked);

        Assert.assertTrue(unbooked.isEmpty(), "My Bookings lists sessions that are not booked: " + unbooked);
    }

    /*
     * Negative: My Favourites (Sessions) and Favourites > Sessions list no
     * session without a filled bookmark.
     */
    @Test
    public void verifyFavouriteSessionListsHaveNoUnbookmarkedSession() {

        login();

        SoftAssert softAssert = new SoftAssert();

        for (String page : new String[]{"sessions/mine", "favourite/agenda"}) {

            app.open(page);

            List<String> all = cardsWhere("true");
            List<String> notFavourite = cardsWhere("!c.querySelector('i.bi-bookmark-fill')");

            System.out.println(page + ": " + all.size() + " sessions, without bookmark: " + notFavourite);

            softAssert.assertTrue(notFavourite.isEmpty(), page + " lists sessions that are not favourites: " + notFavourite);
        }

        softAssert.assertAll();
    }
}
