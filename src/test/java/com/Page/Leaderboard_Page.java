package com.Page;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;

/*
 * Leaderboard module: three tabs on one page.
 *
 *   Leaderboard  the ranking: a podium for the top 3, a highlighted "You"
 *                row with the user's own rank and points, then everyone else
 *   Criteria     how points are earned, e.g.
 *                "Earn 25 Points by posting on Event Wall per post(upto 5)."  25
 *   My Points    the same rules, with what this user has earned from each
 *                (a rule the user has earned nothing from is not listed)
 *
 * The readers below turn each tab into plain Java data, so tests can do
 * the maths: does My Points add up to the "You" total, does no rule pay
 * more than its limit, did an action add the right number of points.
 */
public class Leaderboard_Page {

    private final WebDriver driver;
    private final App_Page app;

    public static final String[] TABS = {"Leaderboard", "Criteria", "My Points"};

    // ============================================================
    // DATA
    // ============================================================

    /*
     * One way to earn points, as the Criteria tab words it.
     *
     *   text       the full sentence
     *   points     the number in the badge on the right
     *   perAction  the "Earn N Points" number in the sentence
     *   limit      how many times it pays: 1 for "only once",
     *              N for "(upto N)", 0 when the rule gives no limit
     */
    public record Rule(String text, int points, int perAction, int limit) {

        // Most points this rule can ever give (0 = no limit)
        public int maxPoints() {
            return limit == 0 ? 0 : perAction * limit;
        }

        public boolean isOnlyOnce() {
            return limit == 1;
        }

        @Override
        public String toString() {
            return "'" + text + "' (" + points + ")";
        }
    }

    // One row of the ranking
    public record Rank(int rank, String name, int points) {

        @Override
        public String toString() {
            return "#" + rank + " " + name + " " + points;
        }
    }

    // Short names for the rules, used by tests and in messages.
    // Each is a piece of the rule's sentence that no other rule contains.
    public static final String LOGIN = "by Login";
    public static final String PROFILE_PHOTO = "Profile Photo";
    public static final String BIO = "your Bio";
    public static final String FACEBOOK = "your Facebook";
    public static final String LINKEDIN = "your LinkedIn";
    public static final String TWITTER = "your Twitter";
    public static final String POST = "posting on Event Wall";
    public static final String LIKE = "liking on Event Wall";
    public static final String COMMENT = "commenting on Event Wall";
    public static final String CHAT_ACCEPTED_BY_OTHER = "accepts your Chat Request";
    public static final String CHAT_ACCEPTING = "accepting Chat Requests";
    public static final String MEETING_ACCEPTING = "by accepting Meeting Requests";
    public static final String MEETING_ACCEPTED_BY_OTHER = "on Meeting Requests accepted";
    public static final String EXHIBITOR_PAGE = "Exhibitor Page";
    public static final String EXHIBITOR_PROFILE = "Exhibitor Profile";
    public static final String EXHIBITOR_DOCUMENT = "Exhibitor Document";
    public static final String FEEDBACK = "providing Feedback";
    public static final String SCAN = "Scanning Contacts";
    public static final String BOOKMARK_ATTENDEE = "bookmarking Attendees";
    public static final String BOOKMARK_EXHIBITOR = "bookmarking Exhibitor";
    public static final String BOOKMARK_SESSION = "bookmarking Sessions";
    public static final String BOOKMARK_SPEAKER = "bookmarking Speakers";

    // Every rule the event's Criteria is expected to list
    public static final String[] ALL_RULES = {
            LOGIN, PROFILE_PHOTO, BIO, FACEBOOK, LINKEDIN, TWITTER,
            POST, LIKE, COMMENT,
            CHAT_ACCEPTED_BY_OTHER, CHAT_ACCEPTING, MEETING_ACCEPTING, MEETING_ACCEPTED_BY_OTHER,
            EXHIBITOR_PAGE, EXHIBITOR_PROFILE, EXHIBITOR_DOCUMENT,
            FEEDBACK, SCAN,
            BOOKMARK_ATTENDEE, BOOKMARK_EXHIBITOR, BOOKMARK_SESSION, BOOKMARK_SPEAKER
    };

    // ============================================================
    // CONSTRUCTOR
    // ============================================================

    public Leaderboard_Page(WebDriver driver) {

        this.driver = driver;
        this.app = new App_Page(driver);
    }

    private Object js(@NonNull String script, @Nullable Object @NonNull ... args) {

        return ((JavascriptExecutor) driver).executeScript(script, args);
    }

    // ============================================================
    // OPEN
    // ============================================================

