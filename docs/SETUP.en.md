[日本語](SETUP.md) | **English**

# Setup

How to run Akiko Matching with your own Firebase project.

## iOS

You need Xcode 15.0+ and a simulator or device running iOS 17.0+.

1. Clone the repository.

   ```bash
   git clone https://github.com/kouzi016/Akiko-matching.git
   ```

2. Open `Akiko-matching.xcodeproj` in Xcode and wait for Swift Package Manager to resolve dependencies.
3. Select your own development team under Signing & Capabilities.
4. Create a Firebase project and add an iOS app.
5. Put your `GoogleService-Info.plist` at `Akiko-matching/GoogleService-Info.plist`. See `Akiko-matching/GoogleService-Info.example.plist` for its shape.
6. Enable Email/Password sign-in in Firebase Authentication, and enable Cloud Firestore.
7. Run the app.

## Android

You need Android Studio and Android SDK 35.

1. Add an Android app with package name `koji.akiko_matching` in the Firebase console.
2. Put `google-services.json` in `android/app/`. See `android/app/google-services.example.json` for its shape.
3. Build.

   ```bash
   cd android && ./gradlew assembleRelease
   ```

## Firestore security rules

Run the rule tests (40 cases on the Firebase Local Emulator):

```bash
npm install --prefix firestore-tests firebase-tools @firebase/rules-unit-testing firebase
npx --prefix firestore-tests firebase emulators:exec --only firestore --project akiko-matching-test "node firestore-tests/rules.test.mjs"
```

Deploy the rules to your own project:

```bash
npx firebase-tools deploy --only firestore:rules --project <your-project-id>
```
