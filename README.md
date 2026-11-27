**日本語** | [English](README.en.md)

# 空きコマッチング

空きコマッチングは、広島大学の学生が自分の「空きコマ」を登録し、同じ時間に会える人、参加できる募集、近くの場所、チャットを一つの流れで使える iOS アプリです。SwiftUI と Firebase で実装しており、Android 版（Kotlin + Jetpack Compose）もあります。

> [!NOTE]
> 本アプリは学生が開発した**非公式アプリ**であり、広島大学とは関係ありません。広島大学による公式の提供・承認・監修を受けたものではありません。
>
> This is an **unofficial** student project and is not affiliated with, endorsed by, or supported by Hiroshima University.

## スクリーンショット

| ホーム | 探す | マップ（募集） | マップ（キャンパス） |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/home.jpg" width="200" alt="ホーム"> | <img src="docs/screenshots/search.jpg" width="200" alt="探す"> | <img src="docs/screenshots/map-recruiting.jpg" width="200" alt="マップ（募集）"> | <img src="docs/screenshots/map-campus.jpg" width="200" alt="マップ（キャンパス）"> |

| チャット | マイページ（空きコマ登録） | プロフィール |
|:---:|:---:|:---:|
| <img src="docs/screenshots/chat.jpg" width="200" alt="チャット"> | <img src="docs/screenshots/mypage.jpg" width="200" alt="マイページ"> | <img src="docs/screenshots/profile.jpg" width="200" alt="プロフィール"> |

## 開発の背景

授業の合間の空きコマを、一人で過ごしている学生は少なくありません。また、広島大学は学生の7割ほどが広島県外の出身で、入学したばかりの頃は友達が少ない人も多くいます。そこで、空きコマを「同じ時間に空いている人と会うきっかけ」に変えるためにこのアプリを作りました。

## 開発体制

- ゼミでのチーム開発（4人）
- 開発期間: 2026年5月〜11月
- 担当: 主な機能の設計、デバッグ、生成 AI を活用した実装（バイブコーディング）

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

## 開発面の特徴

- **iOS と Android の両対応**: iOS 版（SwiftUI）に加えて Android 版（Kotlin + Jetpack Compose）も実装。同じ Firebase プロジェクトとデータ形式を使うため、OS をまたいで募集やチャットができます。
- **セキュリティルールとテスト**: Firestore のセキュリティルールで、本人・投稿者・チャット参加者だけが必要な操作をできるように制限し、Firebase Local Emulator 上の 40 ケースのテストで確認しています。

## 技術スタック

- Swift / SwiftUI / MapKit / CoreLocation / UserNotifications（iOS 版）
- Kotlin / Jetpack Compose / MapLibre / OpenStreetMap（Android 版）
- Firebase Authentication / Cloud Firestore

動作環境: iOS 17.0 以上、Android 8.0 以上

## 動かすには

Firebase の設定ファイル（`GoogleService-Info.plist` / `google-services.json`）はキーを含むため、リポジトリには含めていません。自分の Firebase プロジェクトで動かす手順は [docs/SETUP.md](docs/SETUP.md) を参照してください。

## 今後の課題

- プロフィール画像の端末間同期（現在は端末内にのみ保存）
- チャットメッセージのサブコレクション化
- 期限切れ募集の自動削除
- プッシュ通知への移行
