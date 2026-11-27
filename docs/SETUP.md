**日本語** | [English](SETUP.en.md)

# セットアップ

自分の Firebase プロジェクトで空きコマッチングを動かす手順です。

## iOS 版

必要なもの: Xcode 15.0 以上、iOS 17.0 以上のシミュレータまたは実機

1. リポジトリをクローンします。

   ```bash
   git clone https://github.com/kouzi016/Akiko-matching.git
   ```

2. Xcode で `Akiko-matching.xcodeproj` を開き、Swift Package Manager の依存関係解決を待ちます。
3. Signing & Capabilities で自分の開発チームを選びます。
4. Firebase プロジェクトを用意し、iOS アプリを追加します。
5. `GoogleService-Info.plist` を `Akiko-matching/GoogleService-Info.plist` に配置します。項目の形は `Akiko-matching/GoogleService-Info.example.plist` を参照してください。
6. Firebase Authentication でメール・パスワード認証を、あわせて Cloud Firestore を有効化します。
7. 実行します。

## Android 版

必要なもの: Android Studio、Android SDK 35

1. Firebase コンソールで Android アプリ（パッケージ名 `koji.akiko_matching`）を追加します。
2. `google-services.json` を `android/app/` に配置します。項目の形は `android/app/google-services.example.json` を参照してください。
3. ビルドします。

   ```bash
   cd android && ./gradlew assembleRelease
   ```

## Firestore セキュリティルール

ルールのテスト（Firebase Local Emulator 上で 40 ケース）:

```bash
npm install --prefix firestore-tests firebase-tools @firebase/rules-unit-testing firebase
npx --prefix firestore-tests firebase emulators:exec --only firestore --project akiko-matching-test "node firestore-tests/rules.test.mjs"
```

自分のプロジェクトへの反映:

```bash
npx firebase-tools deploy --only firestore:rules --project <your-project-id>
```
