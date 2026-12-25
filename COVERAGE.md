# Coverage map

Every module, sub-module and sub-sub-module of the event app (`/eapp`), and the test that checks it.
The tree was taken from a read-only crawl of the live app on 22 Dec 2026, logged in as test user 1:
the 28 items of the side menu, the header icons, about 50 pages, and the panels, tabs, filters and buttons on each.
On 23 Dec 2026 it was compared with the list of page addresses inside the app itself, which added the login screens
and the pages that no menu links to.

Sections follow the suite's flow (`testng.xml`, modules 01 to 17).
Test names are `Class.method`; the class files are under `src/test/java/com/Test/<module folder>/`.

**Staging and production:** since 23 Dec 2026 the suite runs on staging. Staging calls Exhibitors "Partners" and Partners
"Sponsors", opens Agenda as its own page, and shows a guest two Sessions tabs instead of four. The `url` in `config.properties`
decides which of these the tests expect (`Utils/AppNames.java`). The tests refuse to run on production.
✅ and ❌ below are the results on staging of the complete run of 24 Dec 2026 and its reruns.

Legend: ✅ covered · ⚠️ covered as far as the event allows today (see [Limits](#limits)) · ❌ the test finds an app bug

Each part is checked both ways where the app allows it: **positive** (it works with good input) and
**negative** (bad input, a guest, or a forbidden action is refused, and nothing breaks).
Negative checks are marked **(−)**.

---

## App shell (on every page)

| Part | Sub-part | Test |
|---|---|---|
| Side menu | All 28 items: Home, Leaderboard, Travel Desk, Quiz, My Badge, Networking, Exhibitors, Speakers, Agenda, Helpdesk, Partners, Sessions, Event Feed, Briefcase, Social Wall, My Meetings, AI Gallery, AI Matches, Floor Plan, PhotoBooth, Nearby Attractions, Poll, Resource Center, Infodesk, My Profile, Feedback | ✅ `Test_036_NavigationShell.verifyEverySideMenuItemOpensItsPage` (clicks each one, checks the page and the active mark) |
| Side menu (−) | Unknown address shows "Page not found" (guest and logged in), and the app keeps working | ✅ `Test_036.verifyUnknownAddressShowsPageNotFound` |
| Header (−) | A guest clicking chat or bell is asked to log in; Search stays open to guests | ✅ `Test_036.verifyGuestHeaderIconsAskToLogin` |
| Header | Chat icon → Chats, with unread badge; (−) badge clears once read | ✅ `Test_036.verifyHeaderIconsOpenTheirPages`, `Test_033_Notifications.verifyChatBadgeShowsAndClears` |
| | Bell → Notifications | ✅ `Test_036.verifyHeaderIconsOpenTheirPages` |
| | Magnifier → Search | ✅ `Test_036.verifyHeaderIconsOpenTheirPages`, `Test_011_Search` |
| | (−) Symbols, script (XSS), SQL, 300 characters, spaces only: no crash, no error, nothing runs | ✅ `Test_045_SearchNegatives.verifyGlobalSearchOddInput` |
| Login wall | Guest sees modules; (−) is asked to log in for personal ones | ✅ `Test_004_LoginRequired`, `Test_007_GuestModules` |
| Scrolling | Long pages, inner lists, endless lists; (−) the endless attendee list stops at the total and never restarts (`Test_048.verifyEndlessAttendeeListStopsAtTheTotal`) | ✅ `Test_021_Scroll` (3 tests) |
| Layout | Desktop: page not wider than the screen, in the middle; (−) no broken pictures, no "undefined" text | ✅ `Test_056_PageLayout` (2 tests, 17 open pages and 18 personal pages) |
| Empty states | (−) "No Data Found!" and status messages on every empty list | ✅ `Test_020_EmptyStates` |

## 01 Login and Access

| Sub-module | Sub-sub-module | Test |
|---|---|---|
| Log in | Email → OTP → Sign in; (−) refusals in the next row | ✅ `Test_001_Login.verifyLogin` |
| | (−) Empty email, wrong email, wrong OTP | ✅ `Test_009_LoginValidation` (3 tests) |
| Guest | Modules open to guests; (−) Login Required pop-up on every personal module page | ✅ `Test_004_LoginRequired`, `Test_007_GuestModules` |
| | (−) Login Required on every personal sub-page too (My Calendar, My Bookings, Privacy, Time Zone, Scan, Contacts, Invites, Personal notifications, Favourites tabs, Travel tabs, AI Matches tabs, Edit Profile, AI Profile, Certificate, Gallery, Support Chat, a meeting, a deep link) | ✅ `Test_048_AccessAndListNegatives.verifyGuestCannotOpenPersonalSubPages` |
| Log out | Log out; (−) Cancel on the confirmation keeps you logged in | ✅ `Test_010_Logout` (2 tests) |
| Same user, several devices | The same email logs in on a second device (a second browser) and opens the same account | ✅ `Test_053_MultiDeviceLogin.verifySameEmailCanLogInOnASecondDevice` |
| | Two different users stay logged in at the same time | ✅ `Test_053.verifyDifferentUsersStayLoggedInTogether` |
| | The newest login wins over three devices (first → second → third → first); (−) the Login reward stays 100 | ✅ `Test_053.verifyLatestLoginWinsAcrossThreeDevices` |
| | Log out on one device, then log in on another | ✅ `Test_053.verifyLogoutOnOneDeviceThenLoginOnAnother` |
| | The email in capitals opens the same account | ✅ `Test_053.verifyEmailInCapitalsOpensTheSameAccount` |
| | (−) One session per user: the older device is signed out by itself and shows "Login Required" | ✅ `Test_053.verifyOlderDeviceIsSignedOutAfterNewLogin` |
| | (−) A signed-out device's login, copied into a fresh browser, does not work | ✅ `Test_053.verifySignedOutSessionCannotBeReused` |
| | (−) A wrong OTP on a second device keeps the first one logged in | ✅ `Test_053.verifyWrongOtpOnSecondDeviceKeepsFirstLoggedIn` |
| | (−) Asking for an OTP on a second device and not finishing keeps the first one logged in | ✅ `Test_053.verifyUnfinishedLoginOnSecondDeviceKeepsFirstLoggedIn` |
| | (−) An email with spaces around it is refused with a message (or trimmed to the same account) | ✅ `Test_053.verifyEmailWithSpacesOnSecondDevice` |
| Other login screens | Password login: boxes, hidden password, links to SignUp, Forgot Password, OTP and Magic Link | ✅ `Test_054_LoginOptions.verifyPasswordLoginScreenAndLinks` |
| | (−) Password login: empty boxes, wrong email, short password refused | ✅ `Test_054.verifyPasswordLoginRefusesWrongInput` |
| | (−) Magic Link and Forgot Password: empty and wrong email refused | ✅ `Test_054.verifyMagicLinkAndForgotPasswordRefuseWrongEmail` |
| | (−) Reset password: empty and different passwords refused | ✅ `Test_054.verifyResetPasswordRefusesWrongInput` |
| | (−) Made-up login links do not log anyone in | ✅ `Test_054.verifyMadeUpLoginLinksDoNotLogIn` |

## 02 Home and Navigation

| Sub-module | Sub-sub-module | Test |
|---|---|---|
| Greeting | "Hi, name", event dates and venue; (−) a guest's Home is not personalised (`Test_048.verifyGuestHomeIsNotPersonalised`) | ✅ `Test_032_MoreModules.verifyHomePageSections` |
| Shortcuts | My Meetings, My Badge, My Profile, Favourites | ✅ `Test_036.verifyHomeShortcutsAndFeatureTiles` |
| Shortcuts (−) | A guest clicking them is asked to log in and stays on Home | ✅ `Test_036.verifyGuestHomeShortcutsAskToLogin` |
| Banner | Slides and their dots | ✅ `Test_036.verifyHomeBannerSlides` |
| Banner (−) | Clicking the dot of the shown slide keeps it | ✅ `Test_036.verifyBannerActiveDotKeepsItsSlide` |
| Sessions | View All, Know More; (−) no Home link opens a missing page | ✅ `Test_034.verifyHomeLinksOpenTheirPages`, `verifyHomeKnowMoreOpensTheSession` |
| Features | Exhibitors, AI Gallery, Speakers, Floor Plan tiles; (−) no Home link opens a missing page | ✅ `Test_036.verifyHomeShortcutsAndFeatureTiles` |
| Recommended For You | Cards and View All; (−) no Home link opens a missing page | ✅ `Test_032.verifyHomePageSections`, `Test_034.verifyHomeLinksOpenTheirPages` |
| Partners, Resource Center, Event Feed | Sections and View All; (−) no Home link opens a missing page | ✅ `Test_032.verifyHomePageSections`, `Test_034.verifyHomeLinksOpenTheirPages` |
| Venue, Social Media | Map link, LinkedIn / Instagram / Twitter / Facebook / YouTube / website; (−) see External links | ✅ `Test_034.verifyHomeLinksOpenTheirPages` |
| External links (−) | No empty, "undefined" or plain-http link on Home, Infodesk, Nearby Attractions, My Profile, Helpdesk | ✅ `Test_047_MoreNegatives.verifyNoBrokenOrInsecureExternalLinks` |
| Every module | Each module page opens with its title and tabs; (−) a guest is asked to log in (`Test_004`) | ✅ `Test_005_ViewModules` |
| Global search | Exhibitors, Speakers, Networking, Sessions tabs; match; (−) no match; AI Matches search | ✅ `Test_011_Search` (4 tests) |
| Pages outside the menu | Gallery: Images and Videos tabs, or (−) empty state | ✅ `Test_055_DirectPages.verifyGalleryTabs` |
| | Certificate, AI Profile Preview (never saved), AI Matches > Speakers, Picbot | ✅ `Test_055.verifyPagesOutsideTheMenuOpen` |
| Deep links | `/dl?page=...` opens the named page; (−) an unknown page does not break the app | ✅ `Test_055.verifyDeepLinks` |
| Unknown ids (−) | Meeting goes back to My Meetings; speaker and partner show no "undefined" | ✅ `Test_055.verifyUnknownIdsDoNotBreakThePage` |
| | Session that does not exist is not shown as a real one | ❌ `Test_055.verifyUnknownSessionIsNotShownAsReal` (see [Known app issues](#known-app-issues-found-by-the-suite)) |

## 03 My Profile and Settings

| Sub-module | Sub-sub-module | Test |
|---|---|---|
| My Profile | Info (email, mobile, website), Bio, Keywords, Social Media links, settings button; (−) a guest is asked to log in | ✅ `Test_040_ProfileDetails.verifyProfileSectionsAndLinks` |
| Other people's profiles (−) | No edit, save or settings controls | ✅ `Test_040.verifyOtherProfilesCannotBeEdited` |
| | Shortcuts: Favourites, My Meetings, My Badge, Briefcase, My Notes, My Calendar, Floor Plan | ✅ `Test_034.verifyMyProfileShortcutsAndInfo` |
| Edit Profile | Every field saved and shown | ✅ `Test_002_EditProfile` |
| | (−) Mobile with letters refused | ✅ `Test_043_EditProfileNegative.verifyMobileWithLettersIsRefused` |
| | (−) Mobile must be 6 to 14 digits (5 and 15 refused) | ✅ `Test_043.verifyMobileLengthLimits` |
| | (−) LinkedIn that is not a web address refused; website the same | ❌ `Test_043.verifyInvalidLinksAreRefused`: the website is not checked (see [Known app issues](#known-app-issues-found-by-the-suite)) |
| | Photo upload and remove | ❌ `Test_031_Uploads.verifyProfilePhotoUploadAndRemove` |
| | (−) A PDF is refused as photo ("Only PNG and JPEG images are allowed") | ✅ `Test_043.verifyNonImageFileIsNotUsedAsPhoto` |
| Profile Settings | Settings pages open; Mute notifications saved; (−) a guest is asked to log in | ❌ `Test_013_ProfileSettings` (2 tests; the switch shows off although mute is saved) |
| Privacy Preferences | 1-on-1 Chat, 1-2-1 Meeting, Make profile public | ✅ `Test_023_PrivacyAndTimezone.verifyPrivacyOptionsShown`, `verifyPrivacyChangeIsSaved` |
| | (−) 1-on-1 Chat off: the other user has no Chat button | ✅ `Test_044_PrivacyBlocksOthers.verifyChatOffRemovesChatForOthers` |
| | (−) 1-2-1 Meeting off: the other user has no Schedule 1-2-1 | ✅ `Test_044.verifyMeetingOffRemovesScheduleForOthers` |
| Time Zone | Search finds a city; (−) no match | ✅ `Test_023` (2 tests) |
| My Notes | List or (−) empty state; (−) a guest is asked to log in | ✅ `Test_005`, `Test_020`; agreement with the "With Notes" filter in `Test_037.verifyWithNotesFilterMatchesMyNotes` |

## 04 Agenda and Sessions

| Sub-module | Sub-sub-module | Test |
|---|---|---|
| Agenda (menu) | Opens its page, PDF drawn, download button, Back shows Home; (−) the download is a real PDF | ✅ `Test_015_Agenda` (3 tests); PDF download in `Test_029` |
| Sessions tabs | All Sessions, AI Recommended, My Bookings, My Favourites | ✅ `Test_019_ModuleTabs.verifySessionsTabs`, `Test_034.verifySessionTabs` |
| | (−) My Bookings lists no unbooked session | ✅ `Test_047.verifyMyBookingsHasNoUnbookedSession` |
| Days | Every event day: sessions or (−) "No Data Found!" | ✅ `Test_020.verifyEverySessionDay` |
| Search | Finds a session; (−) no match | ✅ `Test_034.verifySessionSearch` |
| | (−) Symbols, script, SQL, long text, spaces | ✅ `Test_045.verifySessionSearchOddInput` |
| Session card | Bookmark add; (−) and remove | ✅ `Test_034.verifySessionFavouriteAddAndRemove` |
| | Book Now / Booked / Requested; (−) past session cannot be booked | ✅ `Test_032.verifyPastSessionCannotBeBooked` |
| | Watch (streamed sessions) | ✅ `Test_038_SessionPanel.verifyWatchOpensTheStream` |
| | Add → Google / Outlook / Apple calendar | ✅ `Test_029.verifyAddSessionToCalendar` |
| Session details panel | Title, time, hall, close | ✅ `Test_034.verifySessionDetailsPanel` |
| | Ask A Question panel (questions list, Ask Question button) | ✅ `Test_038.verifySessionPanelTabs` (never sent) |
| | (−) Empty question refused ("Question is required"), nothing added | ✅ `Test_038.verifyEmptyQuestionIsNotSubmitted` |
| | (−) Question box stops at its limit (2043 characters) | ✅ `Test_038.verifyQuestionLengthLimit` (never sent) |
| | (−) Feedback and Poll cannot be answered before the session | ✅ `Test_038.verifyFeedbackAndPollClosedBeforeTheSession` |
| | Session Feedback panel | ⚠️ `Test_038.verifySessionPanelTabs` (opens only after the session ends) |
| | Session Poll panel | ⚠️ `Test_038.verifySessionPanelTabs` (opens when the session is live) |
| | Add to calendar choices | ✅ `Test_038.verifySessionPanelCalendarChoices` |
| My Calendar | Every day of the event, today highlighted; (−) a guest is asked to log in (`Test_048`) | ✅ `Test_032.verifyMyCalendarDays` |

## 05 Speakers, Exhibitors and Partners

| Sub-module | Sub-sub-module | Test |
|---|---|---|
| Speakers | Featured Speakers row: shown, opens the speaker; (−) no blank or repeated card | ✅ `Test_042_FeaturedSections.verifyFeaturedSpeakersAndExhibitors` |
| | List, search; (−) no match | ✅ `Test_003_Speakers` (2 tests) |
| | (−) Symbols, script, SQL, long text, spaces | ✅ `Test_045.verifySpeakerSearchOddInput` |
| | Filters: sort A-Z / Z-A / Randomize, With Notes | ✅ `Test_034.verifySpeakerAndExhibitorFilterOptions` |
| | (−) With Notes lists nobody on Speakers and Exhibitors when there are no notes | ✅ `Test_047.verifyWithNotesOnSpeakersAndExhibitorsShowsNobody` |
| | Speaker profile panel | ✅ `Test_034.verifySpeakerProfilePanel` |
| Exhibitors | Featured Exhibitors row: shown, opens the exhibitor; (−) no blank or repeated card | ✅ `Test_042_FeaturedSections.verifyFeaturedSpeakersAndExhibitors` |
| | List, search; (−) no match | ✅ `Test_008_ExhibitorSearch` (2 tests) |
| | (−) Symbols, script, SQL, long text, spaces | ✅ `Test_045.verifyExhibitorSearchOddInput` |
| | Filters, Exhibitor Type | ✅ `Test_034.verifySpeakerAndExhibitorFilterOptions` |
| | Load More | ✅ `Test_034.verifyExhibitorLoadMore` |
| | (−) Load More never goes past the total, never restarts the list, and lists all once it is gone | ✅ `Test_047.verifyLoadMoreNeverExceedsTheTotal` |
| | Exhibitor page: details, videos, documents to Briefcase | ✅ `Test_030_BriefcaseAndExhibitor` (3 tests) |
| | Ask A Question form, Feedback form | ✅ `Test_030.verifyAskAQuestionForm`, `Test_034.verifyExhibitorFeedbackFormOpens` (opened, never sent) |
| | Favourite an exhibitor | ✅ `Test_035_TwoUserPrivacy.verifyFavouriteExhibitorFromItsPage` |
| Partners | Platinum / Gold tiers, search; (−) no match; every partner page | ✅ `Test_034.verifyPartnerTiersAndSearch`, `verifyEveryPartnerDetailPage` |
| | (−) Symbols, script, SQL, long text | ✅ `Test_045.verifyPartnerSearchOddInput` |
| Briefcase | List or (−) empty state; (−) a guest is asked to log in | ✅ `Test_005`, `Test_020`, `Test_030.verifyExhibitorDocumentsInBriefcase` |

## 06 Networking and AI Matches

| Sub-module | Sub-sub-module | Test |
|---|---|---|
| Attendee list | Count, endless scroll | ✅ `Test_024`, `Test_021.verifyNetworkingLoadsMoreOnScroll` |
| Search | Partial name, clear; (−) no match, special characters | ✅ `Test_024_Networking` (4 tests) |
| Filters | Sort A-Z / Z-A | ✅ `Test_024.verifySortByName` |
| | Randomize, Reset | ✅ `Test_037_NetworkingDetails.verifyRandomizeAndReset` |
| | (−) Randomize loses or repeats nobody | ✅ `Test_037.verifyRandomizeDoesNotLoseOrRepeatPeople` |
| | Show Blocked Users; (−) blocked users are hidden everywhere else | ✅ `Test_035.verifyBlockAndUnblock` |
| | With Notes; (−) lists nobody when there are no notes | ✅ `Test_037.verifyWithNotesFilterMatchesMyNotes` |
| | Category search; (−) unknown category says "No data found" | ✅ `Test_037.verifyCategorySearchInFilters` |
| | All options shown | ✅ `Test_024.verifyFilterOptions` |
| Top of page | Open to networking switch (saved, restored) | ✅ `Test_035.verifyOpenToNetworkingSwitchIsSaved` |
| | (−) Switched off, the other user no longer finds the user | ❌ `Test_049_OpenToNetworkingTwoUsers.verifyClosedToNetworkingHidesUserFromOthers` (see [Known app issues](#known-app-issues-found-by-the-suite)) |
| | My Contacts, My Meetings, AI Matches buttons | ✅ `Test_037.verifyNetworkingShortcuts` |
| Attendee list (−) | The user is not listed among their own attendees | ✅ `Test_037.verifyOwnNameIsNotInTheAttendeeList` |
| Profile panel | Attendee / Representative Profile, name, job, keywords, bookmark, Block | ✅ `Test_037.verifyAttendeeProfilePanel` |
| | Find each other; search the other user by name | ✅ `Test_018_TwoUserNetworking` |
| | Block / Unblock; (−) Cancel does not block; blocked users cannot find or meet each other | ✅ `Test_035.verifyBlockAndUnblock` |
| | Favourite an attendee | ✅ `Test_035.verifyFavouriteAttendeeFromProfile` |
| | Chat, Schedule 1-2-1 | see 07 Chats and 08 Meetings |
| AI Matches | Attendees, Exhibitors, Sessions tabs and lists; search; (−) no match | ✅ `Test_019.verifyAiMatchesTabs`, `Test_034.verifyAiMatchesLists`, `Test_011.verifyAIMatchesSearch` |
| | (−) Symbols, script, SQL, long text, spaces | ✅ `Test_045.verifyAiMatchesSearchOddInput` |

## 07 Chats

| Sub-module | Sub-sub-module | Test |
|---|---|---|
| Chat panel | Message and reply between two users; (−) empty message not sent | ✅ `Test_016_TwoUserChat` (2 tests) |
| Chat list | Active Chats, Request Received, Requested Chats | ✅ `Test_027_ChatLists` (3 tests), `Test_016.verifyChatListShowsTheConversation` |
| | Search in the list; (−) unknown name finds nobody | ✅ `Test_027.verifyActiveChatsListsAndFindsTheConversation` |
| | (−) Symbols, script, SQL, long text, spaces | ✅ `Test_045.verifyChatSearchOddInput` |

## 08 Meetings

| Sub-module | Sub-sub-module | Test |
|---|---|---|
| Tabs | Confirmed, Invites; (−) a guest is asked to log in | ✅ `Test_019.verifyMyMeetingsTabs`, `Test_004`, `Test_048` |
| Filters | All Meetings, Upcoming; Invitation Received, Invitation Sent; (−) empty lists say "No Data Found!" | ✅ `Test_028.verifyEveryMeetingListAndFilter` |
| Schedule 1-2-1 | Both directions; (−) with no slots, "Sorry, no slots available" and nothing can be booked | ✅ `Test_017_TwoUserMeeting` (3 tests) |
| Request | Sent and received on both sides, the slot is then taken; Revoke; (−) the sender cannot answer their own request | ✅ `Test_057_MeetingLifecycle.verifyRequestAndRevoke` |
| Answer a request | Accept, meeting page, Cancel by the sender; (−) "No" on the question changes nothing; a cancelled meeting leaves Confirmed | ✅ `Test_057.verifyAcceptDetailsAndCancelBySender` |
| | Reject | ✅ `Test_057.verifyReject` |
| Reschedule | Another time, then Cancel by the receiver | ✅ `Test_057.verifyRescheduleAndCancelByReceiver` |
| Mark Meeting Status | Only offered after a meeting has taken place (the slots are on 31 Dec) | ⚠️ not tested yet |
| | Decline; (−) a declined request cannot be accepted; the sender cannot answer their own request | ✅ `Test_041_MeetingDecline.verifyMeetingRequestDecline` |

## 09 Event Wall

| Sub-module | Sub-sub-module | Test |
|---|---|---|
| Feed | Posts shown; both users see the same feed | ✅ `Test_014_EventFeed.verifyPostsAreShown`, `Test_018.verifyBothUsersSeeTheSameEventFeed` |
| | Read more on long posts | ✅ `Test_039_ReadMore.verifyReadMoreShowsTheWholePost` |
| | (−) Short posts have no Read more | ✅ `Test_039.verifyShortPostsHaveNoReadMore` |
| New post | Text post; photos added and removed; (−) empty post refused; (−) no more than five photos | ✅ `Test_014`, `Test_026_EventWallPosts` |
| Reactions | Like, Love, Care, Haha, Wow; (−) choosing the same reaction again takes it away | ❌ `Test_026.verifyEveryReactionOnOwnPost` |
| Comments | Comments between two users, then deleted; (−) empty comment refused | ✅ `Test_014.verifyEmptyCommentIsNotSent`, `Test_025_EventWallTwoUsers` |
| Post menu | Share Post; (−) your own post cannot be reported, and someone else's post or comment cannot be deleted (`Test_025`) | ✅ `Test_026.verifyTextPostAndSharePost` |
| | Report Post (panel and reasons, never sent) | ✅ `Test_034.verifyReportPostPanelOpensAndCloses` |
| Social Wall | Hashtag and posts or (−) empty state | ✅ `Test_020`, `Test_034.verifyPhotoboothSocialWallAndAiGallery` |

## 10 Notifications

| Sub-module | Sub-sub-module | Test |
|---|---|---|
| Tabs | General, Personal; (−) a guest is asked to log in | ✅ `Test_019.verifyNotificationsTabs`, `Test_033.verifyNotificationsPage` |
| Filter | All Messages, Unread Messages; (−) Unread is empty after Mark all as read | ✅ `Test_033.verifyNotificationsPage` |
| Mark all as read | (−) afterwards Unread is empty and the bell shows no number | ✅ `Test_033.verifyMarkAllAsRead` |
| Alerts | Chat badge; reaction and comment alerts reach the post owner; (−) the badge clears once read | ✅ `Test_033` (2 tests) |

## 11 Favourites

| Sub-module | Sub-sub-module | Test |
|---|---|---|
| Tabs | Attendees, Sessions, Exhibitors, Speakers; (−) a guest is asked to log in | ✅ `Test_019.verifyFavouritesTabs` |
| Add and remove | Add; (−) removed items leave the list | ✅ `Test_006_Favourites` |
| Sessions tab | Upcoming label | ✅ `Test_032.verifyFavouriteSessionsUpcomingLabel` |
| | (−) No session without a bookmark in Favourites or My Favourites | ✅ `Test_047.verifyFavouriteSessionListsHaveNoUnbookmarkedSession` |
| Search | (−) Symbols, script, SQL, long text, spaces | ✅ `Test_045.verifyFavouritesSearchOddInput` |

## 12 My Badge and Contacts

| Sub-module | Sub-sub-module | Test |
|---|---|---|
| My Code | QR code; (−) a guest is asked to log in | ✅ `Test_032.verifyMyBadgeShowsQrCode` |
| Scan | (−) Add Manually: empty and unknown codes refused | ❌ `Test_032.verifyAddManuallyRejectsEmptyAndUnknownCodes` |
| My Contacts | All / Scanned / 1-On-1 Contacts filter; (−) an empty filter says "No Data Found!"; a guest is asked to log in | ✅ `Test_032.verifyContactFilters` |
| | Export CSV, contact card (.vcf) | ✅ `Test_029.verifyContactsExportCsv`, ❌ `verifyContactCardHasTheName` |

## 13 Travel Desk

| Sub-module | Sub-sub-module | Test |
|---|---|---|
| Tabs | Flight, Cab, Hotel, Visa, Passport Details; (−) a tab with nothing says "No Details Found!"; a guest is asked to log in | ✅ `Test_019.verifyTravelDeskTabs`, `Test_034.verifyTravelDeskTabsAndDocuments` |
| Flight Details | Add Details form and ticket upload; (−) empty required fields refused (never saved) | ✅ `Test_031.verifyTravelDetailsFormAndTicketUpload` |
| | (−) A .txt file is refused as ticket | ✅ `Test_047.verifyWrongTicketFileTypeIsRefused` |
| | Ticket download | ✅ `Test_029.verifyTravelTicketDownloads` |

## 14 Leaderboard

The Leaderboard has three tabs: **Leaderboard** (podium, "You" row, ranking), **Criteria** (22 ways to earn points,
each with "Only once" or "(upto N)") and **My Points** (what the user earned from each rule).
The reward tests read My Points, do the action, and check the exact change; then they undo the action.

| Sub-module | Sub-sub-module | Test |
|---|---|---|
| Tabs | The three tabs switch and show their own list; Leaderboard first; (−) a guest is asked to log in and sees no data | ✅ `Test_050_LeaderboardRules.verifyLeaderboardTabsSwitch`, `verifyGuestCannotOpenLeaderboard`, `Test_019.verifyLeaderboardTabs` |
| Criteria | Every rule is listed, once each (Login, Photo, Bio, Facebook, LinkedIn, Twitter, Post, Like, Comment, Chat request ×2, Meeting ×2, Exhibitor Page / Profile / Document, Feedback, Scan, Bookmark Attendee / Exhibitor / Session / Speaker) | ✅ `Test_050.verifyCriteriaListsEveryRule` |
| | Points and limit of each rule | ✅ `Test_050.verifyRulePointsAndLimits` |
| | (−) The badge shows the same points as the sentence "Earn N Points" | ❌ `Test_050.verifyEachRuleShowsTheSamePointsAsItsSentence` (see [Known app issues](#known-app-issues-found-by-the-suite)) |
| My Points | Every row is a Criteria rule, in whole rewards; (−) no rule pays more than its limit | ❌ `Test_050.verifyMyPointsNeverExceedTheRuleLimits` (Exhibitor Page) |
| | Login reward is exactly 100, once | ✅ `Test_050.verifyLoginRewardIsGivenExactlyOnce` |
| | My Points add up to the "You" total, and the user's ranking row shows the same total and rank | ✅ `Test_050.verifyMyPointsAddUpToMyTotalAndRank` |
| Ranking | Podium with crown on #1; numbered 1, 2, 3 … with no gap; (−) sorted by points, no negative score | ✅ `Test_050.verifyRankingIsNumberedAndSorted`, `Test_047.verifyLeaderboardHasNoRankOutOfOrder` |
| | Top 50; (−) scrolling does not repeat or lose rows | ✅ `Test_050.verifyRankingScrollsWithoutRepeats` |
| | (−) Names written as HTML/script are shown as text; nothing runs | ✅ `Test_050.verifyNamesAreShownAsPlainText` |
| | Both users see the same totals for each other | ✅ `Test_052_LeaderboardTwoUsers.verifyBothUsersSeeTheSameTotals`, `Test_018.verifyBothUsersSeeTheSameLeaderboard` |
| Rewards: Event Wall | Post +25; (−) deleting it takes the 25 back | ✅ `Test_051_LeaderboardRewards.verifyEventWallPostEarnsPoints` |
| | Like +10, comment +10; (−) unlike and delete take them back | ✅ `Test_051.verifyLikeAndCommentEarnPoints` |
| | Another user's like and comment pay that user; the author is paid for the post; (−) undoing takes them back | ✅ `Test_052.verifyLikeAndCommentFromAnotherUserEarnPoints` |
| Rewards: bookmarks | Session +5 each up to 5; (−) the 6th pays nothing; (−) removing takes the points back | ✅ `Test_051.verifySessionBookmarksEarnPointsUpToTheLimit` |
| | Speaker, Exhibitor: +5 under the limit; (−) nothing at the limit; removing puts it back | ✅ `Test_051.verifySpeakerBookmarkEarnsPointsUpToTheLimit`, `verifyExhibitorBookmarkEarnsPointsUpToTheLimit` |
| | Attendee +5 (up to 10); (−) the bookmarked person is not paid; removing takes it back | ✅ `Test_052.verifyAttendeeBookmarkEarnsPoints` |
| Rewards: exhibitors | Exhibitor Page 10 once; Profile +10 per new exhibitor; (−) revisits pay nothing; never above 10 × exhibitors | ❌ `Test_051.verifyExhibitorVisitRewards` (Exhibitor Page) |
| | Document: steps of 10; (−) opening the same document again pays nothing | ✅ `Test_051.verifyExhibitorDocumentRewardIsNotRepeated` |
| Rewards: profile | Photo +50; (−) a second photo pays nothing more ("Only Once") | ✅ `Test_051.verifyProfilePhotoRewardIsGivenOnce` |
| | (−) Saving Bio, Twitter, Facebook, LinkedIn again pays nothing more | ✅ `Test_051.verifyProfileDetailRewardsAreGivenOnce` |
| Rewards: login | (−) Logging in on several devices pays the Login reward once | ✅ `Test_053.verifyLatestLoginWinsAcrossThreeDevices` |
| Rewards: meetings | Accepting +20, request accepted +20 | ❌ `Test_052.verifyMeetingAcceptRewards` (see [Known app issues](#known-app-issues-found-by-the-suite)) |
| Rewards: chat | Accepted chat request: the one who asked and the one who accepted are both paid | ✅ `Test_058_EveryRewardAction.verifyChatRequestEarnsPoints` |
| | (−) A chat message is not a chat request: no chat-request points | ✅ `Test_052.verifyChatMessageEarnsNoChatRequestPoints` |
| Rewards: scan, feedback, profile | Badge scanned with a simulated camera, contact saved | ✅ `Test_058.verifyScanningABadgeEarnsPoints` |
| | Feedback +100, once; Bio, Twitter, Facebook, LinkedIn each once | ✅ `Test_058.verifyFeedbackEarnsPoints`, `verifyProfileDetailsEarnPoints` |
| | Exhibitor visit and document by the second user | ✅ `Test_058.verifyExhibitorVisitAndDocumentEarnPoints` |
| | Every rule in the Criteria has a test | ✅ `Test_058.verifyEveryRuleHasATest` |
| | (−) An unknown badge code pays no Scanning points; (−) no Feedback points without Feedback | ✅ `Test_051.verifyInvalidBadgeCodeEarnsNoScanPoints`, `verifyNoFeedbackPointsWithoutFeedback` |

## 15 Event Info and Help

| Sub-module | Sub-sub-module | Test |
|---|---|---|
| Helpdesk | FAQs: open; (−) close hides the answer; every FAQ has an answer | ✅ `Test_022_Helpdesk` (2 tests) |
| | Contact Us (Registration Desk, Medical Emergency): call and mail links | ✅ `Test_022.verifyContactUsLinks`, `Test_032.verifyHelpdeskContactLinks` |
| | (−) Support chat: empty message not sent | ✅ `Test_022.verifySupportChatEmptyMessageNotSent` |
| Infodesk | About, User Guide, Do's & Don'ts; social links; (−) no broken or plain-http link | ✅ `Test_019.verifyInfodeskTabs`, `Test_032.verifyInfodeskSocialLinks` |
| Nearby Attractions | Places and map links; (−) no broken or plain-http link | ✅ `Test_032.verifyNearbyAttractions` |
| Floor Plan | Shown and downloaded; (−) the download is a real PDF, not another file | ✅ `Test_034.verifyFloorPlanShowsAndDownloads` |
| PhotoBooth, AI Gallery | (−) a guest is asked to log in | ✅ `Test_034.verifyPhotoboothSocialWallAndAiGallery` |
| Quiz | Quiz page and its status; (−) a guest is asked to log in | ⚠️ `Test_005`, `Test_020` |
| Quiz, Poll (−) | While closed, nothing can be answered (no Start / Submit / Vote, no choices) | ✅ `Test_047.verifyQuizAndPollCannotBeAnsweredWhenClosed` |
| Poll | Poll page and its status; (−) a guest is asked to log in | ⚠️ `Test_005`, `Test_020` |
| Feedback | (−) Empty feedback refused; answering clears errors (never submitted) | ✅ `Test_012_Feedback` (2 tests) |

## 16 Downloads

| What | Test |
|---|---|
| Resource Center documents open and download; (−) each download is a real PDF, not almost empty | ❌ `Test_029.verifyResourceCenterDocumentsOpenAndDownload` |
| Agenda PDF, travel ticket, contacts CSV, contact card, calendar file; (−) no empty or fake file, no "undefined" in the card | ✅ `Test_029_Downloads` (5 more tests) |

## 17 Organiser Panel

Only the pages of the panel (`/eapp/ops`) that feed the web app. The pages for the mobile app and for developers are left out.
The tests only read in the panel; they act in the web app and take everything back.

| What | Test |
|---|---|
| Each page opens with its list or form: people and companies, sessions, engagement, Home / menu / support, reports | ✅ `Test_060_OrganiserPages` (5 tests) |
| Speakers, sessions, menu and leaderboard rules are the same on both sides | ✅ `Test_061_OrganiserSetup.verifySpeakersMatch`, `verifySessionsMatch`, `verifyMenuMatches`, `verifyLeaderboardRulesMatch` |
| Same number of exhibitors; same sponsors | ✅ `Test_061.verifyExhibitorsAndSponsorsMatch` |
| Active FAQs are in the Helpdesk | ❌ `Test_061.verifyFaqsMatch` |
| (−) Load More shows no exhibitor twice | ❌ `Test_061.verifyLoadMoreShowsEveryExhibitorOnce` |
| Points and top 3, a meeting (Pending, then Declined), a post (counted, then gone), the chat connection arrive in the reports | ✅ `Test_062_OrganiserReports` (4 tests) |

---

## Limits

These parts depend on the state of the live event or on the suite's safety rules. The tests check them as far as is possible today and report the reason when they skip:

- **Quiz** says "Quiz hasn't started yet" and **Poll** says "No Active Poll Yet!". The tests check those states. Answering is not tested, because answers cannot be undone and would change the leaderboard.
- **Session Feedback** opens only after a session ends, and **Session Poll** only while it is live. The test opens both panels and checks the message.
- **Meetings** can be requested only when the organiser has set up time slots (now: 31 Dec). Without slots the meeting tests skip with that reason. "Mark Meeting Status" appears only after a meeting has taken place.
- **Some traces cannot be deleted**, neither in the app nor in the panel: chat messages, the chat connection, records of declined meetings, saved contacts, the feedback answer, and the points paid for them.
- **Exhibitor visits are permanent.** The visit test opens only the first 5 exhibitors, so it does not push the test user up the live ranking.
- **Never submitted, by rule**: Support Chat, Report Post / Report comment, the exhibitor Ask A Question and Feedback forms, and session questions. They are opened and checked, but never sent.

## Known app issues found by the suite

- **Load More on Partners repeats partners and leaves others out.** Every page comes in a new random order, so 30 cards show only 22 or 23 different names. `Test_061_OrganiserSetup.verifyLoadMoreShowsEveryExhibitorOnce` fails on this.
- **Two of the three active FAQs are missing in the web app.** The panel lists three with status Active; the server sends the web app one. `Test_061.verifyFaqsMatch` fails on this.
- **Points for an accepted meeting go to the wrong person and rule.** The one who accepts is paid under "Meeting Requests accepted" instead of "accepting", and the one who asked gets nothing. `Test_052.verifyMeetingAcceptRewards` fails on this.
- **Mute Notifications always shows off after a reload**, although it is saved: `/users/get` returns 1, but after a reload the page uses the stored login data, which still says 0. A user who muted notifications cannot see it. `Test_013.verifyMuteNotificationIsSaved` fails on this.
- **The menu covers the page in a desktop window narrower than about 700 px** (phones are fine). Found by hand on 24 December 2026, no test yet.
- **Quiz shows “1 of 1 Answered” before anything is answered.** Found by hand, no test yet.
- **Poll message has a spelling mistake:** “Youve already submitted your answer.” Found by hand, no test yet.
- **My Profile shows the initials instead of a newly uploaded photo.** `Test_031.verifyProfilePhotoUploadAndRemove` fails on this.
- **My Badge > Add Manually does nothing on Submit**, even with a valid code. `Test_032.verifyAddManuallyRejectsEmptyAndUnknownCodes` fails on this.
- **A downloaded contact card can say "undefined undefined" as the name.** `Test_029.verifyContactCardHasTheName` fails on this.
- **Reactions have other names after choosing them**: Care, Haha and Wow become Smile, Funny and Surprise. `Test_026.verifyEveryReactionOnOwnPost` fails on this.

- **Staging: the Resource Center item "In url" opens nothing.** The PDF item opens, but its download button has no visible icon (0 x 0 pixels). `Test_029_Downloads.verifyResourceCenterDocumentsOpenAndDownload` fails on this.
- **Staging: searching "Dreamcast" also finds "Dreamland" (to be confirmed).** If the search is meant to find similar names, `Test_011_Search.verifySearchFindsExhibitor` should be changed. It fails only when it happens to pick that name.
- **Production only: Agenda opened from the side menu has no visible download button.** Its icon is not drawn (0 x 0 pixels), so nobody can see or click it (seen 23 Dec). Staging opens Agenda as its own page, where the button is visible.
- **A session that does not exist is shown with a made-up time.** `/session/99999999` opens "Session Details" with today's date and the current time instead of "not found". `Test_055_DirectPages.verifyUnknownSessionIsNotShownAsReal` fails on this.
- **The side menu never marks "Sessions" as active.** This happens on `/sessions` and on its sub-pages (`/sessions/ai`, `/sessions/my-bookings`, `/sessions/mine`); every other menu item is marked active on its own pages. `Test_036_NavigationShell.verifyEverySideMenuItemOpensItsPage` fails on this until it is fixed.
- **Edit Profile saves a website that is not a web address.** "not a web address" is saved as the website with no error, although the LinkedIn field refuses the same kind of value ("The linkedin must be a valid URL."). `Test_043_EditProfileNegative.verifyInvalidLinksAreRefused` fails on this. The test puts the original website back afterwards.
- **"Open to networking" off does not hide the user (to be confirmed).** With the switch off, the other test user still finds the user in Networking. If the switch is meant to do something else, `Test_049_OpenToNetworkingTwoUsers` should be changed. The test puts the switch back afterwards.
- **"Exhibitor Page" pays more than "only once".** Criteria says "Earn 10 Points by visiting Exhibitor Page only once", but test user 1's My Points shows 20 for it. `Test_050.verifyMyPointsNeverExceedTheRuleLimits` and `Test_051.verifyExhibitorVisitRewards` fail on this.
- **Chat-request rule: the sentence and the badge disagree.** "Earn 10 Points by accepting Chat Requests per request (upto 5)" shows **20** in its points badge, so users cannot tell whether it pays 10 or 20. `Test_050.verifyEachRuleShowsTheSamePointsAsItsSentence` fails on this.
- **A SQL-like speaker search shows a count with no list.** Searching `' OR '1'='1' --` on Speakers shows "Speakers (27)" above "No Data Found!". Nothing breaks, but the count and the list disagree. The suite logs it and does not fail on it.

## Not tested on purpose

- **A real password login, magic link or password reset.** The test users log in by OTP, and these would send emails or change a password. Wrong input is tested instead.
- **Pages that open blank in this event**: Venue Information and `navigation/pdf`. No menu links to them. Exhibitor Products and Services, `pages/contact-us`, `pages/md-message`, Favourites > Representatives and Ask A Question for the event did not finish loading in the check of 23 Dec, so whether this event uses them is to be confirmed.
- **Spaces-only post, comment or support message.** If the app accepted one, a blank message would really be published to other attendees or to the organisers. Empty input is tested instead, and spaces-only is tested for chat between the two test users.
- **Wrong input in the exhibitor Ask A Question and Feedback forms.** These forms are never submitted, by rule.
