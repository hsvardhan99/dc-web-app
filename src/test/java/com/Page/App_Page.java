package com.Page;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;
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
 * Parts of the app no other page object covers: the header icons,
 * Notifications, Partners, the session list, the networking switch,
 * Block / Unblock, the Report panel of the Event Wall, and a few
 * readers for whole pages and side panels.
 */
public class App_Page {

    private final WebDriver driver;
    private final WaitUtils wait;

    public static final String PAGE = "//section[contains(@class,'wrapper')]";

    public App_Page(WebDriver driver) {

        this.driver = driver;
        this.wait = new WaitUtils(driver);
    }

    private Object js(@NonNull String script, @Nullable Object @NonNull ... args) {

        return ((JavascriptExecutor) driver).executeScript(script, args);
    }

    public void open(String path) {

        driver.get(ConfigReader.getPageUrl("/" + path));

        if (!waitForContent(30)) {
            driver.navigate().refresh();
            waitForContent(30);
        }
    }

    // After a page change the app first shows "Get set! We're processing
    // your request..." and grey placeholders. Waits until the page has
    // text and no placeholders are left.
    public boolean waitForContent(int seconds) {

        long end = System.currentTimeMillis() + seconds * 1000L;

        while (System.currentTimeMillis() < end) {
            Object ready = js("const s=document.querySelector('section.wrapper');"
                    + " return !!s && s.innerText.trim().length > 0"
                    + " && ![...s.querySelectorAll('.placeholder')].some(e => e.offsetParent && !e.closest('.offcanvas:not(.show)'))"
                    + " && !document.body.innerText.includes('processing your request');");
            if (Boolean.TRUE.equals(ready)) {
                sleep(500);
                return true;
            }
            sleep(500);
        }

        return false;
    }

    // Opens a full address (for links read off a page) and waits for it
    public void openUrl(@NonNull String url) {

        driver.get(url);

        waitForContent(30);
    }

    // All the text of the page, spaces squeezed
    public String pageText() {

        Object text = js("const s=document.querySelector('section.wrapper') || document.querySelector('main section');"
                + " return s ? s.innerText.replace(/\\s+/g,' ').trim() : '';");

        return text == null ? "" : text.toString();
    }

    /*
     * Text inside the page's embedded frame (Social Wall, AI Gallery), which
     * pageText() cannot see. Waits until there is some; "" when there is none.
     */
    public String frameText(int seconds) {

        for (int i = 0; i < seconds; i++) {

            List<WebElement> frames = driver.findElements(By.xpath(PAGE + "//iframe"));

            if (!frames.isEmpty()) {
                try {
                    driver.switchTo().frame(frames.get(0));
                    String text = driver.findElement(By.tagName("body")).getText().replaceAll("\\s+", " ").trim();
                    if (!text.isEmpty()) {
                        return text;
                    }
                } catch (org.openqa.selenium.WebDriverException e) {
                    // the frame is still loading
                } finally {
                    driver.switchTo().defaultContent();
                }
            }

            sleep(1000);
        }

        return "";
    }

    // Waits until the page shows this text (true) or the time runs out (false)
    public boolean waitForPageText(String text, int seconds) {

        long end = System.currentTimeMillis() + seconds * 1000L;

        while (System.currentTimeMillis() < end) {
            if (pageText().contains(text)) {
                return true;
            }
            sleep(500);
        }

        return pageText().contains(text);
    }

    // Text of the side panel that is open now ("" when none is)
    public String openPanelText() {

        Object text = js("return [...document.querySelectorAll('.offcanvas.show, .modal.show')]"
                + ".map(o => o.innerText.replace(/\\s+/g,' ').trim()).join(' | ');");

        return text == null ? "" : text.toString();
    }

    public boolean waitForPanelText(String text, int seconds) {

        long end = System.currentTimeMillis() + seconds * 1000L;

        while (System.currentTimeMillis() < end) {
            if (openPanelText().contains(text)) {
                return true;
            }
            sleep(500);
        }

        return false;
    }

    public int openPanelCount() {

        return ((Number) js("return document.querySelectorAll('.offcanvas.show').length;")).intValue();
    }

