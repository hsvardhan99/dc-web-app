package com.Base;

import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.Rectangle;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.testng.annotations.BeforeMethod;

import com.Page.Chat_Panel;
import com.Page.Chats_Page;
import com.Page.Login_Page;
import com.Page.Networking_Page;
import com.Utils.ConfigReader;
import com.Utils.WaitUtils;

/*
 * For tests between two people (meetings, chat, ...).
 *
 *   driver   user 1 (username / otp in config.properties), left half of the screen
 *   driver2  user 2 (username2 / otp2),                     right half of the screen
 *
 * Both users are logged in before each test.
 */
public class TwoUserBase extends Base {

    protected WebDriver driver2;

    protected String user1Email;
    protected String user2Email;

    // Names as the app shows them (read from each user's own profile)
    protected String user1Name;
    protected String user2Name;

    // User 1's window opens on the left half of the screen
    @Override
    protected Rectangle firstWindowArea() {

        return LEFT_HALF;
    }

    // Runs after Base.setUp(), which opened the first browser
    @BeforeMethod
    public void setUpSecondUser() {

        driver2 = openBrowser(RIGHT_HALF);

        openApplication(driver2);

        user1Email = ConfigReader.getProperty("username");
        user2Email = ConfigReader.getProperty("username2");

        new Login_Page(driver).login(user1Email, ConfigReader.getProperty("otp"));
        new Login_Page(driver2).login(user2Email, ConfigReader.getProperty("otp2"));

        user1Name = readOwnName(driver);
        user2Name = readOwnName(driver2);

        System.out.println("User 1: " + user1Name + "   User 2: " + user2Name);
    }

    // Opens My Profile and returns the name shown there
    protected String readOwnName(WebDriver browser) {

        browser.get(ConfigReader.getPageUrl("/profile/mine"));

        String name = new WaitUtils(browser).waitForVisible(
                By.xpath("//section[contains(@class,'wrapper')]//h3[contains(@class,'ellipsis-1')]")
        ).getText().trim();

        // The job title under the name tells the user apart from someone with the same name
        List<WebElement> jobTitle = browser.findElements(
                By.xpath("//section[contains(@class,'wrapper')]//h3[contains(@class,'ellipsis-1')]/following-sibling::div[1]/p"));

        Networking_Page.rememberJobTitle(name,
                jobTitle.isEmpty() ? "" : WaitUtils.attribute(jobTitle.get(0), "textContent").trim());

        return name;
    }

    /*
     * Opens the chat with the other test user, in the window of user 1 (driver)
     * or user 2 (driver2). If the two never chatted, they are connected first.
     */
    protected Chat_Panel openChat(WebDriver from) {

        boolean fromUser1 = from == driver;

        String fromName = fromUser1 ? user1Name : user2Name;
        String toName = fromUser1 ? user2Name : user1Name;

        Networking_Page networking = new Networking_Page(from);

        if (networking.requestChatIfNeeded(toName, "[Automation test] Hello " + toName)) {

            new Chats_Page(fromUser1 ? driver2 : driver).acceptRequestFrom(fromName);
        }

        // Start from a fresh page: the profile and chat panels cover the search box
        networking.open();

        return new Networking_Page(from).openChatWith(toName);
    }
}
