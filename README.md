# Kotonowa（ことのわ）

家族や仲間と予定・タスクを共有し、そのまま話し合える、Android ネイティブのスケジュール・タスク管理アプリ。

> **名前の由来**
> 「こと」＝ Kotlin の語感と日本語の「事」（予定・タスク）の掛詞。
> 「輪」は共有機能で人と人がつながる様子を表しています。

---

## コンセプト

TimeTree のような複数人でのカレンダー共有を目標に、**認証・認可（ロールベースの権限管理）** と **通知** の2点を軸に設計しています。単なる CRUD アプリではなく、「誰が・どのカレンダーに対して・何をできるか」をサーバー側のセキュリティルールで宣言的に制御することを主眼に置いています。

## 主な機能

### 認証
- メール/パスワードによるサインアップ・ログイン
- Google アカウントでのログイン
- パスワードリセット（メール送信）

### 認可
共有カレンダー単位で **オーナー / 編集者 / 閲覧者** の3ロールを管理。
Firestore セキュリティルール（[`firestore.rules`](firestore.rules)）から `calendars/{id}/members/{uid}` を参照してロールを判定し、サーバー側で操作を制御します。

| 操作 | オーナー | 編集者 | 閲覧者 |
|---|:-:|:-:|:-:|
| 予定・タスクを見る | ✅ | ✅ | ✅ |
| 予定・タスクの作成・編集・削除・完了チェック（他メンバーの分も含む） | ✅ | ✅ | ❌ |
| メンバーの招待・ロール変更・外す | ✅ | ❌ | ❌ |
| グループトークで話す・自分の発言を消す | ✅ | ✅ | ✅ |
| 予定・タスクを自分の書き込めるカレンダーにも入れる（つながった予定） | ✅ | ✅ | ✅ |

- **最後の砦はルール**：アプリを経由しない直接の書き込みもサーバー側で拒否する（`PERMISSION_DENIED`）
- **画面も同じ基準で出し分け**：ViewModel が名簿を購読して `canEdit` を求め、閲覧者には「＋」「編集」「削除」を出さず、完了チェックを無効化する。オーナーがロールを変えると相手の画面もその場で切り替わる
- 招待の承認は `getAfter` で「招待状を承認済みにする書き込みと同時」であることを確かめ、招待状に書かれたロールのとおりにしか名簿へ入れない

### スケジュール・タスク管理
予定（開始/終了時刻を持つ）とタスク（期限と完了状態を持つ）を、Kotlin の `sealed class ScheduleItem` として型安全に統一表現。`when` 式で網羅的に分岐処理します。

```kotlin
sealed class ScheduleItem {
    data class Event(val startAt: Instant, val endAt: Instant, ...) : ScheduleItem()
    data class Task(val dueAt: Instant, val isCompleted: Boolean, ...) : ScheduleItem()
}
```

**タスク一覧** — 画面下のタブ「カレンダー ｜ タスク」から、入っている**全カレンダー**（マイカレンダー＋共有カレンダー）のタスクを 1 画面で確認できます。

- 「未完了／完了」の切り替え。未完了は **期限切れ**（赤い見出し）と **これから** に分けて期限の近い順、完了は期限の新しい順
- 各行にカレンダー名を表示し、その場で完了チェック・タップで詳細へ（閲覧者のカレンダーのタスクはチェック不可）
- カレンダーごとのタスクの購読（`calendarId ==` かつ `type == "task"`。等価条件のみなので複合インデックス不要）を、ViewModel で `flatMapLatest` ＋ `combine` により 1 本の `Flow` に束ねています。招待の承認などで参加カレンダーが増減すると、購読を自動で張り直します

**つながった予定** — 1 つの予定・タスクを、ほかのカレンダーにも入れられます（例：学校のカレンダーの提出物を、自分のマイカレンダーにも出す）。

- 入れた先には**写し**を作り、`linkedFrom`（元の id）と `linkedCalendarId`（元のカレンダー）で元を指す。写しの id は `{元の id}_{入れ先のカレンダー id}` に固定し、同じカレンダーへの二重登録を防ぐ
- 元を直すと Cloud Functions（`syncLinkedCopies`）が全部の写しへ書き写し、元を消すと写しも消す。タスクの完了は元と共通（写しのチェックは元を切り替える。押せるのは元で書き込める人だけ）
- 写しの編集は元を作った人だけ。保存時に「元の予定も書き換えますか？」→ いいえならつながりを切ってふつうの予定にする
- 元のカレンダーから外された人の写しは、関数が書き写す前に気づいて**つながりを切る**（読めなくなった予定の変更が届き続けない）
- 写しのリマインダーは入れるときに選ぶ。元の日時が変わったり消えたりすると、関数（`refreshReminders`）が端末へ**画面に出ない合図**を送り、その予約を持つ端末だけが付け直す・取り消す。さらに鳴る直前にも予定を読み直す
- 不採用案：1 件の予定に `calendarIds[]` を並べる方式（セキュリティルールが配列の中身ごとに権限を調べられず、読む人全員の uid を予定に持たせる必要があるため）

