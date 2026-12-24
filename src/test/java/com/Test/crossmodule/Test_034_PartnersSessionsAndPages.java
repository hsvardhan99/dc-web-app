package com.Test.crossmodule;

import java.util.Objects;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.App_Page;
import com.Page.Documents_Page;
import com.Page.Login_Page;
import com.Page.Sessions_Page;
import com.Page.Travel_Page;
import com.Utils.AppNames;
import com.Utils.ConfigReader;
import com.Utils.DownloadUtils;
import com.Utils.WaitUtils;

/*
 * Partners, Sessions (every tab, details, favourite, search), the Speaker
 * and Exhibitor filters, Load More, the exhibitor Feedback form (opened,
 * never sent), AI Matches, Leaderboard, Travel Desk documents, Floor Plan,
 * Photobooth, Social Wall, AI Gallery, Home, My Profile and the Report
 * panel of the Event Wall (opened, never sent).
 *
 * Anything changed (a favourite) is changed back.
 */
public class Test_034_PartnersSessionsAndPages extends Base {

    private static final String PAGE = App_Page.PAGE;

    private App_Page app;
    private WaitUtils wait;

    private void login() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        app = new App_Page(driver);
        wait = new WaitUtils(driver);
    }

    // ============================================================
    // PARTNERS
    // ============================================================

    // Partners are grouped in tiers, and the search finds them by name
    @Test
    public void verifyPartnerTiersAndSearch() {

        login();

        app.open("sponsors");
        App_Page.sleep(2000);

        List<String> tiers = app.getPartnerTiers();

        System.out.println("Partner tiers: " + tiers);

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertFalse(tiers.isEmpty(), "Partners shows no tiers.");

        for (String tier : tiers) {
            softAssert.assertTrue(tier.matches(".+: .+"), "A tier has no partners: " + tier);
        }

        List<String> all = app.getPartnerNames();

        Assert.assertFalse(all.isEmpty(), "Partners shows no partners.");

        String target = all.get(all.size() - 1);

        app.searchPartners(target.substring(0, Math.min(4, target.length())));

        List<String> found = app.getPartnerNames();

        softAssert.assertTrue(found.contains(target), "Search for '" + target + "' did not find it: " + found);
        softAssert.assertTrue(found.size() < all.size(), "Search did not narrow the list: " + found);

        app.searchPartners("zzqqxx");

        softAssert.assertTrue(app.pageText().contains("No Data Found"),
                "A search with no match does not say No Data Found: " + app.pageText());

        softAssert.assertAll();
    }

    // Every partner's page: name, tier, a real description, working links,
    // and the back arrow
    @Test
    public void verifyEveryPartnerDetailPage() {

        login();

        app.open("sponsors");
        App_Page.sleep(2000);

        List<String> tiers = app.getPartnerTiers();
        List<String> partners = app.getPartnerNames();

        SoftAssert softAssert = new SoftAssert();

        for (String partner : partners) {

            String tier = tiers.stream().filter(t -> t.contains(partner)).map(t -> t.split(":")[0]).findFirst().orElse("");

            app.open("sponsors");
            App_Page.sleep(1500);
            app.openPartner(partner);

            String text = app.pageText();
            String description = app.getPartnerDescription();
            List<String> links = app.getExternalLinks();

            System.out.println(partner + " (" + tier + "): " + description.substring(0, Math.min(80, description.length())));

            softAssert.assertTrue(text.contains(partner), partner + ": its page does not show its name.");
            softAssert.assertTrue(tier.isEmpty() || text.contains(tier), partner + ": its page does not show the tier " + tier);

            softAssert.assertFalse(description.isBlank(), partner + ": no description.");
            softAssert.assertFalse(description.toLowerCase().contains("failed to generate"),
                    partner + ": the description is an error message: " + description);

            for (String link : links) {
                softAssert.assertFalse(link.contains("linkedin.com/checkpoint"),
                        partner + ": the LinkedIn link is a LinkedIn sign-in check page, not the company page: " + link);
            }

            app.clickBackArrow();

            softAssert.assertTrue(app.currentPath().endsWith("/sponsors"),
                    partner + ": the back arrow did not return to Partners: " + app.currentPath());
        }

        softAssert.assertAll();
    }

    // ============================================================
    // SESSIONS
    // ============================================================

    // The four tabs of Sessions each open and show sessions or "No Data Found"
    @Test
    public void verifySessionTabs() {

        login();

        String[][] tabs = {
                {"All Sessions", "/sessions"},
                {"AI Recommended", "/sessions/ai"},
                {"My Bookings", "/sessions/my-bookings"},
                {"My Favourites", "/sessions/mine"}
        };

        SoftAssert softAssert = new SoftAssert();

        app.open("sessions");

        for (String[] tab : tabs) {

            if (tab[0].startsWith("My ") && !AppNames.SESSIONS_HAVE_MY_TABS) {
                continue;
            }

            app.clickLink(tab[0]);
            App_Page.sleep(1500);

            String text = app.pageText();

            System.out.println(tab[0] + ": " + text.substring(0, Math.min(200, text.length())));

            softAssert.assertTrue(app.currentPath().endsWith(tab[1]), tab[0] + " did not open " + tab[1] + ": " + app.currentPath());
            softAssert.assertTrue(text.contains(" PM") || text.contains(" AM") || text.contains("No Data Found"),
                    tab[0] + " shows neither sessions nor No Data Found: " + text);
        }

        if (!AppNames.SESSIONS_HAVE_MY_TABS) {
            softAssert.assertAll();
            return;
        }

        // Each booked session has a status
        app.open("sessions/my-bookings");
        App_Page.sleep(2000);

        for (WebElement card : driver.findElements(By.xpath(PAGE + "//div[contains(@class,'timeline-event')]" + App_Page.NOT_IN_PANEL))) {
            String text = card.getText();
            softAssert.assertTrue(text.contains("Booked") || text.contains("Requested") || text.contains("Rejected")
                            || text.contains("Cancel"), "A booking has no status: " + text.replaceAll("\\s+", " "));
        }

        softAssert.assertAll();
    }

    // Finds a day with sessions and returns the first session's title
    private String firstSessionOnAnyDay(Sessions_Page sessions) {

        for (String day : sessions.getDayLabels()) {
            app.selectSessionDay(day);
            List<String> titles = app.getSessionTitles();
            if (!titles.isEmpty()) {
                return titles.get(0);
            }
        }

        throw new SkipException("No day of the event has a session.");
    }

    // Clicking a session opens its details
    @Test
    public void verifySessionDetailsPanel() {

        login();

        Sessions_Page sessions = new Sessions_Page(driver);

        sessions.open();

        String title = firstSessionOnAnyDay(sessions);

        app.openSessionDetails(title);

        String panel = app.openPanelText();

        System.out.println("Session details: " + panel);

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(panel.contains("Session Details"), "The session details panel did not open: " + panel);
        softAssert.assertTrue(panel.toLowerCase().contains(title.toLowerCase()), "The panel does not show the session title: " + panel);
        softAssert.assertTrue(panel.matches(".*\\d{1,2}:\\d{2} (AM|PM).*"), "The panel does not show the time: " + panel);

        app.closePanel();

        softAssert.assertEquals(app.openPanelCount(), 0, "The panel did not close with the back arrow.");

        softAssert.assertAll();
    }

    // The bookmark on a session adds it to My Favourites, and a second click
    // takes it away again
    @Test
    public void verifySessionFavouriteAddAndRemove() {

        login();

        Sessions_Page sessions = new Sessions_Page(driver);

        sessions.open();

        String title = firstSessionOnAnyDay(sessions);
        String day = sessions.getDayLabels().stream().filter(sessions::isDaySelected).findFirst().orElse(null);

        boolean wasFavourite = app.isSessionFavourite(title);

        SoftAssert softAssert = new SoftAssert();

        try {
            app.toggleSessionFavourite(title);

            softAssert.assertNotEquals(app.isSessionFavourite(title), wasFavourite, "The bookmark did not change.");

            app.open("sessions/mine");
            App_Page.sleep(2500);

            softAssert.assertEquals(app.pageText().contains(title), !wasFavourite,
                    "My Favourites does not follow the bookmark for '" + title + "'.");

        } finally {
            sessions.open();
            if (day != null) {
                app.selectSessionDay(day);
            }
            if (app.isSessionFavourite(title) != wasFavourite) {
                app.toggleSessionFavourite(title);
            }
        }

        softAssert.assertEquals(app.isSessionFavourite(title), wasFavourite, "The favourite was not put back.");

        softAssert.assertAll();
    }

    // The session search finds a session by its title
    @Test
    public void verifySessionSearch() {

        login();

        Sessions_Page sessions = new Sessions_Page(driver);

        sessions.open();

        String title = firstSessionOnAnyDay(sessions);

        app.searchSessions(title.split(" ")[0]);

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(app.getSessionTitles().contains(title) || app.pageText().contains(title),
                "Searching for '" + title.split(" ")[0] + "' did not show '" + title + "': " + app.pageText());

        app.searchSessions("zzqqxx");

        softAssert.assertTrue(app.getSessionTitles().isEmpty(), "A search with no match still lists sessions: " + app.getSessionTitles());

        softAssert.assertAll();
    }

    // ============================================================
    // SPEAKERS AND EXHIBITORS
    // ============================================================

    @Test
    public void verifySpeakerAndExhibitorFilterOptions() {

        login();

        SoftAssert softAssert = new SoftAssert();

        app.open("directory/speakers");
        App_Page.sleep(2000);

        List<String> speakerFilters = app.getFilterPanelItems();

        System.out.println("Speaker filters: " + speakerFilters);

        for (String item : new String[]{"Choose Filters", "Sort By Name", "A-Z", "Z-A", "With Notes", "Apply Filters"}) {
            softAssert.assertTrue(speakerFilters.contains(item), "Speaker filters miss '" + item + "': " + speakerFilters);
        }

        app.open("directory/exhibitors");
        App_Page.sleep(2000);

        List<String> exhibitorFilters = app.getFilterPanelItems();

        System.out.println("Exhibitor filters: " + exhibitorFilters);

        for (String item : new String[]{"Choose Filters", "Sort By Name", "A-Z", "Z-A", "With Notes", "Hall No.",
                "Exhibitor Type", "Apply Filters"}) {
            softAssert.assertTrue(exhibitorFilters.contains(item), "Exhibitor filters miss '" + item + "': " + exhibitorFilters);
        }

        softAssert.assertAll();
    }

    // Clicking a speaker opens their profile
    @Test
    public void verifySpeakerProfilePanel() {

        login();

        app.open("directory/speakers");

        List<WebElement> names = wait.waitForVisibleCount(By.xpath(PAGE + "//div[contains(@class,'col')]//h4"), 1);

        String name = names.get(names.size() > 1 ? 1 : 0).getText().trim();

        wait.jsClick(By.xpath("(" + PAGE + "//h4[normalize-space()=\"" + name + "\"])[last()]"));

        boolean opened = app.waitForPanelText(name, 10);

        String panel = app.openPanelText();

        System.out.println("Speaker panel: " + panel.substring(0, Math.min(300, panel.length())));

        Assert.assertTrue(opened || app.pageText().contains("Speaker Details"),
                "Clicking speaker '" + name + "' did not open their profile.");
    }

    // "Load More" adds more exhibitors to the list
    @Test
    public void verifyExhibitorLoadMore() {

        login();

        app.open("directory/exhibitors");

        // exhibitor names are h5 on the cards
        By cards = By.xpath(PAGE + "//div[contains(@class,'rounded-1x')]//h5");

        int before = wait.waitForVisibleCount(cards, 1).size();

        By loadMore = By.xpath(PAGE + "//*[self::a or self::button or self::span][normalize-space()='Load More']");

        if (!wait.isVisible(loadMore, 5)) {
            throw new SkipException("There is no Load More (all exhibitors fit on one page).");
        }

        wait.jsClick(loadMore);

        wait.until(d -> d.findElements(cards).size() > before);

        System.out.println("Exhibitors before / after Load More: " + before + " / " + driver.findElements(cards).size());
    }

    // The exhibitor Feedback form opens with all its questions. It is NOT sent.
    @Test
    public void verifyExhibitorFeedbackFormOpens() {

        login();

        Documents_Page documents = new Documents_Page(driver);

        documents.openExhibitor("Salesforce");

        documents.openExhibitorSection("Feedback");

        Assert.assertTrue(app.waitForPanelText("Submit", 10), "The exhibitor Feedback form did not open.");

        String form = app.openPanelText();

        System.out.println("Exhibitor feedback: " + form);

        SoftAssert softAssert = new SoftAssert();

        // The organiser decides how many questions there are
        softAssert.assertTrue(form.contains("1. "), "The form has no question: " + form);

        softAssert.assertFalse(form.contains("Exellent"), "Spelling mistake in the form: 'Exellent' (Excellent).");

        softAssert.assertFalse(form.toLowerCase().contains("session"),
                "The exhibitor feedback asks about a 'session', not the exhibitor: " + form);

        app.closePanel();

        softAssert.assertAll();
    }

    // ============================================================
    // AI MATCHES, LEADERBOARD
    // ============================================================

    @Test
    public void verifyAiMatchesLists() {

        login();

        SoftAssert softAssert = new SoftAssert();

        app.open("recommendations/attendees");
        App_Page.sleep(2500);

        String attendees = app.pageText();

        softAssert.assertTrue(attendees.replace("AI Matches Attendees Exhibitors Sessions", "").trim().length() > 0,
                "AI Matches > Attendees is empty.");

        app.open("recommendations/exhibitors");
        App_Page.sleep(2500);

        softAssert.assertTrue(app.pageText().contains("Booth No.") || app.pageText().contains("No Data Found"),
                "AI Matches > Exhibitors shows neither exhibitors nor No Data Found.");

        app.open("recommendations/sessions");
        App_Page.sleep(2500);

        softAssert.assertTrue(app.pageText().contains(" PM") || app.pageText().contains(" AM")
                || app.pageText().contains("No Data Found"), "AI Matches > Sessions shows nothing.");

        softAssert.assertAll();
    }

    // Criteria lists how points are earned; My Points lists what the user earned
    @Test
    public void verifyLeaderboardCriteriaAndMyPoints() {

        login();

        app.open("leaderboard");

        SoftAssert softAssert = new SoftAssert();

        app.clickLink("Criteria");
        App_Page.sleep(2000);

        String criteria = app.pageText();

        int rules = criteria.split("Earn ").length - 1;

        System.out.println("Criteria rules: " + rules);

        softAssert.assertTrue(rules > 0, "Criteria lists no way to earn points: " + criteria);
        softAssert.assertTrue(criteria.contains("Login") && criteria.contains("Event Wall"),
                "Criteria misses the login or Event Wall rules: " + criteria);

        app.clickLink("My Points");
        App_Page.sleep(2000);

        String points = app.pageText();

        softAssert.assertTrue(points.contains("Points") || points.contains("No Data Found"),
                "My Points shows nothing: " + points);

        app.clickLink("Leaderboard");
        App_Page.sleep(2000);

        softAssert.assertTrue(app.pageText().contains("You"), "The Leaderboard has no 'You' row.");

        softAssert.assertAll();
    }

    // ============================================================
    // TRAVEL DESK
    // ============================================================

    // Cab, Hotel, Visa and Passport each show details or "No Details Found",
    // and their documents download
    @Test
    public void verifyTravelDeskTabsAndDocuments() {

        login();

        Travel_Page travel = new Travel_Page(driver);

        String[] tabs = {"cab-informations", "hotels-informations", "visa-informations", "passport-informations"};

        SoftAssert softAssert = new SoftAssert();

        Path downloads = downloadFolder(driver);

        for (String tab : tabs) {

            app.open("travel/" + tab);
            App_Page.sleep(2500);

            String text = app.pageText();

            System.out.println(tab + ": " + text.substring(Math.min(70, text.length()), Math.min(330, text.length())));

            softAssert.assertTrue(text.contains("Details") || text.contains("No Details Found"),
                    tab + " shows neither details nor No Details Found.");

            for (String file : travel.getTicketFiles()) {

                List<Path> before = DownloadUtils.files(downloads);

                travel.downloadTicket(file);

                Path got = DownloadUtils.waitForNewFile(downloads, before, file.substring(file.lastIndexOf('.')), 20);

                softAssert.assertNotNull(got, tab + ": '" + file + "' did not download.");

                if (got != null) {
                    softAssert.assertTrue(DownloadUtils.size(got) > 0, tab + ": '" + file + "' downloaded empty.");
                    if (file.toLowerCase().endsWith(".pdf")) {
                        softAssert.assertTrue(DownloadUtils.isPdf(got), tab + ": '" + file + "' is not a real PDF.");
                    }
                }
            }
        }

        softAssert.assertAll();
    }

    // ============================================================
    // CONTENT PAGES
    // ============================================================

    // Floor Plan draws its PDF and the download gives a real PDF
    @Test
    public void verifyFloorPlanShowsAndDownloads() {

        login();

        app.open("pages/floor-plan");

        boolean drawn = wait.isVisibleCount(By.cssSelector("#pdfViewerContainer canvas"), 1, 20);

        Assert.assertTrue(drawn, "The Floor Plan PDF is not drawn.");

        System.out.println("Floor Plan pages: " + driver.findElements(By.cssSelector("#pdfViewerContainer canvas")).size());

        Path downloads = downloadFolder(driver);
        List<Path> before = DownloadUtils.files(downloads);

        wait.jsClick(By.cssSelector("section.wrapper .pdf-container > div > a"));

        Path got = DownloadUtils.waitForNewFile(downloads, before, ".pdf", 40);

        Assert.assertNotNull(got, "The Floor Plan download button gave no file.");
        Assert.assertTrue(DownloadUtils.isPdf(got), "The Floor Plan download is not a PDF.");
    }

    // Photobooth, Social Wall and AI Gallery load their content or say there is none
    @Test
    public void verifyPhotoboothSocialWallAndAiGallery() {

        login();

        SoftAssert softAssert = new SoftAssert();

        app.open("pages/photo-booth");

        List<WebElement> frames = new ArrayList<>();

        try {
            frames = wait.waitForVisibleCount(By.cssSelector("section.wrapper iframe"), 1);
        } catch (Exception ignored) {
            // reported below
        }

        softAssert.assertFalse(frames.isEmpty(), "Photobooth shows no photobooth frame.");

        if (!frames.isEmpty()) {
            softAssert.assertTrue(WaitUtils.attribute(frames.get(0), "src").startsWith("https://"),
                    "The photobooth frame has no address: " + frames.get(0).getAttribute("src"));
            softAssert.assertTrue(frames.get(0).getSize().getHeight() > 100, "The photobooth frame is too small.");
        }

        app.open("pages/social-wall");

        String social = (app.frameText(15) + " " + app.pageText()).trim();

        System.out.println("Social Wall: " + social);

        softAssert.assertTrue(social.replace("Social Wall", "").trim().length() > 20, "Social Wall shows nothing: " + social);

        app.open("pages/picbot-ai");

        String gallery = (app.frameText(15) + " " + app.pageText()).trim();

        softAssert.assertTrue(gallery.contains("No Data Found") || gallery.contains("PicBot") || !driver.findElements(By.cssSelector("section.wrapper img")).isEmpty(),
                "AI Gallery shows neither photos, the camera page nor No Data Found: " + gallery);

        softAssert.assertAll();
    }

    // ============================================================
    // HOME AND MY PROFILE
    // ============================================================

    // Every shortcut, Features tile and View All on Home opens its page
    @Test
    public void verifyHomeLinksOpenTheirPages() {

        login();

        app.open("home");
        App_Page.sleep(2500);

        List<String[]> targets = new ArrayList<>();

        for (WebElement a : driver.findElements(By.xpath(PAGE + "//a[starts-with(@href,'/eapp/')]"))) {
            targets.add(new String[]{WaitUtils.attribute(a, "textContent").trim(), a.getAttribute("href")});
        }

        System.out.println("Home links: " + targets.size());

        Assert.assertTrue(targets.size() >= 8, "Home has too few links: " + targets.size());

        SoftAssert softAssert = new SoftAssert();

        for (String[] target : targets) {

            app.openUrl(Objects.requireNonNull(target[1], "'" + target[0] + "' has no address."));

            String text = app.pageText();

            softAssert.assertFalse(text.isBlank(), "'" + target[0] + "' (" + target[1] + ") opened an empty page.");
            softAssert.assertFalse(text.contains("Page Not Found") || text.contains("404"),
                    "'" + target[0] + "' (" + target[1] + ") opened a missing page.");
        }

        // Venue map and social links
        app.open("home");
        App_Page.sleep(2000);

        List<String> external = app.getExternalLinks();

        System.out.println("Home external links: " + external);

        softAssert.assertTrue(external.stream().anyMatch(l -> l.contains("maps")), "Home has no venue map link.");
        softAssert.assertTrue(external.stream().anyMatch(l -> l.contains("linkedin")), "Home has no LinkedIn link.");

        softAssert.assertAll();
    }

    // "Know More" on the Home session opens that session
    @Test
    public void verifyHomeKnowMoreOpensTheSession() {

        login();

        app.open("home");

        // "Know More" is a plain span on the session card, not a link or button
        By knowMore = By.xpath(PAGE + "//*[self::a or self::button or self::span][normalize-space()='Know More']");

        if (!wait.isVisible(knowMore, 10)) {
            throw new SkipException("Home shows no session with Know More.");
        }

        wait.jsClick(knowMore);
        App_Page.sleep(2500);

        Assert.assertTrue(app.openPanelText().contains("Session Details") || app.currentPath().contains("session"),
                "Know More did not open the session: " + app.currentPath() + " " + app.openPanelText());
    }

    // My Profile: shortcuts, contact info and social links
    @Test
    public void verifyMyProfileShortcutsAndInfo() {

        login();

        app.open("profile/mine");
        App_Page.sleep(2000);

        String text = app.pageText();

        SoftAssert softAssert = new SoftAssert();

        for (String shortcut : new String[]{"Favourites", "My Meetings", "My Badge", "Briefcase", "My Notes",
                "My Calendar", "Floor Plan"}) {

            String href = app.hrefOf(shortcut);

            softAssert.assertNotNull(href, "My Profile has no '" + shortcut + "' shortcut.");

            if (href != null) {
                app.openUrl(href);
                softAssert.assertFalse(app.pageText().isBlank(), "'" + shortcut + "' opened an empty page.");
                app.open("profile/mine");
                App_Page.sleep(1000);
            }
        }

        softAssert.assertTrue(text.contains(ConfigReader.getProperty("username")), "My Profile does not show the email.");
        softAssert.assertTrue(text.contains("Mobile"), "My Profile does not show the mobile number.");
        softAssert.assertTrue(text.contains("Bio"), "My Profile does not show the bio.");

        softAssert.assertAll();
    }

    // ============================================================
    // EVENT WALL: REPORT (opened, never sent)
    // ============================================================

    @Test
    public void verifyReportPostPanelOpensAndCloses() {

        login();

        app.open("profile/mine");

        String ownName = wait.waitForVisible(By.xpath(PAGE + "//h3[contains(@class,'ellipsis-1')]")).getText().trim();

        app.open("event-feeds");
        App_Page.sleep(3000);

        String author = app.openReportOnSomeoneElsesPost(ownName);

        if (author == null) {
            throw new SkipException("Every post on the wall is the user's own.");
        }

        SoftAssert softAssert = new SoftAssert();

        List<String> reasons = app.getReportReasons();

        System.out.println("Report reasons: " + reasons);

        softAssert.assertEquals(reasons, List.of("Nudity", "Violence", "Harassment", "Suicide or Self-Injury",
                "False Information", "Spam", "Unauthorized Sales", "Hate Speech", "Terrorism", "Other"), "Report reasons.");

        softAssert.assertTrue(app.isReportButtonShown(), "The Report panel has no Report button.");

        app.pickReportReason("Spam");

        softAssert.assertEquals(app.getPickedReportReason(), "Spam", "The chosen reason is not highlighted.");

        // Close WITHOUT reporting
        app.closePanel();

        softAssert.assertEquals(app.openPanelCount(), 0, "The Report panel did not close.");

        softAssert.assertAll();
    }
}
