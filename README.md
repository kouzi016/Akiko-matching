**日本語** | [English](README.en.md)

# 空きコマッチング

空きコマッチングは、広島大学の学生が自分の「空きコマ」を登録し、同じ時間に会える人、参加できる募集、近くの場所、チャットを一つの流れで使える iOS アプリです。募集投稿、空きコマ一致、マップ、オープンチャット、プロフィール、安全機能を SwiftUI と Firebase で実装しています。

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

## 対象ユーザー

- 広島大学の学生
- 空きコマに勉強、食事、雑談、遊びなどをしたい人
- 同じ授業の合間に話せる相手を探したい人
- キャンパス内外の場所を起点に募集したい人

## 主な機能

### 認証

- Firebase Authentication によるメールアドレス・パスワード認証
- 新規登録、ログイン、ログアウト
- メール認証完了後のみメイン機能を利用可能
- 通常登録では `@hiroshima-u.ac.jp` の広島大学メールを要求
- 発表・検証用に任意ドメインで作成できる「テスト用アカウント作成」ボタンあり
- メール認証メールの再送信
- パスワード変更
- メールアドレス変更確認メールの送信
- アカウント削除

### オンボーディング

初回ログイン後、次の初期設定を行います。

- ニックネーム
- プロフィール画像
- 学年
- キャンパス
- 学部・研究科
- MBTI
- 自己紹介
- 月曜から金曜までの 1〜5 限の空きコマ
- 通知設定

必須項目は、ニックネーム、学年、キャンパス、学部です。MBTI、自己紹介、画像、空きコマ、通知設定は任意または後から変更できます。

### 空きコマ登録

- 月曜から金曜まで、1〜5 限の空きコマを登録
- マイページからいつでも編集
- 登録した空きコマは、ホーム、探す、マップ、オープンチャットの絞り込みに利用
- 空きコマを削除すると、該当するオープンチャット参加状態もローカルから解除
- プロフィールで公開設定をオンにすると、公開用の空きコマとして Firestore に同期

### 募集投稿

募集は右下の `+` ボタン、または場所詳細の「ここで募集する」から作成できます。

- 勉強、遊び、食事、恋愛のジャンルを複数選択可能
- 日付指定、今日指定に対応
- 月曜から金曜の曜日と 1〜5 限を指定
- 複数時限の募集に対応
- 最大参加人数は 2〜10 人
- 説明文を入力
- 募集対象キャンパスを指定
- 場所名、緯度、経度を保存可能
- MapKit の場所検索から場所を選択可能
- ゲリラ投稿をオンにすると「今から1時間」の短時間募集として公開
- 自分の投稿は編集・削除可能
- 参加済みまたは自分の投稿は「チャットへ」から募集チャットを開ける

### ホーム

ホームは「今日、自分が空いている時間に合う募集」を見る画面です。

- 今日の曜日を自動判定
- 今日登録している空きコマをバナー表示
- 今日の自分の空きコマと一致する募集を表示
- 自分のキャンパスに合う募集を優先的に表示
- ジャンルフィルター
- ゲリラ募集は専用セクションで強調表示
- ホームタブ再タップで一覧トップへスクロール
- 土日や空きコマ未登録時は状態に応じた空表示

### 探す

探す画面では、募集をより広い条件で検索できます。

- 日付フィルター: 本日、日付指定、すべて
- 空きコマフィルター: 空きコマ一致、すべて
- キャンパスフィルター: 自分のキャンパス、各キャンパス、すべて
- ジャンルフィルター
- 絞り込み条件と件数をバナー表示
- オープンチャット参加シートへの導線
- 探すタブ再タップで一覧トップへスクロール

### マップ

MapKit を使い、募集と場所を地図上で扱います。

