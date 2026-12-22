package com.Page;

import java.util.List;

import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

// Event Feedback form. Every question is required.
public class Feedback_Page {

    private WebDriver driver;
    private WaitUtils wait;

    // ============================================================
    // LOCATORS
    // ============================================================

    // One grey box per question
    private final @NonNull By QUESTIONS =
            By.xpath("//main//form//div[contains(@class,'bg-light')][.//h5]");

    private final @NonNull By SUBMIT =
            By.xpath("//main//form//button[normalize-space()='Submit']");

    // "The field is required." under an unanswered question
    private final @NonNull By REQUIRED_ERRORS =
            By.xpath("//main//form//*[contains(@class,'text-danger')]"
                    + "[normalize-space()='The field is required.']");

    // ============================================================
    // CONSTRUCTOR
    // ============================================================

    public Feedback_Page(WebDriver driver) {

        this.driver = driver;
        this.wait = new WaitUtils(driver);
    }

    // ============================================================
    // ACTIONS
    // ============================================================

    public void openFeedback() {

        driver.get(ConfigReader.getPageUrl("/feedback/event"));

        wait.waitForVisible(SUBMIT);
    }

    public int getQuestionCount() {

        return wait.waitForAllVisible(QUESTIONS).size();
    }

    public void clickSubmit() {

        wait.safeClick(SUBMIT);
    }

    /*
     * Answers every question with its first option, whatever its type
     * (checkbox, radio, star rating, drop-down or text box).
     * This does NOT submit the form.
     */
    public void answerAllQuestions() {

        for (WebElement question : wait.waitForAllVisible(QUESTIONS)) {

            wait.scrollIntoView(question);

            List<WebElement> selects = question.findElements(By.tagName("select"));
            List<WebElement> texts = question.findElements(
                    By.xpath(".//textarea | .//input[@type='text' or @type='number' or not(@type)]"));
            List<WebElement> choices = question.findElements(
                    By.xpath(".//input[@type='checkbox' or @type='radio']"));

            if (!selects.isEmpty()) {

                // Option 0 is "Choose..", so pick the next one
                new Select(selects.get(0)).selectByIndex(1);

            } else if (!choices.isEmpty()) {

                // Star ratings hide the radio button, so click its label
                WebElement label = question.findElement(
                        By.xpath(".//label[@for='" + choices.get(0).getAttribute("id") + "']"));

                wait.safeClick(label);

            } else if (!texts.isEmpty()) {

                texts.get(0).clear();
                texts.get(0).sendKeys("Automation test answer");
            }
        }
    }

    // ============================================================
    // CHECKS
    // ============================================================

    // Number of questions that show at least one "The field is required."
    // (the app sometimes shows the message twice for one question)
    public int getQuestionsWithErrorCount() {

        return (int) wait.waitForAllVisible(QUESTIONS)
                .stream()
                .filter(q -> q.findElements(By.xpath(".//*[contains(@class,'text-danger')]"
                        + "[normalize-space()='The field is required.']"))
                        .stream().anyMatch(el -> el.isDisplayed()))
                .count();
    }

    // Titles of the questions that do NOT show "The field is required."
    public java.util.List<String> getQuestionsWithoutError() {

        java.util.List<String> missing = new java.util.ArrayList<>();

        for (WebElement question : wait.waitForAllVisible(QUESTIONS)) {

            boolean hasError = question.findElements(By.xpath(".//*[contains(@class,'text-danger')]"
                    + "[normalize-space()='The field is required.']"))
                    .stream().anyMatch(el -> el.isDisplayed());

            if (!hasError) {
                missing.add(question.findElement(By.tagName("h5")).getText().replaceAll("\\s+", " ").trim());
            }
        }

        return missing;
    }

    public boolean waitForQuestionsWithErrors(int expected) {

        try {
            wait.until(d -> getQuestionsWithErrorCount() == expected);
            return true;
        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    public int getRequiredErrorCount() {

        return (int) driver.findElements(REQUIRED_ERRORS)
                .stream()
                .filter(el -> el.isDisplayed())
                .count();
    }

    // Waits up to 5 seconds for the given number of errors
    public boolean waitForRequiredErrors(int expected) {

        try {
            wait.until(d -> getRequiredErrorCount() == expected);
            return true;
        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }
}
