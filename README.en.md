[日本語](README.md) | **English**

# Akiko Matching (空きコマッチング)

Akiko Matching is an iOS app for Hiroshima University students that turns free periods ("akikoma": gaps between classes) into chances to meet people. Students register their free periods, then find others who are free at the same time, join or post meetups, pick places on a map, and chat, all in one flow. It is built with SwiftUI and Firebase, and an Android version (Kotlin + Jetpack Compose) is included.

> [!NOTE]
> This is an **unofficial** student project and is not affiliated with, endorsed by, or supported by Hiroshima University.

## Screenshots

| Home | Search | Map (meetups) | Map (campus) |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/home.jpg" width="200" alt="Home"> | <img src="docs/screenshots/search.jpg" width="200" alt="Search"> | <img src="docs/screenshots/map-recruiting.jpg" width="200" alt="Map with meetup pins"> | <img src="docs/screenshots/map-campus.jpg" width="200" alt="Map with campus facilities"> |

| Chat | My Page (free periods) | Profile |
|:---:|:---:|:---:|
| <img src="docs/screenshots/chat.jpg" width="200" alt="Chat"> | <img src="docs/screenshots/mypage.jpg" width="200" alt="My Page"> | <img src="docs/screenshots/profile.jpg" width="200" alt="Profile"> |

The UI is in Japanese.

## Why

- Make free periods a chance to meet people instead of dead time.
- Make it easy to find students on the same campus, free at the same day and period, who want to do the same thing.
- Keep everything from posting a meetup to chatting and finding the place inside one app.
- Offer a map that knows Hiroshima University's campus facilities and the nicknames students use for them.

## Features

- **Free periods**: Register when you are free (Mon–Fri, periods 1–5). They drive the filters on Home, Search, and Map, and you can show them on your profile.
- **Meetups**: Post a meetup with genre (study, play, food, dating), date and period, group size, and place. **Guerrilla** posts are open for the next hour only.
- **Home**: Shows meetups that fit today's free periods.
- **Search**: Find meetups by date, free-period match, campus, and genre.
- **Map**: See meetups as pins and join from the map. Includes facility data for the Higashi-Hiroshima, Kasumi, and Higashi-Senda campuses, searchable by student nicknames such as `工食`, `中図`, or `ミライ`.
- **Chat**: A chat for each meetup, plus open group chats for people who share a free period.
- **Notifications**: Get notified about meetups that fit your free periods and about new messages.
- **Safety**: Block and report users. Sign-up requires a Hiroshima University email address (`@hiroshima-u.ac.jp`).
- **MBTI match**: Meetups from hosts with a compatible MBTI type are shown first.

## Tech stack

- Swift / SwiftUI
- MapKit / CoreLocation
- UserNotifications
- Firebase Authentication / Cloud Firestore
- Swift Package Manager

Requires iOS 17.0+ and Xcode 15.0+.

## Setup

1. Clone the repository.

   ```bash
   git clone https://github.com/kouzi016/Akiko-matching.git
   ```

2. Open `Akiko-matching.xcodeproj` in Xcode and wait for Swift Package Manager to resolve dependencies.
3. Select your own development team under Signing & Capabilities.
4. Create a Firebase project and add an iOS app.
5. Put your `GoogleService-Info.plist` at `Akiko-matching/GoogleService-Info.plist`. It is not included in this repository because it contains API keys; see `Akiko-matching/GoogleService-Info.example.plist` for its shape.
6. Enable Email/Password sign-in in Firebase Authentication, and enable Cloud Firestore.
7. Run on a simulator or device with iOS 17.0 or later.

## Firestore security rules

`firestore.rules` allows only the reads and writes the iOS and Android apps actually perform. Run the rule tests (40 cases on the Firebase Local Emulator):

```bash
npm install --prefix firestore-tests firebase-tools @firebase/rules-unit-testing firebase
npx --prefix firestore-tests firebase emulators:exec --only firestore --project akiko-matching-test "node firestore-tests/rules.test.mjs"
```

## Android version

`android/` contains an Android version built with Kotlin and Jetpack Compose. It uses the same Firebase project and data format, so meetups and chats work across iOS and Android. Maps use MapLibre with OpenFreeMap, and place search uses OpenStreetMap.

You need Android Studio and Android SDK 35. Add an Android app with package name `koji.akiko_matching` in the Firebase console, put `google-services.json` in `android/app/` (see `android/app/google-services.example.json`), then run:

```bash
cd android && ./gradlew assembleRelease
```

## Future work

- Sync profile images across devices (currently stored on the device only)
- Move chat messages into a subcollection
- Delete expired meetups automatically
- Switch to push notifications