- 初期状態では「募集中」を選択し、位置情報付きの募集ピンを表示
- 募集ピンをタップすると募集カードを表示
- 募集カードからそのまま募集チャットへ参加
- 自分の空きコマに合う募集だけを表示するマップフィルター
- ジャンル別の募集ピン絞り込み
- キャンパスショートカット: 東広島、霞、東千田
- クイック検索: 募集中、キャンパス、カフェ、レストラン、公園
- 表示中の地図範囲で再検索する「この範囲で検索」
- 検索範囲が広すぎる場合は警告
- 現在地ボタン
- 場所詳細から Apple Map で開く
- 場所詳細から「ここで募集する」

### 学内施設検索

アプリ内に広島大学のキャンパス施設データを持っています。

- 東広島キャンパス、霞キャンパス、東千田キャンパスに対応
- 食堂、ショップ、図書館、体育館、学部棟、支援施設、ホールなどを表示
- 営業時間やメモがある施設は詳細で表示
- 学内略称検索に対応
- 例: `工食`、`理食`、`総食`、`教食`、`中図`、`西図`、`東図`、`ミライ`、`サタケ`、`学プラ`

### チャット

チャットは募集チャットとオープンチャットの 2 種類です。

- 募集に参加すると、募集ごとのイベントチャットに参加または作成
- 自分の空きコマごとにオープンチャットへ参加
- チャット一覧フィルター: すべて、空きコマ、募集
- 未読件数表示
- タブバーのチャットバッジに合計未読数を表示
- メッセージ送信
- 自分のメッセージの送信取り消し
- 日付セパレーター表示
- チャット通知のミュート
- チャットのピン留め
- チャットの非表示
- チャット退出
- 募集チャットでは募集詳細を表示可能
- 他ユーザーのアバターからプロフィール表示

### 通知

ローカル通知と UserNotifications を利用します。

- アプリ起動時に通知許可をリクエスト
- 新しい募集の通知
- 自分の今日の空きコマと合う募集の通知
- 今日空きコマがある状態でのゲリラ募集通知
- チャット新着メッセージ通知
- チャット通知のミュート
- 通知タップで対象チャットへ遷移
- 通知からクイックリプライ可能
- 重複通知を避けるため、募集 ID やメッセージ ID を通知 ID として利用
- 初回読み込みで古い募集に反応しないよう、作成から 60 秒以上経過した募集は新着通知対象外

### プロフィール

- プロフィール画像
- ニックネーム
- 学部・研究科
- 学年
- キャンパス
- MBTI
- 自己紹介
- 空きコマ公開設定
- 空きコマ数、空きコマチャット数、募集チャット数の統計表示
- 他ユーザーのプロフィール表示
- 他ユーザーの公開空きコマ表示
- プロフィール画像は端末ローカルに保存

### マイページ

- 自分のプロフィール確認・編集
- 自分の投稿一覧
- 投稿の編集・削除
- 空きコマ登録
- 設定画面への導線

### 設定

- アプリ設定
- ライト・ダークテーマ切り替え
- ゲリラ確定演出のオン・オフ
- 通知設定
- ブロックリスト管理
- デモデータ投入・削除
- ログアウト
- アカウント削除

### 安全機能

- ユーザーのブロック
- ブロック解除
- ブロックリスト表示
- ユーザー通報
- 通報理由入力
- 通報データを Firestore の `user_reports` に保存
- 自分がブロックした相手、自分をブロックしている相手の募集を一覧から除外
- ブロック解除時は確認アラートを表示
- 募集参加は Firestore トランザクションで満員チェックと重複参加チェックを実施

### デモデータ

設定画面から発表用デモデータを現在の Firestore に投入・削除できます。

- 固定 ID のデモプロフィール
- 複数キャンパスのデモ募集
- デモ用チャットスレッド
- デモ用チャット履歴
- 投入件数、削除件数、プロフィール投入の警告表示

## 画面構成

認証後のメイン画面は 5 タブです。

| タブ | 役割 |
| --- | --- |
| ホーム | 今日の空きコマに合う募集を表示 |
| 探す | 日付、空きコマ、キャンパス、ジャンルで募集検索 |
| マップ | 募集、キャンパス施設、周辺スポットを地図表示 |
| チャット | 募集チャット、空きコマオープンチャットを管理 |
| マイページ | プロフィール、自分の投稿、空きコマ、設定 |