    // Closes the top side panel with its back arrow
    public void closePanel() {

        js("const o=[...document.querySelectorAll('.offcanvas.show')].pop();"
                + " if (o) { const a=o.querySelector('.offcanvas-header a'); if (a) a.click(); }");

        sleep(1200);
    }

    // Clicks the visible button with this text in the dialog that is open
    // (Confirm, Yes, Block, ...). Returns false when there is none.
    public boolean answerDialog(String label) {

        for (int i = 0; i < 10; i++) {
            Object clicked = js("const b=[...document.querySelectorAll('button')]"
                    + ".filter(b => b.offsetParent && b.innerText.trim() === arguments[0]);"
                    + " if (b.length) { b[b.length-1].click(); return true; } return false;", label);

            if (Boolean.TRUE.equals(clicked)) {
                sleep(1500);
                return true;
            }
            sleep(500);
        }

        return false;
    }

    // Toast messages shown in the next few seconds
    public String getToast(int seconds) {

        long end = System.currentTimeMillis() + seconds * 1000L;

        while (System.currentTimeMillis() < end) {
            Object text = js("return [...document.querySelectorAll('[class*=toast]')]"
                    + ".map(t => t.textContent.trim()).filter(t => t).join(' | ');");

            if (text != null && !text.toString().isBlank()) {
                return text.toString();
            }
            sleep(200);
        }

        return "";
    }

    // Links of the page: "text > href" for each
    public List<String> pageLinks() {

        List<String> links = new ArrayList<>();

        for (WebElement a : driver.findElements(By.xpath(PAGE + "//a[@href]"))) {
            links.add(a.getText().trim() + " > " + a.getAttribute("href"));
        }

        return links;
    }

    public String hrefOf(String linkText) {

        List<WebElement> links = driver.findElements(By.xpath(PAGE + "//a[normalize-space()="
                + Module_Page.text(linkText) + "]"));

        return links.isEmpty() ? null : links.get(0).getAttribute("href");
    }

    public void clickLink(String linkText) {

        wait.jsClick(By.xpath("(" + PAGE + "//a[normalize-space()=" + Module_Page.text(linkText) + "])[1]"));

        sleep(1000);
        waitForContent(20);
    }

    // Clicks any element (link, span, button) showing exactly this text
    public void clickText(String text) {

        wait.jsClick(By.xpath("(" + PAGE + "//*[self::a or self::span or self::button][normalize-space()="
                + Module_Page.text(text) + "])[last()]"));

        sleep(1500);
    }

    public String currentPath() {

        return (String) js("return location.pathname;");
    }

    // ============================================================
    // HEADER: chat and notification icons
    // ============================================================

    // The small number on the chat icon (0 when there is none)
    public int getChatBadge() {

        return headerBadge("/chat/users");
    }

    public int getNotificationBadge() {

        return headerBadge("/notifications");
    }

    private int headerBadge(String hrefPart) {

        Object text = js("const a=[...document.querySelectorAll('header a')]"
                + ".find(a => (a.getAttribute('href')||'').includes(arguments[0]));"
                + " return a ? a.innerText.trim() : '';", hrefPart);

        String digits = text == null ? "" : text.toString().replaceAll("\\D", "");

        return digits.isEmpty() ? 0 : Integer.parseInt(digits);
    }

    public String getHeaderLink(String hrefPart) {

        return (String) js("const a=[...document.querySelectorAll('header a')]"
                + ".find(a => (a.getAttribute('href')||'').includes(arguments[0]));"
                + " return a ? a.getAttribute('href') : null;", hrefPart);
    }

    public void clickHeaderIcon(String hrefPart) {

        js("[...document.querySelectorAll('header a')]"
                + ".find(a => (a.getAttribute('href')||'').includes(arguments[0])).click();", hrefPart);

        sleep(1000);
        waitForContent(20);
    }

    // Reloads Home until the chat badge reaches at least this number
    public int waitForChatBadge(int atLeast, int seconds) {

        long end = System.currentTimeMillis() + seconds * 1000L;
        int badge = 0;

        while (System.currentTimeMillis() < end) {
            open("home");
            sleep(2500);
            badge = getChatBadge();
            if (badge >= atLeast) {
                return badge;
            }
            sleep(3000);
        }

        return badge;
    }

    // ============================================================
    // NOTIFICATIONS
    // ============================================================