### 共有
- 共有カレンダーの作成と、ホーム上部の「名前 ▼」メニューからの切り替え（マイカレンダー ⇄ 共有カレンダー）
- メールアドレスによるメンバー招待（編集者 / 閲覧者を指定）
- 招待の受信（▼ に赤い点で通知）と承認 / 拒否。承認は `runBatch` で「名簿の行」「部屋の `memberUids`」「招待状の状態」を同時に書き換える
- メンバーのロール変更・メンバーを外す（オーナーのみ）

### チャット
共有カレンダーごとの**グループトーク**と、同じカレンダーのメンバーとの **DM**。閲覧者も書き込めます。

- **トーク一覧**：グループと DM を 1 つに混ぜ、最後の発言の新しい順に並べる（名前・最後の発言・時刻）。並び順と一言は、Cloud Functions が部屋に写す `lastMessageText` / `lastMessageAt` で決める（発言を消すと 1 つ前に戻る）
- **送る・消す**：自分の吹き出しの長押し → 確認 → 跡を残さず削除（相手の画面からも消える）
- **新着のプッシュ通知**：送った本人以外へ。タップするとそのトークを直接開く（通知に部屋の id を載せ、`MainActivity` → `NavHost` へ渡す）
- **未読の印**：トーク一覧の行と下のタブ「チャット」に赤い点。「最後に読んだ時刻」は自分の名刺 `users/{uid}.lastReadAt`（トークごとの表）に持ち、他人からは見えない
- **予定を貼る**：📎（トーク画面）または詳細画面の［トークに貼る］から、予定・タスクのカードを一言つきで送れる。押すと詳細へ。貼れるのは読む人全員が開ける予定だけ（ルールで確認。マイカレンダーの予定は相手には「この予定は見られません」）
- **DM**：部屋の id は 2 人の uid を小さい順に `_` でつないだもの（同じ 2 人の部屋が 1 つに決まる）。作るときだけ「同じカレンダーのメンバーか」をルールで確かめる
- グループと DM を同じ画面・同じ窓口で扱えるよう、「どのトークか」を `sealed interface ChatRoomId`（`Group(calendarId)` / `Direct(chatId)`）で表している

### 通知
- **ローカル通知** — 自分の予定/タスクのリマインダー（WorkManager で予約。予定の id を名前にして、編集時は置き換え・削除時は取り消し）。鳴る直前に予定を読み直し、消えていれば鳴らさない・後ろへずれていれば予約し直す
- **プッシュ通知** — Firestore への書き込みをきっかけに Cloud Functions が送る

| きっかけ | 送る相手 | 例 |
|---|---|---|
| 招待状が「返事待ち」になった | 招待された人 | 「school」に編集者として招待されました |
| 共有カレンダーの予定・タスクの追加・編集・完了チェック | 書いた本人以外のメンバー | test さんが予定「会議」を編集しました |
| グループトークの新しい発言 | 送った本人以外のメンバー | school ／ test さん：明日よろしく |
| DM の新しい発言 | 相手 | test@example.com ／ 了解です |
| リマインダーの付いた予定の日時の変更・削除 | 予約していそうな人の端末（画面には出ない合図） | — |

つながった予定の写しが書き換わったときは、元のカレンダーのメンバー（元の通知をもう受け取った人）を宛先から外し、同じ通知が 2 回届かないようにしています。

```
アプリ ──書き込み──▶ Firestore ──トリガー──▶ Cloud Functions（asia-northeast1）
                                              │ users/{uid}.fcmTokens を読む
                                              ▼
端末 ◀──────────── FCM ◀───────────────── sendEachForMulticast（data メッセージ）
 └ FirebaseMessagingService が通知チャンネル「共有カレンダーのお知らせ」に表示
```

