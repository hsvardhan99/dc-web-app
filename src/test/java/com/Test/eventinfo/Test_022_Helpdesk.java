package com.Test.eventinfo;

import java.util.List;

import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.Login_Page;
import com.Page.Module_Page;
import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

// Helpdesk: FAQs, Contact Us and Support Chat
public class Test_022_Helpdesk extends Base {

    private final @NonNull By QUESTIONS = By.cssSelector("#accordionFAQs .accordion-button");

    private void open(String module) {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        new Module_Page(driver).openModule(module);
    }

    // Waits until no answer is still sliding open or closed (Bootstrap
    // ignores a click that comes during the slide)
    private void settle(WaitUtils wait) throws InterruptedException {

        Thread.sleep(300);

        wait.until(d -> d.findElements(By.cssSelector("#accordionFAQs .collapsing")).isEmpty());

        Thread.sleep(300);
    }

    private boolean isAnswerOpen(WebElement question) {

        String target = question.getAttribute("data-bs-target");

        if (target == null) {
            return false; // not a collapsible question
        }

        WebElement answer = driver.findElement(By.cssSelector(target));

        return (" " + answer.getAttribute("class") + " ").contains(" show ");
    }

    // Clicking a question opens its answer and closes the open one
    @Test
    public void verifyFaqOpensAndCloses() throws InterruptedException {

        open("faqs");

        WaitUtils wait = new WaitUtils(driver);

        List<WebElement> questions = wait.waitForVisibleCount(QUESTIONS, 1);

        System.out.println("FAQs: " + questions.size() + " questions");

        // With one question there is nothing to switch between
        if (questions.size() < 2) {
            return;
        }

        WebElement first = questions.get(0);
        WebElement second = questions.get(1);

        wait.safeClick(second);
        settle(wait);

        Assert.assertTrue(isAnswerOpen(second), "The answer did not open: " + second.getText());
        Assert.assertFalse(isAnswerOpen(first), "The other answer did not close: " + first.getText());

        wait.safeClick(second);
        settle(wait);

        Assert.assertFalse(isAnswerOpen(second), "The answer did not close on a second click.");
    }

    // Every FAQ question has an answer
    @Test
    public void verifyEveryFaqHasAnAnswer() throws InterruptedException {

        open("faqs");

        WaitUtils wait = new WaitUtils(driver);

        SoftAssert softAssert = new SoftAssert();

        for (WebElement question : wait.waitForVisibleCount(QUESTIONS, 1)) {

            if (!isAnswerOpen(question)) {
                wait.safeClick(question);
                Thread.sleep(800);
            }

            WebElement answer = driver.findElement(By.cssSelector(question.getAttribute("data-bs-target") + " .accordion-body"));

            softAssert.assertFalse(answer.getText().trim().isEmpty(),
                    "FAQ has no answer: " + question.getText());
        }

        softAssert.assertAll();
    }

    // Contact Us: every contact has a valid email and phone link
    @Test
    public void verifyContactUsLinks() {

        open("sos");

        WaitUtils wait = new WaitUtils(driver);

        List<WebElement> emails = wait.waitForVisibleCount(By.cssSelector("section.wrapper a[href^='mailto:']"), 1);
        List<WebElement> phones = driver.findElements(By.cssSelector("section.wrapper a[href^='tel:']"));

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertEquals(phones.size(), emails.size(), "Some contacts have an email but no phone, or the other way round.");

        for (WebElement email : emails) {
            String href = WaitUtils.attribute(email, "href");
            String address = href.startsWith("mailto:") ? href.substring("mailto:".length()) : href;
            softAssert.assertTrue(address.matches("[^@\\s]+@[^@\\s]+\\.[a-z]{2,}"), "Bad email: " + address);
        }

        for (WebElement phone : phones) {
            String href = WaitUtils.attribute(phone, "href");
            String number = href.startsWith("tel:") ? href.substring("tel:".length()) : href;
            softAssert.assertTrue(number.matches("\\+?[0-9-]{8,}"), "Bad phone number: " + number);
        }

        softAssert.assertAll();
    }

    // Negative: Support Chat does not send an empty message
    @Test
    public void verifySupportChatEmptyMessageNotSent() throws InterruptedException {

        open("support");

        WaitUtils wait = new WaitUtils(driver);

        By messageBox = By.cssSelector("section.wrapper textarea#text");
        By send = By.cssSelector("section.wrapper form button[type='submit']");
        By messages = By.cssSelector("section.wrapper p");

        wait.waitForVisible(messageBox);
        Thread.sleep(2000);

        int before = driver.findElements(messages).size();

        wait.safeClick(send);
        Thread.sleep(2500);

        Assert.assertEquals(driver.findElements(messages).size(), before, "An empty support message was sent.");
    }
}
