package com.Utils;

import java.text.SimpleDateFormat;
import java.util.Date;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;

public class ExtentReportManager {

    private static ExtentReports extent;

    public static ExtentReports getReportInstance() {

        if (extent == null) {

            String timeStamp = new SimpleDateFormat(
                    "yyyy.MM.dd.HH.mm.ss")
                    .format(new Date());

            String reportPath = "test-output/ExtentReport_"
                    + timeStamp + ".html";

            ExtentSparkReporter sparkReporter =
                    new ExtentSparkReporter(reportPath);

            sparkReporter.config()
                    .setDocumentTitle("Automation Test Report");

            sparkReporter.config()
                    .setReportName("Dreamcast Event App Automation");

            extent = new ExtentReports();

            extent.attachReporter(sparkReporter);

            extent.setSystemInfo("Application",
                    "Dreamcast Event App");

            extent.setSystemInfo("Environment",
                    "QA");

            extent.setSystemInfo("Browser",
                    ConfigReader.getProperty("browser"));

        }

        return extent;
    }
}