- **宛先の管理**：端末の FCM トークンを `users/{uid}.fcmTokens[]` に `arrayUnion` で登録（ホームを開くたび・トークン更新時）、ログアウト時はサインアウトの**前**に `arrayRemove` で外す。配達に失敗した無効なトークンは Functions が掃除する
- **「誰が書いたか」をサーバーで信用できる形に**：`events.updatedBy` は data 層が「今ログインしている自分」で付け、ルールが `updatedBy == request.auth.uid` を必須にする。Functions はこれを使って書いた本人を宛先から外す
- **data メッセージだけで送る**：アプリが前面でも背面でも必ず自前の `FirebaseMessagingService` を通るので、表示を 1 か所で決められる
- **カレンダーごとの ON/OFF**：設定 →「通知設定」で切り替え、`users/{uid}.mutedCalendarIds[]` に保存。Functions は送る前にこれを見て飛ばす（招待の通知は止めない）
- 招待の受け取りは**メールアドレス確認済み**の人に限る（ルールで `request.auth.token.email_verified == true`）

### プライバシー
- `users`（名刺）は**本人だけ**が読める。招待の相手探しは Cloud Functions の `onCall`（`sendInvite`）に任せ、他人のメールアドレスや uid がアプリに渡らないようにしている。メンバー画面の名前・メールは、名簿の行に本人が写したものを表示する
- Firestore の端末キャッシュは**メモリだけ**に置き（`memoryCacheSettings` ＋ `memoryEagerGcSettings`）、ログアウトしたあとに前の人の予定やトークが端末のファイルに残らないようにしている

---

## 技術スタック

| レイヤー | 技術 | 選定理由 |
|---|---|---|
| UI | Jetpack Compose + Material3 | 現行標準の UI ツールキット。StateFlow との相性が良い |
| アーキテクチャ | MVVM + Clean Architecture | UI / ドメイン / データ層を分離し、認可・共有ロジックを整理しやすくする |
| DI | Hilt | ViewModel・WorkManager など Jetpack との公式統合が強力 |
| 認証 | Firebase Authentication | 複数プロバイダの管理・切り替えなど実務に近い認証フローを学べる |
| DB | Cloud Firestore | リアルタイム同期＋セキュリティルールによる宣言的な認可設計 |
| ローカル通知 | WorkManager / AlarmManager | 個人リマインダー用 |
| サーバー処理 | Cloud Functions（2nd gen / TypeScript / Node 22） | プッシュ通知の送信、招待（`onCall`）、トークの最後の発言の更新、つながった予定の書き写し。端末は Firestore に書き込むだけ |
| プッシュ通知 | Firebase Cloud Messaging | 共有更新・招待・チャットの配信。data メッセージだけで送り、表示はアプリが決める |
| 日時 | java.time | minSdk 26 のため desugaring 不要で直接利用可 |
| 言語 / ビルド | Kotlin 2.2.10 / Gradle Kotlin DSL (AGP 9.2.1) | |

**minSdk 26（Android 8.0）** — 通知チャンネル API が標準搭載された最古のバージョン。互換分岐コードを減らせるため。

### アーキテクチャ構成

```
com.example.kotonowa/
├── data/          # Firestore/Auth との通信、Repository 実装
├── domain/        # モデル、Repository インターフェース、UseCase
├── presentation/  # Compose 画面と ViewModel
└── di/            # Hilt モジュール

functions/src/     # Cloud Functions（通知・招待・チャットの部屋の更新・つながった予定の書き写し）
firestore.rules    # セキュリティルール（ロール・招待・チャット・つながった予定の認可）
```

依存の向きは `presentation → domain ← data`。ドメイン層は Android にも Firebase にも依存しません。

---

## データモデル（Cloud Firestore）

メンバー情報はサブコレクション、予定/タスクはトップレベルという **ハイブリッド構造** を採用しています。

| コレクション | 構造 | 主なフィールド |
|---|---|---|
| `users` | トップレベル（本人だけ読める） | uid, displayName, email, photoUrl, fcmTokens[], mutedCalendarIds[], lastReadAt{}, createdAt |
| `calendars` | トップレベル | calendarId, name, ownerUid, type, color, createdAt, memberUids[] |
| `calendars/{id}/members` | サブコレクション | uid, role, joinedAt, invitedBy, displayName, email |
| `calendars/{id}/messages` | サブコレクション | senderUid, senderName, text, attachment?（貼った予定の写し）, createdAt |
| `events` | トップレベル | eventId, calendarId, type, title, startAt, endAt, dueAt, isCompleted, createdBy, updatedBy, reminderMinutesBefore, linkedFrom?, linkedCalendarId?, ... |
| `invites` | トップレベル | inviteId（`{calendarId}_{小文字のメール}`）, calendarId, calendarName, invitedEmail, role, status, invitedBy, createdAt |
| `directChats` | トップレベル | chatId（`{小さい uid}_{大きい uid}`）, memberUids[2], memberNames{}, viaCalendarId, lastMessageText, lastMessageAt |
| `directChats/{id}/messages` | サブコレクション | グループの messages と同じ |