起動時の遷移は次の通りです。

1. 未ログインなら認証画面
2. ログイン済みでメール未認証ならメール認証画面
3. メール認証済みでオンボーディング未完了なら初期設定画面
4. オンボーディング完了済みならメインタブ

## データモデル

### UserProfile

ユーザーのプロフィール情報です。

- `nickname`
- `department`
- `academicYear`
- `campus`
- `mbti`
- `bio`
- `profileImageFilename`
- `freePeriodsCount`
- `joinedChatsCount`
- `isFreePeriodsPublic`
- `publicFreePeriods`
- `notificationSettings`

### FreePeriod

ユーザーが空いている曜日・時限です。

- `weekday`: 月曜から金曜
- `period`: 1〜5 限

### MatchEvent

募集投稿です。

- `id`
- `hostId`
- `hostName`
- `hostDepartment`
- `hostProfileImageFilename`
- `hostMBTI`
- `hostCampus`
- `campus`
- `campuses`
- `weekday`
- `period`
- `periods`
- `genres`
- `description`
- `maxParticipants`
- `currentParticipants`
- `participantIDs`
- `isGuerrilla`
- `createdAt`
- `eventDate`
- `expireAt`
- `locationName`
- `latitude`
- `longitude`

### ChatThread

チャットスレッドです。

- `kind`: `group` または `eventGroup`
- `openChatSlot`
- `eventId`
- `participantIDs`
- `partnerMemberId`
- `partnerName`
- `partnerDepartment`
- `partnerProfileImageFilename`
- `subtitle`
- `messages`
- `createdAt`

### ChatMessage

チャットメッセージです。

- `id`
- `text`
- `senderId`
- `senderName`
- `sentAt`
- `isDeleted`

## Firestore コレクション

| コレクション | 用途 |
| --- | --- |
| `users` | ユーザープロフィール |
| `events` | 募集投稿 |
| `chat_threads` | チャットスレッドとメッセージ配列 |
| `user_blocks` | ブロック関係 |
| `user_reports` | ユーザー通報 |

## ローカル保存

UserDefaults で次の状態を保存します。

- プロフィール
- 空きコマ
- 投稿履歴のローカルキャッシュ
- チャットスレッドのローカルキャッシュ
- 非表示チャット ID
- ミュートチャット ID
- ピン留めチャット ID
- 参加済みオープンチャット枠
- オンボーディング完了フラグ
- 最終既読時刻
- ブロックしたユーザー ID
- アプリテーマ

プロフィール画像はローカルファイルとして端末内に保存します。そのため、現状ではプロフィール画像の端末間同期は対象外です。

## マッチング・表示仕様

### 募集一覧の基本ソート

`AppStore.allEvents` では次の流れで表示対象を作ります。

1. 自分がブロックしたユーザーの募集を除外
2. 自分をブロックしているユーザーの募集を除外
3. 期限切れ募集を除外
4. ゲリラ募集を通常募集より優先
5. 自分の MBTI と相性が高い投稿者の募集を優先
6. 作成日時が新しい募集を優先

### 空きコマ一致

- ホームは「今日の日付」と「今日の自分の空きコマ」に合う募集を表示
- 探すの空きコマ一致は、登録済みの全曜日・全時限を対象に判定
- マップの空きコマ一致も同じ考え方
- 複数時限の募集は、募集に含まれる全時限が自分の空きコマに含まれる場合に一致
- ゲリラ募集は空きコマ一致フィルターでも表示対象

### 日付と期限

- 通常募集はイベント日の 23:59:59 を期限に設定
- ゲリラ募集は投稿から 1 時間後を期限に設定
- `expireAt` を過ぎた募集はクライアント側で非表示
- 通常募集はイベント日が今日以降の場合のみ表示

### キャンパス

- ユーザーには所属キャンパスを設定
- 募集には対象キャンパスを保存
- 探す画面ではキャンパスフィルターで絞り込み
- マップではユーザーの所属キャンパス付近を初期表示

