package com.Test.chats;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import com.Base.TwoUserBase;
import com.Page.Chat_Panel;
import com.Page.Chats_Page;
import com.Page.Networking_Page;

/*
 * Chats: the three lists (Active Chats, Request Received, Requested Chats)
 * for both users.
 *
 * In this event "Chat" on a profile opens the conversation straight away;
 * there is no "Let's Connect" request button. So the request lists can
 * only be checked for what is in them: each must show its total, and
 * either people or "No Data Found!".
 */
public class Test_027_ChatLists extends TwoUserBase {

    // The drop-down offers exactly the three lists, and Active Chats is open first
    @Test
    public void verifyChatListChoices() {

        SoftAssert softAssert = new SoftAssert();

        for (WebDriver browser : new WebDriver[]{driver, driver2}) {

            String who = browser == driver ? user1Name : user2Name;

            Chats_Page chats = new Chats_Page(browser);

            chats.open();

            softAssert.assertEquals(chats.getOpenList(), "Active Chats", who + ": first list shown.");
            softAssert.assertEquals(chats.getListChoices(), List.of(Chats_Page.LISTS), who + ": list choices.");
        }

        softAssert.assertAll();
    }

    /*
     * Every list for both users: it can be chosen, shows "Total N Found",
     * and shows N people, or "No Data Found!" when N is 0.
     */
    @Test
    public void verifyEveryChatListForBothUsers() {

        SoftAssert softAssert = new SoftAssert();

        for (WebDriver browser : new WebDriver[]{driver, driver2}) {

            String who = browser == driver ? user1Name : user2Name;

            Chats_Page chats = new Chats_Page(browser);

            chats.open();

            for (String list : Chats_Page.LISTS) {

                chats.showList(list);

                String where = who + " > " + list;

                softAssert.assertEquals(chats.getOpenList(), list, where + ": not selected.");

                int total = chats.getTotal();

                softAssert.assertTrue(total >= 0, where + ": no total. Page: " + chats.getPageText());

                if (total == 0) {
                    softAssert.assertTrue(chats.isNoDataShown(), where + ": 0 found but no empty message.");
                } else {
                    softAssert.assertFalse(chats.isNoDataShown(), where + ": " + total + " found but says No Data Found!");
                    softAssert.assertFalse(chats.getNames().isEmpty(), where + ": " + total + " found but no names shown.");
                }

                System.out.println(where + ": " + chats.getPageText());
            }
        }

        softAssert.assertAll();
    }

    /*
     * After the two users exchange messages, each should have the other in
     * Active Chats, and the search box should find them there.
     */
    @Test
    public void verifyActiveChatsListsAndFindsTheConversation() {

        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM HH:mm:ss"));

        Chat_Panel chat = new Networking_Page(driver).openChatWith(user2Name);

        String message = "[Automation test] Salesforce Agentforce demo at booth 09? - " + stamp;

        chat.sendMessage(message);

        Assert.assertTrue(chat.isMessageShown(message, 15), "The message was not sent.");

        SoftAssert softAssert = new SoftAssert();

        Chats_Page chats1 = new Chats_Page(driver);
        Chats_Page chats2 = new Chats_Page(driver2);

        chats1.open();
        chats2.open();

        softAssert.assertTrue(chats1.getTotal() > 0 && chats1.getPageText().contains(user2Name),
                user1Name + "'s Active Chats does not list " + user2Name + ". Page: " + chats1.getPageText());

        softAssert.assertTrue(chats2.getTotal() > 0 && chats2.getPageText().contains(user1Name),
                user2Name + "'s Active Chats does not list " + user1Name + ". Page: " + chats2.getPageText());

        chats1.search(user2Name);

        softAssert.assertTrue(chats1.getPageText().contains(user2Name),
                "Searching Active Chats for " + user2Name + " finds nothing. Page: " + chats1.getPageText());

        chats1.search("zz-no-such-person-zz");

        softAssert.assertTrue(chats1.isNoDataShown(),
                "Searching for nobody does not show No Data Found!. Page: " + chats1.getPageText());

        softAssert.assertAll();
    }
}