**設計意図**
- `events` をフラットにすることで、「所属する全カレンダーの予定を横断表示」を **1クエリ** で実現
- `members` をサブコレクションにすることで、セキュリティルールから「このカレンダーの `members/{自分のuid}`」を自然に参照でき、認可判定が書きやすい
- `calendars.memberUids[]` は「自分が入っているカレンダー一覧」を `whereArrayContains` の 1 クエリで引くための写し。名簿と必ず `runBatch` で同時に更新する
- 招待状の id を `{calendarId}_{メール}` に固定し、ルールが住所を組み立てて「自分宛ての招待状」を直接参照できるようにしている（同じ人への再招待は上書きになる）
- 個人カレンダーの id はユーザーの uid（`calendars` の書類を持たない）。ルールでは「id ＝ 自分の uid」で判定する
- つながった予定は「1 件 ＝ 1 カレンダー」のまま写しを作る。読み書きの権限は写しが置かれたカレンダーのルールがそのまま効く

---

## 開発ロードマップ

各フェーズの終了時点で必ず「動くアプリ」がある状態を維持する段階的ビルド方式を採っています。

- [x] **Phase 0** — プロジェクトセットアップ / Firebase 疎通確認
- [x] **Phase 1** — 認証（サインアップ・ログイン・ログアウト）
- [x] **Phase 2** — 個人のスケジュール/タスク管理 + ローカル通知
- [x] **Phase 3** — 共有カレンダー + ロールベース認可
- [x] **Phase 4** — プッシュ通知（共有更新・招待・カレンダーごとの ON/OFF）
- [x] **Phase 5** — チャット（グループ・DM・削除・新着通知・未読の印・予定を貼る）
- [x] **追加改善** — `users` の読み取りを本人のみに制限（招待を Cloud Functions の `onCall` に移行）/ 全カレンダー横断のタスク一覧 / Firestore キャッシュをメモリのみに / つながった予定（ほかのカレンダーにも入れる）

## 画面一覧

| フェーズ | 画面 |
|---|---|
| Phase 1 | スプラッシュ（自動ログイン判定）/ サインアップ / ログイン / パスワードリセット |
| Phase 2 | ホーム（月表示カレンダー + 選択日の一覧）/ 予定・タスク作成編集 / 詳細 / 設定 |
| Phase 3 | カレンダーの管理（一覧）/ カレンダー作成 / メンバー管理（招待送信を含む）/ 届いた招待 |
| Phase 4 | 通知設定（カレンダーごとの ON/OFF） |
| Phase 5 | トーク一覧（グループ＋DM）/ トーク画面（予定の貼り付けを含む） |
| 追加改善 | タスク一覧（全カレンダー横断。画面下のタブ「カレンダー ｜ タスク ｜ チャット」で切り替え） |

---

## セットアップ

### 必要環境
- Android Studio（AGP 9.2.1 に対応するバージョン）
- JDK 11
- Android SDK 36

### 手順

1. リポジトリをクローン
2. [Firebase Console](https://console.firebase.google.com/) でプロジェクトを作成し、パッケージ名 `com.example.kotonowa` で Android アプリを登録
3. ダウンロードした `google-services.json` を `app/` 直下に配置
4. Firebase Console で **Authentication**（メール/パスワード・Google）と **Cloud Firestore** を有効化（Cloud Functions を使うため Blaze プランが必要）
5. Firebase CLI（`npm install -g firebase-tools`）でログインし、`.firebaserc` のプロジェクト id を自分のものに書き換えて、ルールと Functions を公開
   ```bash
   (cd functions && npm install)
   firebase deploy --only firestore:rules,functions
   ```
6. ビルド（初回に予定一覧を開くと複合インデックス作成用の URL がエラーに出るので、開いて作成する）

```bash
./gradlew :app:assembleDebug        # macOS / Linux
.\gradlew.bat :app:assembleDebug    # Windows
```

---

## ドキュメント

- [要件定義書](docs/requirements.md) — 仕様の正となるドキュメント
- [CLAUDE.md](CLAUDE.md) — AI アシスタント向けのプロジェクトコンテキスト

---

## ライセンス

個人学習・ポートフォリオ用途のプロジェクトです。
