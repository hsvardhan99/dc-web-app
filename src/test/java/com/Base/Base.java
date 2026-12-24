package com.Base;

import java.util.Objects;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.openqa.selenium.Rectangle;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.events.EventFiringDecorator;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.AfterSuite;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Listeners;

import com.Listeners.TestListener;
import com.Page.Login_Page;
import com.Utils.AppNames;
import com.Utils.ConfigReader;
import com.Utils.DownloadUtils;
import com.Utils.ExtentReportManager;
import com.Utils.FailureRecorder;
import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.MediaEntityBuilder;

// Attach the report listener here too, so the report fills in when tests
// are started from the editor without testng.xml (TestNG keeps one per class).
@Listeners(TestListener.class)
public class Base {

    // This Mac's screen in pixels, without the menu bar
    private static final int SCREEN_WIDTH = 1470;
    private static final int SCREEN_HEIGHT = 923;

    // Two windows side by side are two equal halves that cover the whole
    // screen (the app's page is 700 wide, so it fits in a half)
    protected static final Rectangle LEFT_HALF = area(0, SCREEN_WIDTH / 2);
    protected static final Rectangle RIGHT_HALF = area(SCREEN_WIDTH / 2, SCREEN_WIDTH / 2);

    protected WebDriver driver;
    protected ExtentReports extent;

    // The last test's browsers. They stay on the screen until the next test's
    // window shows the app, so the desktop does not flash up between tests.
    private static final List<WebDriver> previousBrowsers = new ArrayList<>();

    // Every browser this test opened, with the recorder that watches it
    private final List<WebDriver> browsers = new ArrayList<>();
    private final List<FailureRecorder> recorders = new ArrayList<>();
    private final Map<WebDriver, Path> downloadFolders = new HashMap<>();

    // ============================================================
    // HEADLESS
    // ============================================================

    /*
     * Headless = Chrome runs without opening a window.
     *
     * Set it in src/test/config.properties:   headless=true
     * or for one run only, in the terminal:   HEADLESS=true bash run-test.sh
     * or as a JVM option (VS Code, Eclipse):  -Dheadless=true
     *
     * The JVM option wins over the terminal setting, which wins over the file.
     */
    public static boolean isHeadless() {

        String value = System.getProperty("headless");

        if (value == null || value.isBlank()) {
            value = System.getenv("HEADLESS");
        }

        if (value == null || value.isBlank()) {
            value = ConfigReader.getProperty("headless", "false");
        }

        return Boolean.parseBoolean(value.trim());
    }

    // ============================================================
    // OPEN AND CLOSE BROWSERS
    // ============================================================

    @BeforeMethod
    public void setUp() {

        extent = ExtentReportManager.getReportInstance();

        // The tests post, chat and edit profiles, so they never run on production
        if (!AppNames.STAGING) {
            throw new IllegalStateException("The tests run on staging only. Check url in config.properties: "
                    + ConfigReader.getProperty("url"));
        }

        try {

            driver = openBrowser(firstWindowArea());

            openApplication(driver);

        } finally {

            closePreviousBrowsers();
        }
    }

    // Also closes the last test's browsers when the whole run is over
    @AfterSuite(alwaysRun = true)
    public void closePreviousBrowsers() {

        for (WebDriver browser : previousBrowsers) {

            try {
                browser.quit();
            } catch (Exception e) {
                // Already closed
            }
        }

        previousBrowsers.clear();
    }

    /*
     * Where the first window opens. null = maximised.
     * Tests that use two windows at once return LEFT_HALF, and open the
     * second one on the RIGHT_HALF.
     */
    protected Rectangle firstWindowArea() {

        return null;
    }

    // More Chrome settings for one test class, e.g. a simulated camera
    protected List<String> extraChromeArguments() {

        return List.of();
    }

    /*
     * Opens a new Chrome. Tests between two users call this a second time.
     * Each browser is recorded, and closed once the next test has started.
     */
    protected WebDriver openBrowser() {

        return openBrowser(null);
    }

