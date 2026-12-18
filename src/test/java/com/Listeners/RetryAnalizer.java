package com.Listeners;

import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;

public class RetryAnalizer implements IRetryAnalyzer {

    private int retryCount = 0;

    private static final int MAX_RETRY_COUNT = 2;

    @Override
    public boolean retry(ITestResult result) {

        Throwable throwable =
                result.getThrowable();

        if (throwable == null) {

            return false;
        }

        String exceptionName =
                throwable.getClass().getSimpleName();

        /*
         * Retry only failures that could reasonably be transient.
         */

        boolean retryable =
                exceptionName.contains("TimeoutException")
                || exceptionName.contains("StaleElementReferenceException")
                || exceptionName.contains("ElementClickInterceptedException")
                || exceptionName.contains("WebDriverException");

        if (retryable && retryCount < MAX_RETRY_COUNT) {

            retryCount++;

            System.out.println(
                    "Retrying test. Attempt: "
                    + retryCount
                    + " / "
                    + MAX_RETRY_COUNT
            );

            return true;
        }

        return false;
    }
}