    // "broadcast" (General) or "personal"
    public void openNotifications(String tab) {

        open("notifications/" + tab);

        sleep(2000);
    }

    // Choices of the "All Messages" filter of Personal
    public List<String> getNotificationFilterChoices() {

        wait.jsClick(By.xpath(PAGE + "//a[contains(@class,'mw-150')]"));

        sleep(800);

        List<String> choices = new ArrayList<>();

        for (WebElement a : driver.findElements(By.xpath(PAGE + "//*[contains(@class,'dropdown-menu')]//a"))) {
            String text = WaitUtils.attribute(a, "textContent").trim();
            if (!text.isEmpty()) {
                choices.add(text);
            }
        }

        return choices;
    }

    public void chooseNotificationFilter(String choice) {

        if (!WaitUtils.attribute(driver.findElement(By.xpath(PAGE + "//*[contains(@class,'dropdown-menu')]")), "class")
                .contains("show")) {
            wait.jsClick(By.xpath(PAGE + "//a[contains(@class,'mw-150')]"));
            sleep(800);
        }

        wait.jsClick(By.xpath(PAGE + "//*[contains(@class,'dropdown-menu')]//a[normalize-space()="
                + Module_Page.text(choice) + "]"));

        sleep(2000);
    }

    public String getNotificationFilter() {

        return wait.waitForVisible(By.xpath(PAGE + "//a[contains(@class,'mw-150')]")).getText().trim();
    }

    // Opens Personal notifications again and again until one mentions this text
    public boolean waitForPersonalNotification(String text, int seconds) {

        long end = System.currentTimeMillis() + seconds * 1000L;

        while (System.currentTimeMillis() < end) {
            openNotifications("personal");
            if (pageText().contains(text)) {
                return true;
            }
            sleep(5000);
        }

        return false;
    }

    // ============================================================
    // PARTNERS
    // ============================================================

    // Tier name -> partner names, in page order ("Platinum: A, B")
    public List<String> getPartnerTiers() {

        Object tiers = js("const out=[];"
                + " document.querySelectorAll('section.wrapper .row').forEach(r => {"
                + "   const h=r.querySelector('h3'); if (!h) return;"
                + "   const names=[...r.querySelectorAll('img')].map(i => i.alt).filter(a => a);"
                + "   out.push(h.innerText.trim() + ': ' + names.join(', '));"
                + " }); return out;");

        List<String> list = new ArrayList<>();

        for (Object tier : (List<?>) tiers) {
            list.add(String.valueOf(tier));
        }

        return list;
    }

    public List<String> getPartnerNames() {

        List<String> names = new ArrayList<>();

        for (WebElement img : driver.findElements(By.xpath(PAGE + "//div[contains(@class,'col-4')]//img"))) {
            if (img.isDisplayed()) {
                names.add(img.getAttribute("alt"));
            }
        }

        return names;
    }

    public void searchPartners(String text) {

        WebElement box = wait.waitForVisible(By.xpath(PAGE + "//input[@type='text']"));

        box.sendKeys(Keys.chord(Keys.COMMAND, "a"), Keys.chord(Keys.CONTROL, "a"), Keys.BACK_SPACE);
        box.sendKeys(text);

        sleep(2500);
    }

    public void openPartner(String name) {

        wait.jsClick(By.xpath(PAGE + "//img[@alt=" + Module_Page.text(name)
                + "]/ancestor::div[contains(@class,'col-4')][1]"));

        wait.until(d -> WaitUtils.currentUrl(d).contains("/sponsor/detail/"));
        wait.waitForVisible(By.xpath(PAGE + "//h1[normalize-space()='" + AppNames.PARTNER_DETAILS + "']"));
        waitForContent(20);
    }

    // Text under the "Description" heading ("" when there is no such heading)
    public String getPartnerDescription() {

        Object text = js("const h=[...document.querySelectorAll('section.wrapper h3, section.wrapper h4, section.wrapper h5')]"
                + ".find(e => e.innerText.trim() === 'Description');"
                + " if (!h) return '';"
                + " let n=h.nextElementSibling, t='';"
                + " while (n && !/^(H3|H4|H5)$/.test(n.tagName)) { t += ' ' + n.innerText; n = n.nextElementSibling; }"
                + " if (!t.trim() && h.parentElement) t = h.parentElement.innerText.replace('Description','');"
                + " return t.replace(/\\s+/g,' ').trim();");

        return text == null ? "" : text.toString();
    }