    // Opens the module on its first tab (Leaderboard)
    public void open() {

        // The page is sometimes slow to fill in; reload it up to 3 times
        for (int attempt = 1; attempt <= 3; attempt++) {

            app.open("leaderboard");

            if (waitForRanking(20)) {
                return;
            }

            System.out.println("Leaderboard did not load (attempt " + attempt + "). Page: "
                    + app.pageText() + " | panel: " + app.openPanelText());
        }

        throw new IllegalStateException("The Leaderboard did not load. Page: " + app.pageText()
                + " | panel: " + app.openPanelText());
    }

    // True when the tabs and at least one ranking row have appeared
    public boolean isLoaded() {

        Object tabs = js("return document.querySelectorAll('section.wrapper .nav-tabs a').length;");

        return ((Number) tabs).intValue() >= 3 && !getRanking().isEmpty();
    }

    public void openTab(String tab) {

        app.clickLink(tab);

        App_Page.sleep(1500);
    }

    // Name of the tab that is selected now
    public String getActiveTab() {

        Object tab = js("const a=document.querySelector('section.wrapper .nav-tabs a.active');"
                + " return a ? a.textContent.trim() : '';");

        return String.valueOf(tab);
    }

    // id of the tab panel that is shown now: ranking, criteria or mypoints
    public String getShownPanel() {

        Object id = js("const p=document.querySelector('section.wrapper .tab-pane.show.active');"
                + " return p ? p.id : '';");

        return String.valueOf(id);
    }

    private boolean waitForRanking(int seconds) {

        long end = System.currentTimeMillis() + seconds * 1000L;

        while (System.currentTimeMillis() < end) {
            if (isLoaded()) {
                return true;
            }
            App_Page.sleep(500);
        }

        return false;
    }

    // ============================================================
    // CRITERIA AND MY POINTS
    // ============================================================

    // Every rule on the Criteria tab, in page order
    public List<Rule> getCriteria() {

        return readRules("criteria");
    }

    /*
     * What the user has earned, rule by rule: sentence -> points.
     * Opens the module fresh each time, so the numbers are current.
     */
    public Map<String, Integer> getMyPoints() {

        open();

        openTab("My Points");

        Map<String, Integer> earned = new LinkedHashMap<>();

        for (Rule rule : readRules("mypoints")) {
            earned.merge(rule.text(), rule.points(), (x, y) -> x + y);
        }

        return earned;
    }

    // Points earned from the rule whose sentence contains this text (0 when not listed)
    public static int earnedFrom(Map<String, Integer> myPoints, String rule) {

        return myPoints.entrySet().stream()
                .filter(e -> e.getKey().contains(rule))
                .mapToInt(entry -> entry.getValue())
                .sum();
    }

    public static Rule find(List<Rule> rules, String rule) {

        return rules.stream().filter(r -> r.text().contains(rule)).findFirst().orElse(null);
    }

    /*
     * Waits until the points from this rule are no longer the given number,
     * re-opening the leaderboard every few seconds. Returns the last number
     * read (still the old one when nothing changed in time).
     */
    public int waitForChange(String rule, int before, int seconds) {

        long end = System.currentTimeMillis() + seconds * 1000L;

        int now = earnedFrom(getMyPoints(), rule);

        while (now == before && System.currentTimeMillis() < end) {
            App_Page.sleep(3000);
            now = earnedFrom(getMyPoints(), rule);
        }

        return now;
    }

    @SuppressWarnings("unchecked")
    private List<Rule> readRules(String panelId) {

        List<Map<String, Object>> rows = (List<Map<String, Object>>) js(
                "return [...document.querySelectorAll('#' + arguments[0] + ' > div')].map(r => ({"
                + " text: (r.querySelector('h5') || {}).textContent || '',"
                + " points: (r.querySelector('h4') || {}).textContent || '' }));", panelId);

        List<Rule> rules = new ArrayList<>();

        for (Map<String, Object> row : rows) {

            String text = String.valueOf(row.get("text")).replaceAll("\\s+", " ").trim();

            if (text.isEmpty()) {
                continue;
            }

            rules.add(new Rule(text, toInt(String.valueOf(row.get("points"))), perAction(text), limit(text)));
        }

        return rules;
    }

