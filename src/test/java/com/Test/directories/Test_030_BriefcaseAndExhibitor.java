package com.Test.directories;

import java.util.ArrayList;
import java.util.List;

import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.Base;
import com.Page.Documents_Page;
import com.Page.Login_Page;
import com.Utils.ConfigReader;

/*
 * Exhibitor Details (Salesforce) and the Briefcase.
 *
 * The exhibitor has Videos, Documents, Ask A Question and Feedback.
 * A document can be added to the Briefcase from there, and taken out
 * again from the Briefcase. The test puts every document back the way
 * it found it. Questions and feedback are not sent to the exhibitor.
 */
public class Test_030_BriefcaseAndExhibitor extends Base {

    private static final String EXHIBITOR = "Salesforce";

    private Documents_Page login() {

        new Login_Page(driver).login(ConfigReader.getProperty("username"), ConfigReader.getProperty("otp"));

        return new Documents_Page(driver);
    }

    // The exhibitor page shows its name, booth and the four sections
    @Test
    public void verifySalesforceExhibitorDetails() {

        Documents_Page page = login();

        page.openExhibitor(EXHIBITOR);

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertEquals(page.getExhibitorName(), EXHIBITOR, "Exhibitor name.");
        softAssert.assertTrue(page.getExhibitorBooth().matches(".*Booth No\\. *\\S+.*Hall No\\. *\\S+.*"),
                "Booth and hall are not shown: " + page.getExhibitorBooth());
        // Staging also has a Quiz section, checked in Test_059
        softAssert.assertTrue(page.getExhibitorSections().containsAll(List.of("Videos", "Documents", "Ask A Question", "Feedback")),
                "Sections of the exhibitor: " + page.getExhibitorSections());

        softAssert.assertAll();
    }

    /*
     * Videos: the panel lists the exhibitor's videos with their text.
     * The text must be shown as text: today the descriptions show raw
     * "<br />" tags, so that check fails.
     */
    @Test
    public void verifyExhibitorVideos() {

        Documents_Page page = login();

        page.openExhibitor(EXHIBITOR);

        page.openExhibitorSection("Videos");

        String panel = page.getPanelText("Videos");

        System.out.println("Videos panel: " + panel.replaceAll("\\s+", " "));

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(panel.replace("Videos", "").trim().length() > 0 || panel.contains("No Data Found!"),
                "The Videos panel is blank.");
        softAssert.assertFalse(panel.matches("(?s).*<\\s*/?\\s*(br|p|b|div)\\b.*"),
                "Video descriptions show raw HTML tags: " + panel.replaceAll("\\s+", " "));

        softAssert.assertAll();
    }

    /*
     * Documents: each one can be added to the Briefcase, shows there, and
     * can be taken out of the Briefcase again. Every document is left as
     * it was before the test.
     */
    @Test
    public void verifyExhibitorDocumentsInBriefcase() {

        Documents_Page page = login();

        page.openExhibitor(EXHIBITOR);
        page.openExhibitorSection("Documents");
        page.getPanelText("Documents");

        List<String> documents = page.getDocumentNames();

        Assert.assertFalse(documents.isEmpty(), EXHIBITOR + " has no documents.");

        // Remember which were in the Briefcase already
        List<String> alreadyIn = new ArrayList<>();

        for (String doc : documents) {
            if (page.isInBriefcase(doc)) {
                alreadyIn.add(doc);
            }
        }

        SoftAssert softAssert = new SoftAssert();

        List<String> added = new ArrayList<>();

        try {

            // Add the ones that are not in yet
            for (String doc : documents) {

                if (!alreadyIn.contains(doc)) {

                    page.toggleBriefcase(doc);

                    softAssert.assertTrue(page.isInBriefcase(doc), doc + ": not marked as added to the Briefcase.");

                    added.add(doc);
                }
            }

            page.openBriefcase();

            List<String> inBriefcase = page.getDocumentNames();

            for (String doc : documents) {
                softAssert.assertTrue(inBriefcase.contains(doc), doc + " is not in the Briefcase: " + inBriefcase);
            }

            // Take the added ones out again, from the Briefcase page
            for (String doc : added) {

                page.toggleBriefcase(doc);

                page.openBriefcase();

                softAssert.assertFalse(page.getDocumentNames().contains(doc), doc + " is still in the Briefcase after removing it.");
            }

            added.clear();

            page.openBriefcase();

            if (page.getDocumentNames().isEmpty()) {
                softAssert.assertTrue(page.isNoDataShown(), "An empty Briefcase shows no empty message.");
            }

        } finally {

            // If something failed half-way, take out what this test added
            if (!added.isEmpty()) {

                page.openBriefcase();

                for (String doc : added) {
                    if (page.getDocumentNames().contains(doc)) {
                        page.toggleBriefcase(doc);
                    }
                }
            }
        }

        // Back on the exhibitor, each document is as it was
        page.openExhibitor(EXHIBITOR);
        page.openExhibitorSection("Documents");
        page.getPanelText("Documents");

        for (String doc : documents) {
            softAssert.assertEquals(page.isInBriefcase(doc), alreadyIn.contains(doc), doc + ": Briefcase state was not restored.");
        }

        softAssert.assertAll();
    }

    /*
     * Ask A Question opens the exhibitor's question page with the list of
     * questions and the question form (with a character counter). No
     * question is sent to the exhibitor.
     */
    @Test
    public void verifyAskAQuestionForm() {

        Documents_Page page = login();

        page.openExhibitor(EXHIBITOR);
        page.openExhibitorSection("Ask A Question");

        com.Page.Module_Page module = new com.Page.Module_Page(driver);

        SoftAssert softAssert = new SoftAssert();

        softAssert.assertTrue(module.isUrlContaining("/ask-a-question/exhibitor/"), "Wrong address: " + driver.getCurrentUrl());
        softAssert.assertTrue(module.isTextShown(EXHIBITOR), "The question page does not name the exhibitor.");
        softAssert.assertTrue(module.isAnyTextShown(10, "No Question Found!", "?"),
                "The question page shows neither questions nor 'No Question Found!'.");

        new com.Utils.WaitUtils(driver).jsClick(org.openqa.selenium.By.xpath("//*[self::a or self::button][normalize-space()='Ask Question' or normalize-space()='Add New']"));

        new com.Utils.WaitUtils(driver).isVisible(org.openqa.selenium.By.xpath(
                com.Page.Networking_Page.OPEN_PANEL + "//*[normalize-space()='Submit Question']"), 15);

        String form = new com.Page.Networking_Page(driver).getTopPanelText();

        softAssert.assertTrue(form.contains("Your Question"), "The question form did not open: " + form);
        softAssert.assertTrue(form.matches("(?s).*0 / \\d+ characters.*"), "No character counter: " + form);
        softAssert.assertTrue(form.contains("Submit Question"), "No Submit Question button: " + form);

        softAssert.assertAll();
    }
}
