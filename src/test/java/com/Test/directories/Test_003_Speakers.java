package com.Test.directories;

import java.util.List;

import org.testng.Assert;
import org.testng.annotations.Test;

import com.Base.Base;
import com.Listeners.RetryAnalizer;
import com.Page.Speakers_Page;

public class Test_003_Speakers extends Base {

    // No login needed: guests can open the Speakers page.
    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifySpeakerSearch() {

        Speakers_Page speakersPage =
                new Speakers_Page(driver);

        speakersPage.openSpeakers();

        List<String> allSpeakers =
                speakersPage.getSpeakerNames();

        Assert.assertTrue(
                allSpeakers.size() >= 2,
                "At least 2 speakers are needed to test search."
        );

        // Use the 2nd speaker, so the list must change after searching.
        // The name comes from the page, so this works for any event.
        String speakerName = allSpeakers.get(1);

        speakersPage.searchSpeaker(speakerName);

        for (String name : speakersPage.getSpeakerNames()) {

            Assert.assertTrue(
                    name.contains(speakerName),
                    "Search for '" + speakerName
                    + "' also showed '" + name + "'."
            );
        }

        System.out.println(
                "Speaker search verified for: " + speakerName
        );
    }

    // Negative: a name that does not exist shows "No Data Found!" and no speakers.
    @Test(retryAnalyzer = RetryAnalizer.class)
    public void verifySpeakerSearchWithNoMatch() {

        Speakers_Page speakersPage =
                new Speakers_Page(driver);

        speakersPage.openSpeakers();

        Assert.assertTrue(
                speakersPage.searchShowsNoData("zzqxwv no such speaker"),
                "\"No Data Found!\" was not shown for a speaker that does not exist."
        );

        Assert.assertEquals(
                speakersPage.getVisibleCount(),
                0,
                "Speakers were listed for a search that should match nothing."
        );
    }
}
