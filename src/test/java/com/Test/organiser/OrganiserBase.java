package com.Test.organiser;

import org.openqa.selenium.Rectangle;
import org.openqa.selenium.WebDriver;
import org.testng.annotations.BeforeMethod;

import com.Base.Base;
import com.Page.Login_Page;
import com.Page.organiser.OrganiserLogin_Page;
import com.Page.organiser.OrganiserReports_Page;
import com.Page.organiser.OrganiserSetup_Page;
import com.Utils.ConfigReader;

/*
 * For tests that compare the web app with the organiser panel. The web app
 * (user 1) is on the left half of the screen, the panel on the right half.
 */
public class OrganiserBase extends Base {

    protected WebDriver panel;
    protected String userEmail;

    protected OrganiserSetup_Page setup;
    protected OrganiserReports_Page reports;

    @Override
    protected Rectangle firstWindowArea() {

        return LEFT_HALF;
    }

    @BeforeMethod
    public void setUpOrganiser() {

        panel = openBrowser(RIGHT_HALF);

        new OrganiserLogin_Page(panel).login();

        userEmail = ConfigReader.getProperty("username");
        new Login_Page(driver).login(userEmail, ConfigReader.getProperty("otp"));

        setup = new OrganiserSetup_Page(panel);
        reports = new OrganiserReports_Page(panel);
    }
}
