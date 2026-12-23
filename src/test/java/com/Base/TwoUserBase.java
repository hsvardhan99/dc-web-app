package com.Base;

import org.openqa.selenium.By;
import org.openqa.selenium.Point;
import org.openqa.selenium.WebDriver;
import org.testng.annotations.BeforeMethod;

import com.Page.Login_Page;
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
    protected Point firstWindowCorner() {

        return new Point(0, 0);
    }

    // Runs after Base.setUp(), which opened the first browser
    @BeforeMethod
    public void setUpSecondUser() {

        driver2 = openBrowser(null, new Point(HALF_WIDTH, 0));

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

        return new WaitUtils(browser).waitForVisible(
                By.xpath("//section[contains(@class,'wrapper')]//h3[contains(@class,'ellipsis-1')]")
        ).getText().trim();
    }
}
