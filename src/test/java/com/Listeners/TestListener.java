package com.Listeners;

import com.Utils.ExtentReportManager;
import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;

import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

public class TestListener implements ITestListener {

    private static ExtentReports extent =
            ExtentReportManager.getReportInstance();

    private static ThreadLocal<ExtentTest> test =
            new ThreadLocal<>();

    // The report entry of the test running now (used to attach screenshots)
    public static ExtentTest getTest() {

        return test.get();
    }

    @Override
    public void onTestStart(ITestResult result) {

        ExtentTest extentTest =
                extent.createTest(result.getMethod().getMethodName());

        test.set(extentTest);

        test.get().info("Test execution started.");
    }

    @Override
    public void onTestSuccess(ITestResult result) {

        test.get().pass("Test passed successfully.");
    }

    @Override
    public void onTestFailure(ITestResult result) {

        test.get().fail("Test failed.");

        test.get().fail(result.getThrowable());
    }

    @Override
    public void onTestSkipped(ITestResult result) {

        test.get().skip("Test skipped.");

        if (result.getThrowable() != null) {
            test.get().skip(result.getThrowable());
        }
    }

    // Write the report once more at the end, so the last test's result is in it
    @Override
    public void onFinish(ITestContext context) {

        extent.flush();
    }
}
