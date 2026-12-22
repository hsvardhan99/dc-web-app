package com.Page;

import java.util.List;

import org.jspecify.annotations.NonNull;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

import com.Utils.WaitUtils;

/*
 * The 1-on-1 chat panel. It opens from the Chat button on a person's
 * profile. Messages show inside #chatBodyCont.
 */
public class Chat_Panel {

    private final WebDriver driver;
    private final WaitUtils wait;

    private static final String PANEL =
            Networking_Page.OPEN_PANEL + "[.//div[@id='chatBodyCont']]";

    private final @NonNull By MESSAGE_BOX = By.xpath(PANEL + "//textarea[@id='text']");

    private final @NonNull By SEND = By.xpath(PANEL + "//button[@type='submit']");

    private final @NonNull By MESSAGES = By.xpath(PANEL + "//div[@id='chatBodyCont']//p");

    private final @NonNull By CLOSE = By.xpath(PANEL + "//a[@aria-label='Close']");

    public Chat_Panel(WebDriver driver) {

        this.driver = driver;
        this.wait = new WaitUtils(driver);
    }

    public void waitUntilOpenWith(String name) {

        wait.waitForVisible(By.xpath(PANEL + "//h2[normalize-space()=" + Module_Page.text(name) + "]"));
        wait.waitForVisible(MESSAGE_BOX);
    }

    public boolean isOpen() {

        return wait.isVisible(MESSAGE_BOX, 5);
    }

    public void sendMessage(String message) {

        wait.clearAndType(MESSAGE_BOX, message);

        wait.safeClick(SEND);
    }

    // Clicks send without typing anything
    public void clickSend() {

        wait.safeClick(SEND);
    }

    public boolean isMessageShown(String message, int seconds) {

        return wait.isVisible(By.xpath(PANEL + "//div[@id='chatBodyCont']//p[normalize-space()="
                + Module_Page.text(message) + "]"), seconds);
    }

    public int getMessageCount() {

        return driver.findElements(MESSAGES).size();
    }

    public List<@NonNull String> getMessages() {

        return driver.findElements(MESSAGES).stream().map(el -> el.getText()).toList();
    }

    public String getTypedText() {

        return driver.findElement(MESSAGE_BOX).getAttribute("value");
    }

    public void close() {

        wait.safeClick(CLOSE);
    }
}
