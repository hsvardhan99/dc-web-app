package com.Test.chats;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.testng.Assert;
import org.testng.annotations.Test;

import com.Base.TwoUserBase;
import com.Page.Chat_Panel;
import com.Page.Module_Page;
import com.Page.Networking_Page;

/*
 * Chat between two people. User 1 is on the left of the screen,
 * user 2 on the right (unless the run is headless).
 *
 * The messages are really sent, so each one starts with
 * "[Automation test]" and carries the time, which keeps them apart.
 */
public class Test_016_TwoUserChat extends TwoUserBase {

    private static String stamp() {

        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM HH:mm:ss"));
    }

    // Positive: user 1 sends, user 2 receives and replies, user 1 gets the reply
    @Test
    public void verifyMessageAndReplyBetweenTwoUsers() {

        Chat_Panel chat1 = new Networking_Page(driver).openChatWith(user2Name);

        String message = "[Automation test] Hello " + user2Name + " - " + stamp();

        chat1.sendMessage(message);

        Assert.assertTrue(chat1.isMessageShown(message, 15),
                "User 1 does not see the message they sent.");

        Assert.assertEquals(chat1.getTypedText(), "",
                "The message box was not cleared after sending.");

        // User 2 opens the chat with user 1
        Chat_Panel chat2 = new Networking_Page(driver2).openChatWith(user1Name);

        Assert.assertTrue(chat2.isMessageShown(message, 20),
                "User 2 did not receive the message from user 1.");

        String reply = "[Automation test] Reply from " + user2Name + " - " + stamp();

        chat2.sendMessage(reply);

        Assert.assertTrue(chat2.isMessageShown(reply, 15),
                "User 2 does not see the reply they sent.");

        // User 1 should get the reply in the open chat; if it does not
        // appear by itself, open the chat again.
        boolean shownLive = chat1.isMessageShown(reply, 20);

        System.out.println("Reply appeared without reopening the chat: " + shownLive);

        if (!shownLive) {
            chat1 = new Networking_Page(driver).openChatWith(user2Name);
        }

        Assert.assertTrue(chat1.isMessageShown(reply, 20),
                "User 1 did not receive the reply from user 2.");
    }

    // Negative: an empty message, or only spaces, is not sent
    @Test
    public void verifyEmptyMessageIsNotSent() throws InterruptedException {

        Chat_Panel chat = new Networking_Page(driver).openChatWith(user2Name);

        Thread.sleep(3000); // let the old messages load before counting

        int before = chat.getMessageCount();

        chat.clickSend();
        Thread.sleep(3000);

        Assert.assertEquals(chat.getMessageCount(), before,
                "An empty message was sent.");

        chat.sendMessage("     ");
        Thread.sleep(3000);

        Assert.assertEquals(chat.getMessageCount(), before,
                "A message with only spaces was sent.");
    }

    // After chatting, each user should find the other in Chats
    @Test
    public void verifyChatListShowsTheConversation() {

        Chat_Panel chat = new Networking_Page(driver).openChatWith(user2Name);

        chat.sendMessage("[Automation test] Chat list check - " + stamp());

        Module_Page chats1 = new Module_Page(driver);
        Module_Page chats2 = new Module_Page(driver2);

        chats1.openModule("chat/users");
        chats2.openModule("chat/users");

        boolean user1SeesUser2 = chats1.isAnyTextShown(15, user2Name);
        boolean user2SeesUser1 = chats2.isAnyTextShown(15, user1Name);

        Assert.assertTrue(user1SeesUser2 && user2SeesUser1,
                "Chats list is missing the conversation. "
                + user1Name + " sees " + user2Name + ": " + user1SeesUser2 + ", "
                + user2Name + " sees " + user1Name + ": " + user2SeesUser1
                + ". Chats page says: " + chats1.getPageText().replaceAll("\\s+", " "));
    }
}
