package com.Base;

import java.time.Duration;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.events.EventFiringDecorator;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

import com.Listeners.TestListener;
import com.Utils.ConfigReader;
import com.Utils.ExtentReportManager;
import com.Utils.FailureRecorder;
import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.MediaEntityBuilder;

public class Base {

    protected WebDriver driver;
    protected ExtentReports extent;

    // Takes the screenshot and recording when a test fails
    private FailureRecorder recorder;

    @BeforeMethod
    public void setUp() {

        extent = ExtentReportManager.getReportInstance();

        ChromeOptions options = new ChromeOptions();

        options.addArguments("--disable-notifications");
        options.addArguments("--disable-popup-blocking");
        options.addArguments("--start-maximized");

        WebDriver chrome = new ChromeDriver(options);

        /*
         * The recorder watches every page opened, click and text typed,
         * so a failed test can be replayed step by step.
         */
        recorder = new FailureRecorder(chrome);

        driver = new EventFiringDecorator<WebDriver>(recorder).decorate(chrome);

        /*
         * No implicit wait.
         * We will use explicit waits through WaitUtils.
         */
        driver.manage().timeouts()
                .implicitlyWait(Duration.ZERO);

        driver.manage().timeouts()
                .pageLoadTimeout(Duration.ofSeconds(60));

        driver.manage().timeouts()
                .scriptTimeout(Duration.ofSeconds(30));

        // =========================================================
        // OPEN APPLICATION
        // =========================================================

        String url = ConfigReader.getProperty("url");

        System.out.println("========================================");
        System.out.println("Opening URL: " + url);

        driver.get(url);

        System.out.println("Current URL: " + driver.getCurrentUrl());
        System.out.println("Page Title: " + driver.getTitle());
        System.out.println("========================================");
    }

    @AfterMethod
    public void tearDown(ITestResult result) {

        // Save the screenshot and recording before the browser closes
        if (driver != null && recorder != null && result.getStatus() != ITestResult.SUCCESS) {

            saveFailureEvidence(result);
        }

        if (driver != null) {

            driver.quit();

            driver = null;
        }

        if (extent != null) {

            extent.flush();
        }
    }

    private void saveFailureEvidence(ITestResult result) {

        String name = getClass().getSimpleName() + "_" + result.getMethod().getMethodName();

        String[] files = recorder.saveFailure(name);

        ExtentTest report = TestListener.getTest();

        if (report == null) {
            return;
        }

        try {

            // Paths are relative to the report in test-output/
            if (files[0] != null) {
                report.fail("Screenshot when the test failed:",
                        MediaEntityBuilder.createScreenCaptureFromPath(files[0]).build());
            }

            if (files[1] != null) {
                report.fail("Recording of the last steps:",
                        MediaEntityBuilder.createScreenCaptureFromPath(files[1]).build());
            }

        } catch (Exception e) {
            System.out.println("Could not add the screenshot to the report: " + e.getMessage());
        }
    }
}
