package com.Page.organiser;

import java.util.List;
import java.util.Map;

import org.openqa.selenium.WebDriver;

import com.Page.App_Page;

// The Analytics part of the panel: what the users did in the web app
public class OrganiserReports_Page extends Organiser_Page {

    // One line of a report about two people
    public record Contact(String status, String when, String created) {}

    public OrganiserReports_Page(WebDriver driver) {

        super(driver);
    }

    // The user's row in the ranking (null when they are not in it)
    public Map<String, String> ranking(String email) {

        open("analytics/leaderboard");

        return rows().stream().filter(row -> email.equals(row.get("Email"))).findFirst().orElse(null);
    }

    public List<Map<String, String>> ranking() {

        open("analytics/leaderboard");

        return rows();
    }

    // The newest meeting the sender asked the receiver for (null when there is none)
    public Contact newestMeeting(String senderEmail, String receiverEmail) {

        return newest("analytics/meeting-scheduled", senderEmail, receiverEmail);
    }

    // The newest chat request between the two (null when there is none)
    public Contact newestChatRequest(String senderEmail, String receiverEmail) {

        return newest("analytics/chat-connections", senderEmail, receiverEmail);
    }

    private Contact newest(String page, String senderEmail, String receiverEmail) {

        open(page);

        for (Map<String, String> row : rows()) {

            if (row.getOrDefault("Sender Contact", "").contains(senderEmail)
                    && row.getOrDefault("Receiver Contact", "").contains(receiverEmail)) {

                return new Contact(row.getOrDefault("Meeting Status", row.getOrDefault("Status", "")).strip(),
                        row.getOrDefault("Meeting Datetime (Asia/Kolkata)", ""), row.getOrDefault("Created (Asia/Kolkata)", ""));
            }
        }

        return null;
    }

    // Waits until the newest meeting has this status. Returns the last one seen.
    public Contact waitForMeeting(String senderEmail, String receiverEmail, String status) {

        Contact meeting = null;

        for (int i = 0; i < 4; i++) {

            meeting = newestMeeting(senderEmail, receiverEmail);

            if (meeting != null && meeting.status().equals(status)) {
                break;
            }

            App_Page.sleep(2000);
        }

        return meeting;
    }

    // How many Event Feed posts of this user the panel lists
    public long postsOf(String email) {

        open("analytics/feeds");

        return allRows().stream().filter(row -> List.of(row.getOrDefault("Name", "").split("\\R")).contains(email)).count();
    }
}