    // The social and website links of the detail page
    public List<String> getExternalLinks() {

        List<String> links = new ArrayList<>();

        for (WebElement a : driver.findElements(By.xpath(PAGE + "//a[starts-with(@href,'http')]"))) {
            links.add(a.getAttribute("href"));
        }

        return links;
    }

    public void clickBackArrow() {

        wait.jsClick(By.xpath("(" + PAGE + "//a[@href='javascript:;'][following-sibling::h1])[1]"));

        sleep(1000);
        waitForContent(20);
    }

    // ============================================================
    // SESSIONS
    // ============================================================

    // Side panels keep grey placeholder cards in the page while closed
    public static final String NOT_IN_PANEL = "[not(ancestor::div[contains(@class,'offcanvas')])]";

    public static final String[] SESSION_TABS = {"All Sessions", "AI Recommended", "My Bookings", "My Favourites"};

    private String sessionCard(String title) {

        return PAGE + "//div[contains(@class,'timeline-event')]" + NOT_IN_PANEL + "[.//h4[normalize-space()=" + Module_Page.text(title) + "]]";
    }

    public void selectSessionDay(String dayLabel) {

        wait.jsClick(By.xpath(PAGE + "//button[contains(normalize-space()," + Module_Page.text(dayLabel) + ")]"));

        sleep(1500);
        waitForContent(20);
    }

    public List<String> getSessionTitles() {

        List<String> titles = new ArrayList<>();

        for (WebElement h : driver.findElements(By.xpath(PAGE + "//div[contains(@class,'timeline-event')]" + NOT_IN_PANEL + "//h4"))) {
            titles.add(WaitUtils.attribute(h, "textContent").trim());
        }

        return titles;
    }

    public boolean isSessionFavourite(String title) {

        return !driver.findElements(By.xpath(sessionCard(title) + "//i[contains(@class,'bi-bookmark-fill')]")).isEmpty();
    }

    public void toggleSessionFavourite(String title) {

        wait.jsClick(By.xpath(sessionCard(title) + "//a[.//i[contains(@class,'bi-bookmark')]]"));

        sleep(2500);
    }

    public void openSessionDetails(String title) {

        wait.jsClick(By.xpath(sessionCard(title) + "//h4/parent::div"));

        waitForPanelText("Session Details", 10);

        // The heading shows first; the title and time load a moment later
        waitForPanelText(title, 10);
    }

    // The session search box opens with the magnifier button
    public void searchSessions(String text) {

        List<WebElement> boxes = driver.findElements(By.id("search"));

        if (boxes.isEmpty() || !boxes.get(0).isDisplayed()) {
            wait.jsClick(By.xpath(PAGE + "//button[contains(@class,'circle-md')]"));
            sleep(800);
        }

        WebElement box = wait.waitForVisible(By.id("search"));

        box.sendKeys(Keys.chord(Keys.COMMAND, "a"), Keys.chord(Keys.CONTROL, "a"), Keys.BACK_SPACE);
        box.sendKeys(text, Keys.ENTER);

        sleep(2000);
        waitForContent(20);
    }

    // ============================================================
    // NETWORKING: switch, Block, favourite
    // ============================================================

    private static final String NETWORKING_SWITCH =
            "document.querySelector('section.wrapper .form-switch input[role=switch]')";

    public boolean isOpenToNetworking() {

        wait.waitForPresence(By.xpath(PAGE + "//label[normalize-space()='Open to networking']"));

        return Boolean.TRUE.equals(js("return " + NETWORKING_SWITCH + ".checked;"));
    }

    public void clickOpenToNetworking() {

        js(NETWORKING_SWITCH + ".click();");
    }

    // Button in the open profile panel: "Block" or "Unblock"
    public boolean isPanelButtonShown(String label) {

        return wait.isVisible(By.xpath(Networking_Page.OPEN_PANEL + "//button[normalize-space()="
                + Module_Page.text(label) + "]"), 8);
    }

    public void clickPanelButton(String label) {

        wait.jsClick(By.xpath(Networking_Page.OPEN_PANEL + "//button[normalize-space()="
                + Module_Page.text(label) + "]"));

        sleep(1500);
    }

