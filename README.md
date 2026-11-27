**日本語** | [English](README.en.md)

# 空きコマッチング

空きコマッチングは、広島大学の学生が自分の「空きコマ」を登録し、同じ時間に会える人、参加できる募集、近くの場所、チャットを一つの流れで使える iOS アプリです。SwiftUI と Firebase で実装しており、Android 版（Kotlin + Jetpack Compose）もあります。

> [!NOTE]
> 本アプリは学生が個人で開発した**非公式アプリ**であり、広島大学とは関係ありません。広島大学による公式の提供・承認・監修を受けたものではありません。
>
> This is an **unofficial** student project and is not affiliated with, endorsed by, or supported by Hiroshima University.

## スクリーンショット

| ホーム | 探す | マップ（募集） | マップ（キャンパス） |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/home.jpg" width="200" alt="ホーム"> | <img src="docs/screenshots/search.jpg" width="200" alt="探す"> | <img src="docs/screenshots/map-recruiting.jpg" width="200" alt="マップ（募集）"> | <img src="docs/screenshots/map-campus.jpg" width="200" alt="マップ（キャンパス）"> |

| チャット | マイページ（空きコマ登録） | プロフィール |
|:---:|:---:|:---:|
| <img src="docs/screenshots/chat.jpg" width="200" alt="チャット"> | <img src="docs/screenshots/mypage.jpg" width="200" alt="マイページ"> | <img src="docs/screenshots/profile.jpg" width="200" alt="プロフィール"> |

## アプリの目的

- 空きコマを「何もない時間」ではなく、人と会うきっかけにする。
- 同じキャンパス、同じ曜日・時限、同じ目的の学生を見つけやすくする。
- 募集からチャット、場所確認までをアプリ内で完結させる。
- 広島大学のキャンパス施設や学内略称を扱える、大学生活に寄せたマップ体験を提供する。

## 主な機能

- **空きコマ登録**: 月〜金の 1〜5 限から空いている時間を登録。ホーム・探す・マップの絞り込みに使われ、プロフィールで公開することもできます。
- **募集投稿**: 勉強・遊び・食事・恋愛のジャンル、日時、人数、場所を指定して募集。「今から1時間」だけの**ゲリラ募集**もできます。
- **ホーム**: 今日の自分の空きコマに合う募集を表示します。
- **探す**: 日付・空きコマ・キャンパス・ジャンルで募集を検索できます。
- **マップ**: 募集を地図上のピンで表示し、そのまま参加できます。広島大学の東広島・霞・東千田キャンパスの施設データを持っており、`工食`・`中図`・`ミライ` などの学内略称でも検索できます。
- **チャット**: 募集ごとのチャットと、同じ空きコマの人が集まるオープンチャットがあります。
- **通知**: 自分の空きコマに合う募集や、新着メッセージを通知します。
- **安全機能**: ブロック・通報に対応。広島大学のメールアドレス（`@hiroshima-u.ac.jp`）による認証が必要です。
- **MBTI 相性**: 自分と相性のよい MBTI の人の募集が上に表示されます。

## 技術スタック

- Swift / SwiftUI
- MapKit / CoreLocation
- UserNotifications
- Firebase Authentication / Cloud Firestore
- Swift Package Manager

動作環境: iOS 17.0 以上、Xcode 15.0 以上

## セットアップ

1. リポジトリをクローンします。

   ```bash
   git clone https://github.com/kouzi016/Akiko-matching.git
   ```

2. Xcode で `Akiko-matching.xcodeproj` を開き、Swift Package Manager の依存関係解決を待ちます。
3. Signing & Capabilities で自分の開発チームを選びます。
4. Firebase プロジェクトを用意し、iOS アプリを追加します。
5. `GoogleService-Info.plist` を `Akiko-matching/GoogleService-Info.plist` に配置します。キーを含むためリポジトリには含めていません。項目の形は `Akiko-matching/GoogleService-Info.example.plist` を参照してください。
6. Firebase Authentication でメール・パスワード認証を、あわせて Cloud Firestore を有効化します。
7. iOS 17.0 以上のシミュレータまたは実機で実行します。

## Firestore セキュリティルール

`firestore.rules` に、iOS 版・Android 版が行う読み書きだけを許可するルールを用意しています。ルールのテスト（Firebase Local Emulator 上で 40 ケース）:

```bash
npm install --prefix firestore-tests firebase-tools @firebase/rules-unit-testing firebase
npx --prefix firestore-tests firebase emulators:exec --only firestore --project akiko-matching-test "node firestore-tests/rules.test.mjs"
```

## Android 版

`android/` に Kotlin + Jetpack Compose で実装した Android 版があります。iOS 版と同じ Firebase プロジェクト・データ形式を使うため、iOS と Android の間で募集やチャットをそのままやり取りできます。地図は MapLibre + OpenFreeMap、場所検索は OpenStreetMap を使っています。

ビルドには Android Studio と Android SDK 35 が必要です。Firebase コンソールで Android アプリ（パッケージ名 `koji.akiko_matching`）を追加し、`google-services.json` を `android/app/` に配置してから（項目の形は `android/app/google-services.example.json` を参照）、次を実行します。

```bash
cd android && ./gradlew assembleRelease
```

## 今後の課題

- プロフィール画像の端末間同期（現在は端末内にのみ保存）
- チャットメッセージのサブコレクション化
- 期限切れ募集の自動削除
- プッシュ通知への移行
