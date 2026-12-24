package com.Page.organiser;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;

import com.Page.App_Page;
import com.Utils.WaitUtils;

/*
 * What all pages of the organiser panel have in common: a menu, and a table
 * or a form. This class only reads. Nothing in the panel is changed.
 */
public class Organiser_Page {

    protected final WebDriver driver;
    protected final WaitUtils wait;

    // The list of the page: the first table with column titles
    private static final String TABLE = "const t=[...document.querySelectorAll('table')].find(x => x.tHead && x.tBodies.length);";

    public Organiser_Page(WebDriver driver) {

        this.driver = driver;
        this.wait = new WaitUtils(driver);
    }

    protected Object js(@NonNull String script, @Nullable Object @NonNull ... args) {

        return ((JavascriptExecutor) driver).executeScript(script, args);
    }

    // ============================================================
    // OPEN
    // ============================================================

    // Opens a page of the panel, e.g. "webinar-hub/speakers", and waits until its content stands still
    public void open(String page) {

        driver.get(OrganiserLogin_Page.address(page));

        wait.waitForVisible(OrganiserLogin_Page.MENU);

        String before = "";

        for (int i = 0; i < 25; i++) {

            App_Page.sleep(1000);

            String now = fingerprint();

            // An empty list can also be one that is still loading: wait longer for it
            boolean empty = !columns().isEmpty() && cells().isEmpty();

            if (hasContent() && now.equals(before) && (!empty || i >= 12)) {
                break;
            }

            before = now;
        }

        OrganiserLogin_Page.saveLogin(driver);
    }

    private String fingerprint() {

        return js("return document.body.innerText.length + '/' + document.querySelectorAll('tr,input').length;").toString();
    }

    /*
     * True when the page has filled rows, a "no data" message, or a form of its own
     * (every page carries the hidden Change Password form, which does not count).
     */
    public boolean hasContent() {

        return Boolean.TRUE.equals(js(TABLE
                + " if (t && (/\\bno (data|record)/i.test(t.innerText) || [...t.tBodies[0].rows].some(r => r.innerText.trim() || r.querySelector('input')))) return true;"
                + " if (/Showing 0 to 0|no data found/i.test(document.body.innerText)) return true;"
                + " return [...document.querySelectorAll('input,textarea,iframe')].some(e => e.offsetParent"
                + " && !/password/.test(e.name + e.type));"));
    }

    // The part of the address behind /ops/
    public String currentPage() {

        return WaitUtils.currentUrl(driver).replaceAll(".*/ops/", "").replaceAll("[?#].*", "");
    }

    public String text() {

        return js("return document.body.innerText.replace(/\\s+/g,' ').trim();").toString();
    }

    // ============================================================
    // TABLE
    // ============================================================

    @SuppressWarnings("unchecked")
    public List<String> columns() {

        return (List<String>) js(TABLE + " return t ? [...t.tHead.rows[0].cells].map(c => c.innerText.trim().replace(/\\s+/g,' ')) : [];");
    }

    // The rows on the screen: column title -> text of the cell (lines kept)
    public List<Map<String, String>> rows() {

        List<String> columns = columns();
        List<Map<String, String>> rows = new ArrayList<>();

        for (List<String> cells : cells()) {

            Map<String, String> row = new LinkedHashMap<>();

            for (int i = 0; i < Math.min(columns.size(), cells.size()); i++) {
                row.put(columns.get(i), cells.get(i));
            }

            rows.add(row);
        }

        return rows;
    }

    // The rows on the screen as plain cells, without empty rows and "No data found"
    @SuppressWarnings("unchecked")
    public List<List<String>> cells() {

        return (List<List<String>>) js(TABLE + " return t ? [...t.tBodies[0].rows].filter(r => r.cells.length > 1 && r.innerText.trim())"
                + ".map(r => [...r.cells].map(c => c.innerText.trim())) : [];");
    }

    // N in "Showing 1 to 10 of N entries" (0 when the page does not say)
    public int total() {

        Object total = js("const m=document.body.innerText.match(/Showing \\d+ to \\d+ of (\\d+)/); return m ? +m[1] : 0;");

        return ((Number) total).intValue();
    }

    // The rows of all pages of a long list (presses the page numbers 2, 3, ...)
    public List<Map<String, String>> allRows() {

        List<Map<String, String>> all = new ArrayList<>(rows());

        for (int page = 2; page < 50; page++) {

            By number = By.xpath("//button[contains(@class,'page-link')][normalize-space()='" + page + "']");

            // "Showing 1 to 10 of 33 entries": all of them must be read
            if (all.size() >= total() || !wait.isVisible(number, 5)) {
                break;
            }

            List<Map<String, String>> before = rows();

            wait.jsClick(number);

            for (int i = 0; i < 20 && (rows().equals(before) || rows().isEmpty()); i++) {
                App_Page.sleep(500);
            }

            App_Page.sleep(500);
            all.addAll(rows());
        }

        return all;
    }

    // Many cells hold two lines, e.g. the name and the company below it
    public static String firstLine(String cell) {

        return cell == null ? "" : cell.strip().split("\\R")[0].strip();
    }

    // The first lines of one column, over all pages
    public List<String> names(String page, String column) {

        open(page);

        return allRows().stream().map(row -> firstLine(row.get(column))).filter(name -> !name.isEmpty()).toList();
    }

    // ============================================================
    // FORM
    // ============================================================

    // The value in the field with this name or id ("" when it is empty or not there)
    public String field(String name) {

        Object value = js("const e=[...document.querySelectorAll('input,textarea')].find(x => x.name===arguments[0] || x.id===arguments[0]);"
                + " return e ? e.value : '';", name);

        return value.toString().strip();
    }
}