    // Bookmark in the header of the open profile panel
    public boolean isPanelBookmarked() {

        return !driver.findElements(By.xpath(Networking_Page.OPEN_PANEL
                + "//div[contains(@class,'offcanvas-header')]//i[contains(@class,'bi-bookmark-fill')]")).isEmpty();
    }

    public void clickPanelBookmark() {

        wait.jsClick(By.xpath(Networking_Page.OPEN_PANEL
                + "//div[contains(@class,'offcanvas-header')]//a[.//i[contains(@class,'bi-bookmark')]]"));

        sleep(2500);
    }

    // Show Blocked Users (or another filter switch) in the networking filters
    public void applyNetworkingFilter(String label) {

        wait.jsClick(By.xpath(PAGE + "//form//button[@type='button' and contains(@class,'bg-transparent')]"));

        wait.waitForVisible(By.xpath(Networking_Page.OPEN_PANEL + "[.//*[@id='filterAccordion']]"));

        wait.jsClick(By.xpath(Networking_Page.OPEN_PANEL + "//label[normalize-space()=" + Module_Page.text(label) + "]"));

        wait.jsClick(By.xpath(Networking_Page.OPEN_PANEL + "//button[normalize-space()='Apply Filters']"));

        sleep(3000);
    }

    // ============================================================
    // DIRECTORY FILTERS (Speakers, Exhibitors)
    // ============================================================

    // Labels and headings inside the filter panel of the page
    public List<String> getFilterPanelItems() {

        Object items = js("const o=[...document.querySelectorAll('section.wrapper .offcanvas')]"
                + ".find(o => o.querySelector('input[name=sort]'));"
                + " return o ? [...o.querySelectorAll('h3,h4,label,button')]"
                + ".map(e => e.textContent.replace(/\\s+/g,' ').trim()).filter(t => t) : [];");

        List<String> list = new ArrayList<>();

        for (Object item : (List<?>) items) {
            list.add(String.valueOf(item));
        }

        return list;
    }

    // ============================================================
    // EVENT WALL: Report panel
    // ============================================================

    private static final String OTHERS_POST = "const p=[...document.querySelectorAll('section.wrapper .card, section.wrapper > div > div')]"
            + ".find(e => e.querySelector('.like') && e.querySelector('h5') && !e.querySelector('h5').innerText.includes(arguments[0]));";

    // Opens "Report Post" on the first post written by someone else.
    // Returns the author's name, or null when every post is the user's own.
    public String openReportOnSomeoneElsesPost(String ownName) {

        Object author = js(OTHERS_POST + " if (!p) return null;"
                + " p.querySelector('a[data-bs-toggle=dropdown]').click();"
                + " return p.querySelector('h5').innerText.trim();", ownName);

        if (author == null) {
            return null;
        }

        sleep(800);

        js(OTHERS_POST + " [...p.querySelectorAll('.dropdown-menu span')]"
                + ".find(s => s.textContent.trim() === 'Report Post').parentElement.click();", ownName);

        waitForPanelText("Please select a problem", 10);

        return author.toString();
    }

    public List<String> getReportReasons() {

        List<String> reasons = new ArrayList<>();

        for (WebElement li : driver.findElements(By.xpath(Networking_Page.OPEN_PANEL + "//li[contains(@class,'list-group-item')]"))) {
            reasons.add(li.getText().trim());
        }

        return reasons;
    }

    // Picks a reason (it is only highlighted; nothing is sent)
    public void pickReportReason(String reason) {

        wait.jsClick(By.xpath(Networking_Page.OPEN_PANEL + "//li[normalize-space()=" + Module_Page.text(reason) + "]"));

        sleep(500);
    }

    public String getPickedReportReason() {

        List<WebElement> active = driver.findElements(By.xpath(Networking_Page.OPEN_PANEL
                + "//li[contains(concat(' ', normalize-space(@class), ' '), ' active ')]"));

        return active.isEmpty() ? "" : active.get(0).getText().trim();
    }

    public boolean isReportButtonShown() {

        return wait.isVisible(By.xpath(Networking_Page.OPEN_PANEL + "//button[normalize-space()='Report']"), 5);
    }

    // ============================================================

    public static void sleep(long ms) {

        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
