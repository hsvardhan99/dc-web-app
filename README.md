# Event App Test Automation

Automated end-to-end tests for the Dreamcast event app (staging: `https://staging-eventapp.dreamcast.in/eapp`).
The tests are written in Java 25 with Selenium 4.35 and TestNG 7.11, and use the Page Object Model.
There are 232 tests in 16 modules, run in the order a user moves through the app.
[COVERAGE.md](COVERAGE.md) maps every module, sub-module and sub-sub-module of the app to the tests that check it, positive and negative.

## Test flow

`testng.xml` runs one block per module, in this order:

| # | Module | Tests | Covers |
|---|--------|------:|--------|
| 01 | Login and Access | 24 | OTP login, wrong email and OTP, password login, magic link, forgot and reset password, guest access, log out, same user on several devices and browsers |
| 02 | Home and Navigation | 33 | Side menu, header icons, banner slides, shortcuts and tiles, Home sections and links, every module opens, global search, scrolling, empty states, layout on desktop, tablet and phone, Gallery, Certificate, deep links |
| 03 | My Profile and Settings | 15 | Edit profile, photo upload, profile sections and links, settings, privacy, timezone, profile shortcuts |
| 04 | Agenda and Sessions | 18 | Agenda, session days and tabs, details panel (Ask A Question, Feedback, Polls, calendar), Watch, bookmark, search, calendar |
| 05 | Speakers, Exhibitors and Partners | 20 | Featured rows, search, filters, profiles, load more, exhibitor pages, videos, briefcase, partners |
| 06 | Networking and AI Matches | 29 | Find attendees, sort, randomize, reset, notes and category filters, shortcuts, profile panel, AI matches, block, privacy, favourites |
| 07 | Chats | 7 | Message and reply, Active Chats, Request Received, Requested |
| 08 | Meetings | 7 | Schedule, accept, decline, cancel, every meeting list and filter |
| 09 | Event Wall | 11 | Posts, photos, reactions, comments, read more, share, report |
| 10 | Notifications | 5 | Tabs and filter, mark all as read, chat badge, reaction alerts |
| 11 | Favourites | 5 | Add and remove, favourite tabs, upcoming label |
| 12 | My Badge and Contacts | 4 | QR code, scan tabs, add manually, contact filters |
| 13 | Travel Desk | 4 | Travel tabs, travel documents, travel form and ticket upload |
| 14 | Leaderboard | 30 | Tabs, every criteria rule and limit, My Points and totals, ranking, and earning points for real: posts, likes, comments, bookmarks, exhibitor visits, profile, meetings, chat |
| 15 | Event Info and Help | 14 | Helpdesk, FAQs, Infodesk, nearby attractions, floor plan, photobooth, feedback |
| 16 | Downloads | 6 | Resource Center, agenda PDF, tickets, contacts CSV, contact card, add to calendar |

## Project structure

```
src/test/java/com/
├── Base/          Base (one browser) and TwoUserBase (two browsers, two users)
├── Page/          Page objects, one per screen; App_Page holds shared helpers
├── Utils/         Config, waits, downloads, test files, reports, failure recording
├── Listeners/     TestNG listener and retry
└── Test/          Tests, one folder per module
    ├── login/          ├── chats/          ├── eventinfo/
    ├── home/           ├── meetings/       ├── downloads/
    ├── profile/        ├── eventwall/      ├── leaderboard/
    ├── agenda/         ├── notifications/  └── crossmodule/  tests that check
    ├── directories/    ├── favourites/                       several modules;
    └── networking/                                           testng.xml places
                                                              each method under
                                                              its module
src/test/config.properties             URL, test users, headless switch
testng.xml                             the module-by-module flow
COVERAGE.md                            every part of the app and the test that checks it
run-test.sh                            runs the suite without Eclipse or Maven
```

## Running the tests

You need JDK 25 installed. `run-test.sh` finds it automatically.

```
bash run-test.sh                      # every module, in flow order
bash run-test.sh "07 Chats"           # one module
bash run-test.sh Test_003_Speakers    # one test class
bash run-test.sh list                 # list modules and classes
HEADLESS=true bash run-test.sh        # without opening browser windows
```

You can also switch headless mode on or off in `config.properties`, by removing or adding the `#` in front of `headless=true`.

Each browser opens at its final size and place: full screen for one user, side by side for two users, a narrow window for a phone. Tests must not move or resize a window later, because that makes the page jump on the screen.

Reports are written to `test-output/`. `ExtentReport_<date>.html` shows each module with its tests, and failed tests come with a screenshot and a GIF of the last steps (`test-output/failures/`).

## Test users and safety rules

The tests run against the staging event, not production, with two test attendees: user 1 and user 2, set in `config.properties`.

- The app allows one session per user: a fresh login signs the user out of every other browser (`Test_053_MultiDeviceLogin` checks this). Don't run two suites at the same time; they sign each other out and change each other's leaderboard points.
- The OTP can be requested about once every 30 seconds per email.
- If the app refuses an OTP, that user is not tried again in the same run, so a wrong OTP cannot lock the account.
- Event Wall posts start with `[Automation test]`, and the test deletes them afterwards.
- Chats, meetings, blocking and favourites happen only between the two test users. The tests undo their changes.
- Uploads are removed afterwards.
- Feedback, Report and Ask A Question forms are opened but never submitted.
- Leaderboard tests undo what they earn (unlike, delete, remove bookmark or photo). Exhibitor visits cannot be undone, so only the first 5 exhibitors are visited.
