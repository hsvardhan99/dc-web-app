package com.Base;

import java.util.Objects;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.openqa.selenium.Point;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.events.EventFiringDecorator;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Listeners;

import com.Listeners.TestListener;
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

    // Window sizes in pixels. The app's page is 700 wide, so it fits in half a screen.
    protected static final int HALF_WIDTH = 735;
    private static final int PHONE_WIDTH = 500;
    private static final int TABLET_WIDTH = 800;
    private static final int WINDOW_HEIGHT = 890;

    protected WebDriver driver;
    protected ExtentReports extent;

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

        driver = openBrowser(null, firstWindowCorner());

        openApplication(driver);
    }

    /*
     * Where the first window opens. null = full screen.
     * TwoUserBase changes this, so its windows open side by side.
     */
    protected Point firstWindowCorner() {

        return null;
    }

    /*
     * Opens a new Chrome. Tests between two users call this a second time.
     * Each browser is recorded, and closed after the test.
     */
    protected WebDriver openBrowser() {

        return openBrowser(null, null);
    }

    /*
     * Opens a new Chrome that behaves like a phone or tablet, for example
     * "iPhone 14 Pro Max" or "iPad Pro" (any device in Chrome DevTools).
     * Pass null for a normal desktop Chrome. Used by the multi-device login tests.
     */
    protected WebDriver openBrowser(String phoneOrTablet) {

        return openBrowser(phoneOrTablet, null);
    }

    /*
     * Opens the window at its final size and place straight away. Moving or
     * resizing a window after it opened makes the page jump on the screen.
     *
     *   corner given   half-screen window with its top left corner there
     *   phone, tablet  narrow window, so the page fills it
     *   otherwise      full screen
     */
    protected WebDriver openBrowser(String phoneOrTablet, Point corner) {

        ChromeOptions options = new ChromeOptions();

        if (phoneOrTablet != null) {
            options.setExperimentalOption("mobileEmulation", Map.of("deviceName", phoneOrTablet));
        }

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

        if (isHeadless()) {
            options.addArguments("--headless=new");
            options.addArguments("--window-size=1920,1080");
        } else if (corner != null) {
            options.addArguments("--window-size=" + HALF_WIDTH + "," + WINDOW_HEIGHT);
            options.addArguments("--window-position=" + corner.getX() + "," + corner.getY());
        } else if (phoneOrTablet != null) {
            int width = phoneOrTablet.startsWith("iPad") ? TABLET_WIDTH : PHONE_WIDTH;
            options.addArguments("--window-size=" + width + "," + WINDOW_HEIGHT);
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

    @AfterMethod
    public void tearDown(ITestResult result) {

        // Save screenshots and recordings before the browsers close
        if (result.getStatus() != ITestResult.SUCCESS) {

            for (int i = 0; i < browsers.size(); i++) {
                saveFailureEvidence(result, recorders.get(i), browsers.size() > 1 ? "user" + (i + 1) : null);
            }
        }

        for (WebDriver browser : browsers) {

            try {
                browser.quit();
            } catch (Exception e) {
                // Already closed
            }
        }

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