### MBTI 相性

MBTI はフィルターではなく並び替え要素です。`MBTI.isHighlyCompatible(with:)` に定義された相性表に一致する投稿者の募集が上位に表示されます。

## 募集参加仕様

- 募集参加時は `events` ドキュメントに対して Firestore トランザクションを実行
- `participantIDs` に自分が含まれている場合は重複参加しない
- `currentParticipants >= maxParticipants` の場合は参加不可
- 参加成功時に `currentParticipants` と `participantIDs` を更新
- 募集チャットがすでに存在する場合は参加者に追加
- 募集チャットが存在しない場合は新規作成

## チャット仕様

- Firestore の `chat_threads` を `participantIDs arrayContains uid` で購読
- メッセージは `messages` 配列に保存
- メッセージ送信は `FieldValue.arrayUnion`
- 送信取り消しはメッセージを削除せず `isDeleted = true` に更新
- チャット退出は `participantIDs` から自分の UID を削除
- オープンチャット退出時は参加済みスロットも更新
- チャット一覧はピン留めを上位、次に最新メッセージ順で表示

## UI・デザイン

- SwiftUI
- ニューモーフィック調の独自テーマ `NeumorphicTheme`
- ライト・ダークテーマ対応
- SF Symbols を中心にしたアイコン表現
- 募集カード、チャット行、設定行などをコンポーネント化
- ゲリラ募集検出時に `PachinkoFlashView` で確定演出

## 技術スタック

- Swift
- SwiftUI
- Observation
- MapKit
- CoreLocation
- PhotosUI
- UserNotifications
- Firebase Authentication
- Cloud Firestore
- FirebaseCore
- UserDefaults
- Swift Package Manager

## 動作環境

- iOS 17.0 以上
- Xcode 15.0 以上

## セットアップ

1. リポジトリをクローンします。

   ```bash
   git clone https://github.com/kouzi016/Akiko-matching.git
   ```

2. Xcode で `Akiko-matching.xcodeproj` を開きます。
3. Swift Package Manager の依存関係解決を待ちます。
4. Firebase プロジェクトを用意します。
5. `GoogleService-Info.plist` を `Akiko-matching/GoogleService-Info.plist` に配置します。キーを含むためリポジトリには含めていません。項目の形は `Akiko-matching/GoogleService-Info.example.plist` を参照してください。
6. Firebase Authentication でメール・パスワード認証を有効化します。
7. Cloud Firestore を有効化します。
8. iOS 17.0 以上のシミュレータまたは実機で実行します。

## Firebase で必要な機能

- Authentication
  - Email/Password
  - Email verification
- Cloud Firestore
  - `users`
  - `events`
  - `chat_threads`
  - `user_blocks`
  - `user_reports`

Firestore Rules はクライアント側のチェックだけに頼らず、ユーザー本人確認、投稿者権限、チャット参加者権限、通報作成権限を必ずサーバー側でも制御してください。

### Firestore セキュリティルール

`firestore.rules` に iOS 版・Android 版の両方が行う読み書きだけを許可するルールを用意しています。

- `users`: 閲覧はログインユーザー、書き込みは本人のみ
- `events`: 投稿・編集・削除は投稿者のみ。参加・退出は「自分を1人だけ追加/削除」かつ満員チェック付き
- `chat_threads`: 参加は自分の追加のみ。メッセージ送信・取り消し・退出は参加者のみ。関連チャット削除は募集の投稿者のみ
- `user_blocks`: ドキュメント ID `ブロックした人_ブロックされた人` で本人のみ作成・削除
- `user_reports`: 作成のみ（閲覧はコンソール / Admin SDK）
- デモデータ（`demoSeedId` 付きの固定 ID データ）は設定画面から投入・削除可能

ルールのテスト（Firebase Local Emulator 上で 40 ケース）:

```bash
npm install --prefix firestore-tests firebase-tools @firebase/rules-unit-testing firebase
npx --prefix firestore-tests firebase emulators:exec --only firestore --project akiko-matching-test "node firestore-tests/rules.test.mjs"
```

