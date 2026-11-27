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

## Background

Many students spend their free periods between classes alone. At Hiroshima University, about 70% of students come from outside Hiroshima Prefecture, so many of them have few friends when they first arrive. This app was built to turn free periods into a chance to meet people who are free at the same time.

## Team and role

- Team project in a university seminar (4 members)
- Development period: May to July 2026 (about 2 months)
- My role: designing the main features, debugging, and AI-assisted implementation ("vibe coding")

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

## Engineering highlights

- **iOS and Android**: Besides the iOS app (SwiftUI), there is an Android app (Kotlin + Jetpack Compose). Both use the same Firebase project and data format, so meetups and chats work across platforms.
- **No overbooking or double joins**: Joining a meetup runs in a Firestore transaction, so simultaneous joins can't exceed the group size or add the same person twice.
- **Multi-period matching**: A meetup that spans several periods (e.g. 2nd–3rd) matches only if every one of those periods is in your free periods.
- **No duplicate notifications**: Notifications use the meetup or message ID as their identifier, so reloading data never delivers the same notification twice.
- **Campus search by student nicknames**: A hand-built dataset of 49 facilities across 3 Hiroshima University campuses (with opening hours) can be searched by the nicknames students actually use, such as `工食`, `中図`, or `ミライ`.
- **Security rules with tests**: Firestore security rules limit each operation to the right user (the owner, the host, or chat participants), verified by 40 test cases on the Firebase Local Emulator.

## Tech stack

- Swift / SwiftUI / MapKit / CoreLocation / UserNotifications (iOS)
- Kotlin / Jetpack Compose / MapLibre / OpenStreetMap (Android)
- Firebase Authentication / Cloud Firestore

Requires iOS 17.0+ or Android 8.0+.

## Running it yourself

The Firebase config files (`GoogleService-Info.plist` / `google-services.json`) are not included because they contain API keys. See [docs/SETUP.en.md](docs/SETUP.en.md) to run the app with your own Firebase project.

## Future work

- Sync profile images across devices (currently stored on the device only)
- Move chat messages into a subcollection
- Delete expired meetups automatically
- Switch to push notifications