    // "Earn 25 Points by ..." -> 25
    static int perAction(String text) {

        Matcher m = Pattern.compile("(?i)earn\\s+(\\d+)\\s+points").matcher(text);

        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    // "only once" -> 1, "(upto 5)" -> 5, nothing said -> 0
    static int limit(String text) {

        if (text.toLowerCase().contains("only once")) {
            return 1;
        }

        Matcher m = Pattern.compile("(?i)up\\s*to\\s*(\\d+)").matcher(text);

        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }

    private static int toInt(String number) {

        String digits = number.replaceAll("[^0-9-]", "");

        return digits.isEmpty() ? -1 : Integer.parseInt(digits);
    }

    // ============================================================
    // RANKING
    // ============================================================

    /*
     * Everyone on the ranking, highest first: the podium (#1 has a crown
     * instead of a number, #2 and #3 are numbered) and then the list.
     * The "You" row is not part of it (see getMyRow()).
     */
    @SuppressWarnings("unchecked")
    public List<Rank> getRanking() {

        List<Map<String, Object>> rows = (List<Map<String, Object>>) js(
                "const out=[]; const r=document.querySelector('#ranking'); if (!r) return out;"
                // Podium: shown in the order #2, #1, #3; CSS order-1/2/3 says the real place
                + " const podium=[...r.querySelectorAll('ul.ranking-crown > li')];"
                + " podium.forEach(li => {"
                + "   const place = li.classList.contains('order-2') ? 1 : li.classList.contains('order-1') ? 2 : 3;"
                + "   const h3=(li.querySelector('h3')||{}).textContent||'';"
                + "   out.push({rank: h3.trim() ? h3 : '#'+place, place: place,"
                + "     name: (li.querySelector('p')||{}).textContent||'',"
                + "     points: (li.querySelector('.points')||{}).textContent||''});"
                + " });"
                + " out.sort((a,b) => a.place-b.place);"
                // The list: every row with a rank number, except the highlighted "You" row
                + " r.querySelectorAll('ul:not(.ranking-crown) > li').forEach(li => { if (li.querySelector('div.bg-light')) return; out.push({"
                + "   rank: (li.querySelector('strong')||{}).textContent||'',"
                + "   name: (li.querySelector('h4')||{}).textContent||'',"
                + "   points: (li.querySelectorAll('strong')[1]||{}).textContent||''}); });"
                + " return out;");

        List<Rank> ranking = new ArrayList<>();

        for (Map<String, Object> row : rows) {
            ranking.add(new Rank(toInt(String.valueOf(row.get("rank"))),
                    String.valueOf(row.get("name")).replaceAll("\\s+", " ").trim(),
                    toInt(String.valueOf(row.get("points")))));
        }

        return ranking;
    }

    // The highlighted "You" row: rank and points (null when the page has none)
    @SuppressWarnings("unchecked")
    public Rank getMyRow() {

        Map<String, Object> row = (Map<String, Object>) js(
                "const d=[...document.querySelectorAll('#ranking div.bg-light')]"
                + ".find(x => (x.querySelector('h4')||{}).textContent?.trim() === 'You');"
                + " if (!d) return null; const s=d.querySelectorAll('strong');"
                + " return {rank: s[0].textContent, points: s[s.length-1].textContent};");

        if (row == null) {
            return null;
        }

        return new Rank(toInt(String.valueOf(row.get("rank"))), "You", toInt(String.valueOf(row.get("points"))));
    }

    // The user's total as the "You" row shows it, re-reading the page
    public int getMyTotal() {

        open();

        Rank me = getMyRow();

        return me == null ? -1 : me.points();
    }

    // Has the podium's #1 got the crown icon (and no number)?
    public boolean isCrownOnFirstPlace() {

        Object crown = js("const li=document.querySelector('#ranking ul.ranking-crown > li.order-2');"
                + " return !!li && !!li.querySelector('h3 svg, h3 img, h3 i');");

        return Boolean.TRUE.equals(crown);
    }

    // Number of people on the podium
    public int getPodiumCount() {

        return ((Number) js("return document.querySelectorAll('#ranking ul.ranking-crown > li').length;")).intValue();
    }

    // Scrolls the ranking list to the end and returns how many rows it then has
    public int scrollRankingToEnd() {

        int before = -1;
        int now = getRanking().size();

        for (int i = 0; i < 10 && now != before; i++) {
            js("const c=document.querySelector('section.wrapper .tab-content'); if (c) c.scrollTop = c.scrollHeight;"
                    + " window.scrollTo(0, document.body.scrollHeight);");
            App_Page.sleep(2500);
            before = now;
            now = getRanking().size();
        }

        return now;
    }

    // ============================================================
    // PAGE SAFETY
    // ============================================================

    // Elements inside the ranking that came from attendee names written as HTML
    public int countInjectedElements() {

        return ((Number) js("return document.querySelectorAll('#ranking h4 img, #ranking h4 script, #ranking p img,"
                + " #ranking p script, #ranking [onerror]').length;")).intValue();
    }
}
