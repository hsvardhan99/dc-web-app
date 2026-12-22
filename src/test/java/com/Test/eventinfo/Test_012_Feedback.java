package com.Test.eventinfo;

import org.testng.Assert;
import org.testng.annotations.Test;

import com.Base.Base;
import com.Listeners.RetryAnalizer;
import com.Page.Feedback_Page;
import com.Page.Login_Page;
import com.Utils.ConfigReader;

/*
 * Event Feedback form.
 *
 * These tests never send real feedback: the form is only submitted
 * while it is empty, which the app refuses.
 */
public class Test_012_Feedback extends Base {

    private Feedback_Page openFeedback() {

        new Login_Page(driver).login(
                ConfigReader.getProperty("username"),
                ConfigReader.getProperty("otp")
        );

        Feedback_Page feedbackPage = new Feedback_Page(driver);

        feedbackPage.openFeedback();

        return feedbackPage;
    }

    // Negative: submitting an empty form shows an error on every question
    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifyEmptyFeedbackIsRejected() {

        Feedback_Page feedbackPage = openFeedback();

        int questions = feedbackPage.getQuestionCount();

        Assert.assertTrue(questions > 0, "The feedback form has no questions.");

        Assert.assertEquals(feedbackPage.getRequiredErrorCount(), 0,
                "Errors were shown before submitting.");

        feedbackPage.clickSubmit();

        Assert.assertTrue(
                feedbackPage.waitForQuestionsWithErrors(questions),
                "These required questions show no \"The field is required.\" message: "
                        + feedbackPage.getQuestionsWithoutError()
        );
    }

    // Positive: answering every question clears all the errors
    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifyAnsweringQuestionsClearsErrors() {

        Feedback_Page feedbackPage = openFeedback();

        feedbackPage.clickSubmit();

        Assert.assertTrue(feedbackPage.getRequiredErrorCount() > 0,
                "No errors were shown for the empty form.");

        feedbackPage.answerAllQuestions();

        Assert.assertTrue(
                feedbackPage.waitForRequiredErrors(0),
                "Errors are still shown after answering every question: "
                        + feedbackPage.getRequiredErrorCount()
        );
    }
}
