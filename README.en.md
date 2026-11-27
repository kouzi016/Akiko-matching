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

### Accounts
- Email and password sign-up with Firebase Authentication
- Main features unlock only after email verification
- Regular sign-up requires a `@hiroshima-u.ac.jp` university address; a separate test-account button allows any domain for demos
- Password change, email change, and account deletion

### Onboarding
Nickname, profile image, year, campus, faculty, MBTI, bio, free periods (Mon–Fri, periods 1–5), and notification settings. Only nickname, year, campus, and faculty are required.

### Free periods
- Register free periods for Monday to Friday, periods 1–5, and edit them any time from My Page
- Used to filter Home, Search, Map, and open chats
- Optionally published on your profile so others can see when you are free

### Meetup posts
- Genres: study, play, food, dating (multiple allowed)
- Specific date or today, one or more periods, 2–10 participants, description, target campus
- Location picked from MapKit search and saved with coordinates
- "Guerrilla" posts: short meetups open for the next hour only
- Edit or delete your own posts; jump from a post to its chat

### Home
Shows meetups that match **today's** free periods, prioritizing your campus. Guerrilla posts get their own highlighted section.

### Search
Broader search by date (today / specific date / all), free-period match, campus, and genre, plus a shortcut to join open chats.

### Map
- Meetup pins; tap a pin to see the meetup and join its chat
- Filter by your free periods and by genre
- Campus shortcuts: Higashi-Hiroshima, Kasumi, Higashi-Senda
- Quick searches: meetups, campus, cafés, restaurants, parks; "search this area"
- Built-in data for Hiroshima University facilities (cafeterias, shops, libraries, gyms, faculty buildings, halls) including opening hours, searchable by student nicknames such as `工食`, `中図`, `ミライ`, or `学プラ`
- Start a meetup from any place ("post here")

### Chat
- A chat per meetup, plus open group chats per free period
- Unread counts and a tab badge, unsend own messages, mute, pin, hide, and leave chats
- Open other users' profiles from their avatars

### Notifications
Local notifications for new meetups, meetups matching today's free periods, guerrilla posts, and new messages. Tapping opens the chat, and you can reply straight from the notification.

### Safety
- Block, unblock, and report users (reports go to Firestore `user_reports`)
- Posts from users you blocked, or who blocked you, are hidden
- Joining a meetup runs in a Firestore transaction that checks capacity and duplicate joins

### Other
- Light and dark themes with a custom neumorphic design (`NeumorphicTheme`)
- Demo data that can be seeded into and removed from Firestore from Settings, for presentations

## Matching rules (summary)

- Meetup lists hide blocked users and expired posts, then put guerrilla posts first, then hosts with a highly compatible MBTI, then newest first
- A multi-period meetup matches only if **all** its periods are within your free periods
- Regular posts expire at 23:59:59 on the event day; guerrilla posts expire one hour after posting

## Tech stack

Swift, SwiftUI, Observation, MapKit, CoreLocation, PhotosUI, UserNotifications, Firebase Authentication, Cloud Firestore, Swift Package Manager.

Requires iOS 17.0+ and Xcode 15.0+.

## Setup (iOS)

1. Clone the repository.

   ```bash
   git clone https://github.com/kouzi016/Akiko-matching.git
   ```

2. Open `Akiko-matching.xcodeproj` in Xcode and wait for Swift Package Manager to resolve dependencies.
3. Select your own development team under Signing & Capabilities.
4. Create a Firebase project and add an iOS app.
5. Put your `GoogleService-Info.plist` at `Akiko-matching/GoogleService-Info.plist`. It is not included in this repository because it contains API keys; see `Akiko-matching/GoogleService-Info.example.plist` for its shape.
6. Enable Email/Password sign-in (with email verification) in Firebase Authentication, and enable Cloud Firestore.
7. Run on a simulator or device with iOS 17.0 or later.

## Firestore

| Collection | Purpose |
| --- | --- |
| `users` | User profiles |
| `events` | Meetup posts |
| `chat_threads` | Chat threads and their messages |
| `user_blocks` | Block relationships |
| `user_reports` | User reports |

`firestore.rules` allows only the reads and writes the iOS and Android apps actually perform:

- `users`: readable by signed-in users, writable only by the owner
- `events`: only the host can create, edit, or delete; joining or leaving may only add or remove yourself, with a capacity check
- `chat_threads`: you can only add yourself; only participants can send, unsend, or leave
- `user_blocks` and `user_reports`: created only by the user themselves; reports are not readable from the app

Run the rule tests (40 cases on the Firebase Local Emulator):

```bash
npm install --prefix firestore-tests firebase-tools @firebase/rules-unit-testing firebase
npx --prefix firestore-tests firebase emulators:exec --only firestore --project akiko-matching-test "node firestore-tests/rules.test.mjs"
```

Deploy the rules to your own project:

```bash
npx firebase-tools deploy --only firestore:rules --project <your-project-id>
```

## Android version

`android/` contains an Android version built with Kotlin and Jetpack Compose. It uses the same Firebase project and Firestore data format, so meetups and chats work across iOS and Android.

- Same screens and features as iOS, with iOS-style navigation, sheets, alerts, and switches recreated
- Maps use MapLibre with OpenFreeMap (free, no API key); place search uses OpenStreetMap's Overpass API with Nominatim as a fallback
- Material Symbols stand in for SF Symbols, and the system font replaces SF Pro

To build, you need Android Studio (with its bundled JDK) and Android SDK 35:

1. Add an Android app with package name `koji.akiko_matching` in the Firebase console and put `google-services.json` in `android/app/` (see `android/app/google-services.example.json`).
2. Build the APK.

   ```bash
   cd android && ./gradlew assembleRelease
   ```

A release build needs your own signing key in `android/keystore.properties` (not tracked by Git). `./gradlew installDebug -PuseEmulator=true` builds against the Firebase Local Emulator.

## Project structure

```text
Akiko-matching/
  Akiko_matchingApp.swift
  ContentView.swift
  Models/      MatchModels.swift, CampusFacility.swift
  Services/    AppStore, FirestoreManager, ChatManager, UserService, ProfileImageStore, DemoDataSeeder
  Views/       Auth, Onboarding, Home, Recruiting, Create, Map, Chat, MyPage, Profile, Components
  Theme/       NeumorphicTheme.swift
android/       Android version
firestore.rules, firestore-tests/
```

## Known limitations

- Profile images are stored on the device only and are not synced between devices.
- Messages are stored as an array inside each `chat_threads` document; a subcollection would scale better.
- Expired meetups are hidden on the client but not deleted; Cloud Functions or TTL policies could clean them up.
- Seeding demo data writes directly to whichever Firestore project the app is connected to.
- Deleting an account removes the Firebase Auth user and local data, but not related Firestore data.