本番への反映:

```bash
npx firebase-tools login
npx firebase-tools deploy --only firestore:rules --project akiko-matching
```

## Android 版

`android/` に Kotlin + Jetpack Compose で実装した Android 版があります。iOS 版と同じ Firebase プロジェクト・同じ Firestore データ形式を使うため、iOS と Android の間で募集・チャットがそのままやり取りできます。

- 画面・機能は iOS 版と同じ（ニューモーフィックテーマ、iOS 風のナビゲーションバー・シート・アラート・メニュー・スイッチを再現）
- 地図は MapLibre + OpenFreeMap（無料・API キー不要）
- 場所検索は OpenStreetMap の Overpass API（カテゴリ・名前検索）と Nominatim（フォールバック）
- 通知はローカル通知（チャットは通知から返信可能）

### Android 版との違い（OS 上の制約）

- アイコン: SF Symbols は Android で使用できないため、形の近い Material Symbols を使用
- フォント: SF Pro の代わりに端末標準のフォント（日本語は Noto Sans CJK）
- 「Apple Mapで開く」→「マップアプリで開く」（端末の地図アプリを起動）
- お店の検索結果は OpenStreetMap のデータのため、Apple マップより件数が少ない場合があります
- 無料の検索サーバーが混雑している時は、検索に数秒〜10秒程度かかることがあります

### ビルド

必要なもの: Android Studio（同梱の JDK を使用）、Android SDK 35

1. Firebase コンソールで Android アプリ（パッケージ名 `koji.akiko_matching`）を追加し、`google-services.json` を `android/app/` に配置します。キーを含むためリポジトリには含めていません。項目の形は `android/app/google-services.example.json` を参照してください。
2. APK をビルドします。

   ```bash
   cd android && ./gradlew assembleRelease
   ```

   `android/app/build/outputs/apk/release/app-release.apk` をそのまま配布できます（受け取った人は「提供元不明のアプリ」のインストールを許可して開きます）。

- 署名鍵は `android/release.jks` と `android/keystore.properties`（Git 管理外）です。アップデートを配る時は同じ鍵で署名する必要があるため、安全な場所にバックアップしてください。
- `./gradlew installDebug -PuseEmulator=true` で Firebase Local Emulator（`adb reverse tcp:9099 tcp:9099` / `tcp:8080 tcp:8080`）に接続するビルドになります（動作確認用）。

## 主なファイル構成

```text
Akiko-matching/
  Akiko_matchingApp.swift
  ContentView.swift
  Models/
    MatchModels.swift
    CampusFacility.swift
  Services/
    AppStore.swift
    FirestoreManager.swift
    ChatManager.swift
    UserService.swift
    ProfileImageStore.swift
    DemoDataSeeder.swift
  Views/
    Auth/
    Onboarding/
    Home/
    Recruiting/
    Create/
    Map/
    Chat/
    MyPage/
    Profile/
    Components/
  Theme/
    NeumorphicTheme.swift
```

## 現状の注意点

- プロフィール画像はローカル保存のため、別端末には同期されません。
- メッセージを `chat_threads` の配列に持っているため、大規模運用ではサブコレクション化を検討してください。
- Firestore の期限切れ募集はクライアント側で非表示にしています。必要に応じて Cloud Functions や TTL で削除してください。
- デモデータ投入機能は現在接続中の Firestore に直接データを作成します。本番環境で使う場合は注意してください。
- アカウント削除は Firebase Auth ユーザーを削除し、ローカルデータをリセットします。Firestore 上の関連データ削除は Rules や管理処理で補う必要があります。

## 今後の拡張候補

- プロフィール画像の Firebase Storage 同期
- Firestore Rules の整備
- チャットメッセージのサブコレクション化
- 募集参加者一覧の表示
- プッシュ通知への移行
- 通報後の管理画面
- 大学メール以外の検証フロー整理
- 募集期限切れデータの自動削除