    /*
     * Opens the window at its final size and place straight away. Moving or
     * resizing a window after it opened makes the page jump on the screen.
     *
     *   area given     exactly that part of the screen
     *   otherwise      maximised
     */
    protected WebDriver openBrowser(Rectangle area) {

        ChromeOptions options = new ChromeOptions();

        options.addArguments("--disable-notifications");
        options.addArguments("--disable-popup-blocking");

        // Each browser saves its downloads in its own folder, so a test
        // can check the files it downloaded (see downloadFolder()).
        Path downloads = DownloadUtils.newFolder();

        Map<String, Object> prefs = new HashMap<>();
        prefs.put("download.default_directory", downloads.toString());
        prefs.put("download.prompt_for_download", false);
        prefs.put("plugins.always_open_pdf_externally", true);

        options.setExperimentalOption("prefs", prefs);

        options.addArguments(extraChromeArguments());

        if (isHeadless()) {
            options.addArguments("--headless=new");
            options.addArguments("--window-size=1920,1080");
        } else if (area != null) {
            options.addArguments("--window-size=" + area.getWidth() + "," + area.getHeight());
            options.addArguments("--window-position=" + area.getX() + "," + area.getY());
        } else {
            options.addArguments("--start-maximized");
        }

        WebDriver chrome = new ChromeDriver(options);

        /*
         * No implicit wait.
         * We will use explicit waits through WaitUtils.
         */
        chrome.manage().timeouts().implicitlyWait(Objects.requireNonNull(Duration.ZERO));
        chrome.manage().timeouts().pageLoadTimeout(Objects.requireNonNull(Duration.ofSeconds(60)));
        chrome.manage().timeouts().scriptTimeout(Objects.requireNonNull(Duration.ofSeconds(30)));

        /*
         * The recorder watches every page opened, click and text typed,
         * so a failed test can be replayed step by step.
         */
        FailureRecorder recorder = new FailureRecorder(chrome);

        WebDriver watched = new EventFiringDecorator<WebDriver>(recorder).decorate(chrome);

        browsers.add(watched);
        recorders.add(recorder);
        downloadFolders.put(watched, downloads);

        return watched;
    }

    // A part of the screen, over its full height
    private static Rectangle area(int left, int width) {

        return new Rectangle(left, 0, SCREEN_HEIGHT, width);
    }

    // Where this browser saves the files it downloads
    protected Path downloadFolder(WebDriver browser) {

        return downloadFolders.get(browser);
    }

    protected void openApplication(WebDriver browser) {

        String url = ConfigReader.getProperty("url");

        System.out.println("========================================");
        System.out.println("Opening URL: " + url);

        browser.get(url);

        System.out.println("Current URL: " + browser.getCurrentUrl());
        System.out.println("Page Title: " + browser.getTitle());
        System.out.println("========================================");
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown(ITestResult result) {

        // Save screenshots and recordings before the browsers close
        if (result.getStatus() != ITestResult.SUCCESS) {

            for (int i = 0; i < browsers.size(); i++) {
                saveFailureEvidence(result, recorders.get(i), browsers.size() > 1 ? "user" + (i + 1) : null);
            }
        }

        browsers.forEach(Login_Page::keepRenewedLogins);

        // Closed when the next test's window is ready, see setUp()
        previousBrowsers.addAll(browsers);

        browsers.clear();
        recorders.clear();
        downloadFolders.clear();
        driver = null;

        if (extent != null) {

            extent.flush();
        }
    }

    private void saveFailureEvidence(ITestResult result, FailureRecorder recorder, String who) {

        String name = getClass().getSimpleName() + "_" + result.getMethod().getMethodName()
                + (who == null ? "" : "_" + who);

        String[] files = recorder.saveFailure(name);

        ExtentTest report = TestListener.getTest();

        if (report == null) {
            return;
        }

        String label = who == null ? "" : " (" + who + ")";

        try {

            // Paths are relative to the report in test-output/
            if (files[0] != null) {
                report.fail("Screenshot when the test failed" + label + ":",
                        MediaEntityBuilder.createScreenCaptureFromPath(files[0]).build());
            }

            if (files[1] != null) {
                report.fail("Recording of the last steps" + label + ":",
                        MediaEntityBuilder.createScreenCaptureFromPath(files[1]).build());
            }

        } catch (Exception e) {
            System.out.println("Could not add the screenshot to the report: " + e.getMessage());
        }
    }
}
