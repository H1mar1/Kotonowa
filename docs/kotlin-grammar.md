# Kotlin / Compose 文法メモ

このファイルは2つの役割を持つ。

1. **Claude 向けの運用ルール** — コードを提示するときの文法解説の義務（§0）
2. **既出の文法の記録** — 一度説明した文法の一覧（§1 以降）。
   ユーザーが読み返す用であり、Claude が「何を既に説明したか」を知る用でもある。

---

## §0 運用ルール（Claude 向け・必須）

### コードを1行でも提示したら、必ず文法を解説する

ユーザーは「文法が分からないまま呪文を写している」状態を最も嫌う。
**「何をするコードか」だけでなく「なぜその書き方になるのか」を必ず添える。**

提示するコードに含まれる文法要素を、以下の手順で処理する。

1. **§1 以降に載っていない文法** → その場でかみ砕いて説明し、**このファイルに追記する**
2. **§1 以降に載っている文法** → 「§1-③ の『やって!』の合図」のように**番号で参照**する。
   毎回ゼロから説明し直さなくてよいが、参照は必ず示す（ユーザーが読み返せるように）
3. **記号は読み方を日本語で示す。** `.` は「〜の」、`?:` は「〜がなければ」など

### 説明の粒度

- 変数名・引数名は「どこから来た名前か」を示す（ライブラリが決めた名前か、ユーザーが決めた名前か）
- 同じ綴りが2回出るとき（`request = request` など）は必ず左右の違いを説明する
- 大文字始まり／小文字始まりの区別（§1-⑧）は混乱の元なので、該当したら毎回触れる
- 英語のエラーメッセージは**日本語に訳してから**原因を説明する

### 名前に「4 種類の札」を付ける（2026-11-27 にユーザーが選択）

穴埋めのヒント・答え・レビューでは、出てくる名前に **§★ の札（〔型〕〔箱〕〔係〕〔呼び鈴〕）** を付ける。
ユーザーのつまずきの大半は文法ではなく「この名前は何の種類か」の取り違えで、しかも**ビルドが通ることが多い**ため。
間違いを指摘するときも「〔型〕を書いたが、ここは〔箱〕が要る」の形で、札どうしのずれとして説明する。

### やってはいけないこと

- 「よくある書き方です」「お決まりです」で済ませる
- 説明なしにコードだけ貼る
- 「§1 に書いてあるので参照して」とだけ言って本文で触れない

---

## §★ 名前の 4 種類 — まず「何の種類か」を見分ける（2026-11-27 追記）

コードに出てくる名前は、ほぼ次の 4 種類のどれか。**穴を埋める前に、そこに入るのがどの種類かを決める**と、取り違えが減る。
ヒントや答えでは、名前の後ろに〔型〕〔箱〕〔係〕〔呼び鈴〕の札を付けて示す。

| 札 | 何か | 見分け方 | 例（このアプリ） |
|---|---|---|---|
| 〔型〕 | 「どんな形のものか」の**種類の名前**。中身は持たない | **大文字始まり**（§1-⑧）。`: ` の右・`< >` の中・`is` の右に来る。`ChatRoomId.Group(…)` のように `( )` を付けると、その形の**値を作る** | `String`、`MemberItem`、`ChatRoomId.Direct`、`ChatRepository` |
| 〔箱〕 | 中身（値）が**入っているもの**。`val` / `var` / 引数で作られる | 小文字始まり。`=` の右・`( )` の中にそのまま書ける。`.` で中身を取り出せる（`member.uid`） | `myUid`、`member`、`calendarId`、`uiState`、`chatRepository`（中身は窓口の人） |
| 〔係〕 | **仕事をする関数**。`( )` を付けると動いて、答えを返す | 小文字始まりで、後ろに `( )`。`fun 名前(…)` で作られる。たいてい「誰の」係か（`chatRepository.openDirectChat(…)`）が左に付く | `openDirectChat(…)`、`getDirectChat(…)`、`dmRoom(id)`、`update { }` |
| 〔呼び鈴〕 | **係をまだ動かさずに持ち歩く**もの。型は `() -> Unit` や `(String) -> Unit` | `( )` を付けずに渡す（`onClick = onInvite`、`viewModel::sendInvite`）か、`{ }` で包んで作る。鳴らすときだけ `( )` を付ける | `onOpenDm`、`onMessage`、`onNavigateBack` |

### 取り違えやすい組み合わせ（実際に踏んだもの）

| 取り違え | 書いたもの | 何が起きたか | 正しくは |
|---|---|---|---|
| 〔型〕を〔箱〕の場所に | `.document(ChatRoomId.Group)` | 封筒の種類の名前を渡した。中身の id が無い | 〔箱〕の中身 `roomId.calendarId` |
| 〔型〕を名前付き引数の左に | `sendMessage(ChatRepository = calendarId, …)` | `名前 =` の左は**引数の名前**（〔箱〕の名前）。型の名前ではない | `sendMessage(roomId, text)` |
| 違う〔箱〕 | `openingDmUid = myUid` | 自分の uid が入った。**ビルドが通る** | 押された行の人 `member.uid` |
| 〔箱〕の中身が「ただの文字」 | `COLLECTION_DIRECT_CHATS.chatId` | 定数の中身は `"directChats"` という文字。文字は chatId を持たない | 窓口〔箱〕から `firestore.collection(COLLECTION_DIRECT_CHATS).document(chatId)` |
| 型紙の〔箱〕と組み立て〔係〕 | `navigate(Routes.DM_ROOM)` | 型紙 `"dm_room/{chatId}"` の文字のまま行こうとした。**ビルドが通る** | id を差し込む〔係〕`Routes.dmRoom(id)` |
| 違う〔係〕 | `chatRepository.sendMessage(roomId.chatId)` | 送る係を呼んだ。答えが `Result<Unit>` で、後ろの `chat?.otherName` まで巻き添え | 読む係 `getDirectChat(…)` |
| 〔呼び鈴〕を〔箱〕の代わりに | `val chatId = onOpenDm ?: …` | 文字が欲しいところに呼び鈴を置いた | 合図の〔箱〕`uiState.openedChatId` |
| 〔呼び鈴〕を鳴らしてしまう | `onClick = onInvite()` | `( )` で描いた瞬間に鳴り、答えの `Unit` を渡した | 渡すときは `( )` なし（`onClick = onInvite`） |
| 〔係〕を呼ばずに値を置く | `{ calendar.id }` | 値を思い浮かべただけで、誰にも何も頼んでいない | `{ onCalendarClick(calendar.id) }` |

### 穴を埋める前の 3 問

1. **ここに入るのはどの札か？**（`=` の右なら〔箱〕か〔係〕の答え、`:` の右なら〔型〕、`onXxx =` なら〔呼び鈴〕）
2. 〔箱〕なら、**誰の**箱か？（自分 `myUid`／押された行 `member`／全員 `uiState.members`）
3. 〔係〕なら、**誰の**係か？ それは**何を返す**か？（`Result<String>` なら `onSuccess { id -> }` の `id` は文字）

---

## §1 基本の部品

### ① `val 名前 = 中身` — 箱に名前をつける

```kotlin
val request = GetCredentialRequest.Builder().build()
```

読む順番は**右から左**。右で作ったものを、左の名前の箱にしまう。

- `val`（バル）＝ 一度入れたら中身を入れ替えない箱
- `var`（バー）＝ 入れ替えられる箱

### ② `.` — 「〜の」と読む

| コード | 読み方 |
|---|---|
| `context.getString(...)` | context **の** getString |
| `R.string.default_web_client_id` | R **の** string **の** default_web_client_id |

左が大きい入れ物、右がその中身。住所を絞り込むのと同じ。

### ③ `()` — 「やって!」の合図

名前のうしろに `()` があれば**命令**、なければ**物**。

| コード | 種類 |
|---|---|
| `build()` | カッコあり → 命令 |
| `LocalContext.current` | カッコなし → 物 |

カッコの中が空でも `()` は必ず書く（「引数はないが実行はする」の合図）。

### ④ `()` の中身 — 引数（ひきすう）

命令に必要な材料。2つ以上なら `,` で区切る。

```kotlin
getCredential(activity, request)
```

### ⑤ `名前 = 値` を `()` の中で使う — 名前付き引数

材料に荷札を付けて渡す書き方。④と意味は同じ。

```kotlin
getCredential(
    context = activity,
    request = request,
)
```

⚠️ **`()` の中の `=` は①の「箱に入れる」ではない。** 「この荷札の材料はこれ」という対応付け。
左が荷札の名前（ライブラリが決めた名前）、右が渡すもの（ユーザーが決めた箱の名前）。

### ⑥ `{ }` — 「あとでやる作業メモ」（ラムダ）

```kotlin
onGoogleLoginClick = {
    ...
}
```

`{ }` の中身は**その場では実行されない**。「押されたらこれをやってね」というメモを渡しているだけ。
これを**ラムダ**という。

補足：引数が `{ }` 1個だけのとき、カッコを省略できる。
`launch({ ... })` → `launch { ... }`

### ⑦ メソッドチェーン — `.` を縦に並べる

```kotlin
val googleOption = GetGoogleIdOption.Builder()
    .setFilterByAuthorizedAccounts(false)
    .setServerClientId(...)
    .build()
```

**行が `.` で始まっていたら前の行の続き。** この4行で1つの文。
`setXxx()` が毎回**自分自身を返す**のでバトンリレーのように繋げられる。

`build()` だけは「完成品」を返すので、その後ろには繋げられない。

### ⑧ 大文字始まりか小文字始まりか

| 見た目 | 正体 | 例 |
|---|---|---|
| **大**文字始まり | 設計図（型・種類の名前） | `CredentialManager`, `Modifier` |
| **小**文字始まり | 実物（箱の名前・命令の名前） | `credentialManager`, `modifier`, `build()` |

`modifier = Modifier` と `modifier = modifier` は「設計図を渡す」と「実物を渡す」で全く違う。

### ㊿ `{ a, b -> ... }` — 材料を受け取るラムダ

⑥ のラムダ（あとでやる作業メモ）は、**呼ばれるときに材料を渡してもらう**ことがある。
その材料に名前を付けるのが `->`（矢印）の左側。

```kotlin
.addSnapshotListener { snapshot, error ->
    // ここで snapshot と error が使える
}
```

読み下すと「**あとで `snapshot` と `error` を渡して呼んでね。そうしたらこれをやる**」。

- `->` の**左が受け取る材料の名前、右がやること**
- 名前は**自分で決めてよい**（`{ s, e -> }` でも動く）。中身が何かは呼ぶ側＝ライブラリが決めている
- 材料が**1個のときだけ** `->` ごと省略でき、`it`（イット＝それ）という名前で使える

```kotlin
list.map { it.title }        // 省略形
list.map { item -> item.title }  // 同じ意味
```

⚠️ §1-⑤ の `名前 = 値`（名前付き引数）と混同しないこと。あちらは「**渡す**ときの荷札」、
こちらは「**受け取った**ものに付ける名前」で、向きが逆。

**その名前が通じるのは `{ }` の中だけ**（スコープ＝有効範囲）。

```kotlin
.collect { list ->
    // ← ここでは list が使える
}
// ← ここでは list はもう存在しない（Unresolved reference: list）
```

`list` は「**流れてきたとき、その1回ぶんを呼ぶための呼び名**」でしかない。
`{ }` を抜けた場所には「流れてきたもの」自体が無いので、名前も消える。

💡 だから「流れてきたら○○する」という処理は、**必ず `{ }` の中に書く**。
外に出したくなったら、それは設計を間違えている合図。

⚠️ この決まりは `val`（①）にも同じく効く。`{ }` の中で作った名前は、その `{ }` の外からは見えない。

```kotlin
Dialog(
    confirmButton = {
        pickerState   // ❌ 見えない（別の { } で作られたため）
    },
) {
    val pickerState = rememberDatePickerState()
}
```

複数の `{ }` から読みたい値は、**それら全部より外側**で作る。上の例なら `Dialog(` の前。

### (73) `it` の入れ子 — 外側の `it` は内側に隠される

㊿ の通り `it` は「材料が 1 個のときの省略名」。**ラムダの中にラムダを書くと `it` が 2 回出てくる**ことがある。

```kotlin
scheduleRepository.addItem(item)
    .onFailure {                                       // ← この it は Throwable（起きたエラー）
        _uiState.update { it.copy(isSaving = false) }  // ← この it は UiState
    }
```

このとき、**内側の `{ }` の中では内側の `it` が勝つ**。外側の `it` は名前で呼べなくなる。
これを**シャドーイング**（shadow＝影。影に隠れる）という。

> `Implicit parameter 'it' of enclosing lambda is shadowed`
> （外側のラムダの暗黙の引数 `it` が、隠されています）

コンパイルは通る（動作は意図どおり）が、読む人が「どっちの `it` か」を数えないと分からない。
**外側に名前を付けて解決する。**

```kotlin
.onFailure { error ->                                  // ← 名前を付けた（㊿）
    _uiState.update { it.copy(errorMessage = "…") }    // ← it は UiState だけを指す
}
```

💡 名前を付けると、**外側の材料を内側でも使える**ようになる（`error.message` など）。
隠れたままでは使えないので、これは書き味の問題ではなく機能の差でもある。

### (74) `() -> Unit` — 「作業メモが入る」型

⑥ のラムダ（あとでやる作業メモ）を**引数として受け取る**とき、その型を書く必要がある。

```kotlin
@Composable
fun CalendarScreen(
    onAddClick: () -> Unit,          // ← 型を書く場所に矢印が現れる
    modifier: Modifier = Modifier,
)
```

`String` や `Boolean` と**同じ場所**（`:` のうしろ）に書かれている。つまりこれも型の名前。

| 型 | 中に入るもの |
|---|---|
| `String` | 文字列 |
| `Boolean` | はい/いいえ |
| `() -> Unit` | **ラムダ（作業メモ）** |

**読み方は「材料 → 返すもの」。** 矢印の左が受け取る材料、右が返すもの（§1-㊿ の `->` と同じ向き）。

| 書き方 | 読み下し | 例 |
|---|---|---|
| `() -> Unit` | 材料なしで呼ばれ、返すものも無い（§4-㊶） | `onAddClick`, `onSaved` |
| `(String) -> Unit` | 文字列を 1 つ渡して呼ぶ | `onTitleChange` |
| `(Boolean) -> Unit` | はい/いいえを渡して呼ぶ | `onAllDayChange` |

「＋が押された」は事実だけ伝わればよく、一緒に渡すデータが無いので `()`。
「入力欄が変わった」は変わった中身を渡す必要があるので `(String)`。**材料の有無で決まる。**

⚠️ **`()` を付けるかどうかで意味が変わる**（§1-③）。

```kotlin
FloatingActionButton(onClick = onAddClick)      // 作業メモを「渡す」
FloatingActionButton(onClick = onAddClick())    // ❌ ここで「鳴らして」しまう
```

渡すときは `()` なし、実際に呼ぶときだけ `()` を付ける。
`{ onAddClick() }` と包んでも渡せるが、そのまま渡せるなら包む必要はない（§4-⑲ と同じ発想）。

💡 **この型の引数は `modifier` より前に書く。** `modifier` などは既定値付き（§7-(57)）で
省略できる。「必ず渡すもの」を先、「省略できるもの」を後に並べないと、
呼ぶ側が毎回名札（§1-⑤）を書く羽目になる。

**なぜ画面に呼び鈴を持たせるのか。** `CalendarScreen` に `navController` を渡してしまうと、
一覧画面が「アプリ全体の画面構成」を知ることになり、単体で `@Preview`（§3-(69)）もできなくなる。
**画面は「押されたよ」と鳴らすだけ、どこへ飛ぶかは地図（NavHost）が決める。**
ViewModel が `isSaved` を立てるだけで画面遷移を知らないのと、まったく同じ分担。

### (78) そのまま渡すか、`{ }` で包むか — 呼び鈴の渡し方 2 通り

(74) の呼び鈴（`() -> Unit` など）を渡すとき、書き方が 2 通りある。**見分ける基準は
「渡したい材料があるかどうか」**。

```kotlin
onCheckedChange = onAllDayChange                          // ① そのまま渡す
onClick = { onItemTypeChange(ScheduleItemType.EVENT) }    // ② 包んで渡す
```

| | いつ使うか | 中で起きること |
|---|---|---|
| ① そのまま | **受け取る材料と、渡す材料が一致している** | `Switch` が `true` を作って `onAllDayChange(true)` を呼ぶ |
| ② 包む | **こちらで材料を決めて渡したい** | `onClick` は材料を渡してくれないので、`EVENT` を自分で書く |

②が必要な理由は、型を並べると分かる。

```
onClick が求める型     : () -> Unit          ← 材料なしで呼ばれる
onItemTypeChange の型  : (ScheduleItemType) -> Unit   ← 材料が要る
```

**形が違うのでそのままでは渡せない。** `{ }` で包み、その中で材料を書き足すことで
「材料なしで呼べる作業メモ」に変換している。

⚠️ **包むときに `()` を書き忘れない。**

```kotlin
onClick = { onItemTypeChange(ScheduleItemType.EVENT) }   // ✅ 押されたら呼ぶ
onClick = { onItemTypeChange }                           // ❌ 名前を置いただけ。何も起きない
```

`()` があって初めて「やって！」の合図になる（§1-③）。後者は警告すら出ないことがある。

💡 §1-⑲ の `viewModel::onEmailChange` は①の仲間。材料の形が一致しているのでそのまま渡せる。

### (52) `"名前"` と `名前` — クオートの有無で世界が変わる

同じ綴りでも、`"..."` で囲むかどうかで**別世界のもの**を指す。Firestore を触るコードで頻出。

```kotlin
"calendarId" to calendarId              // toMap（書き込む側）
.whereEqualTo("calendarId", calendarId) // クエリ（探す側）
```

| 書き方 | 正体 |
|---|---|
| `"calendarId"`（クオート**あり**） | ただの文字列。**Firestore の書類に書いてある名札**を指す |
| `calendarId`（クオート**なし**） | **Kotlin の箱**の名前（§1-①）。その中身が使われる |

Firestore は Kotlin の変数名を知らない。**名札は文字列で伝えるしかない**ので、
「書き込むときに使った綴り」と「探すときの綴り」を人間が合わせる責任がある。
打ち間違えてもコンパイルエラーにならず、静かに0件になるだけ。

だから `COLLECTION_EVENTS`（§5-㉓）のように**定数にまとめる**のが安全策になる。

💡 §1-⑧（大文字始まりか小文字始まりか）と同じく、**見た目の小さな違いが意味の大きな違い**になる例。

---

### (126) `{ _, _ -> }` — 使わない引数は `_` で受け流す

```kotlin
onChangeRole = { _, _ -> },   // (String, MemberRole) -> Unit の「何もしない」版
onRemove = {},                // (String) -> Unit は it があるので {} だけで書ける
```

2026-10-23、Step 34-D（Preview）で記録。

呼び鈴の型が `(String, MemberRole) -> Unit` のように**引数 2 つ以上**だと、`{}` だけでは書けない
（`it` が使えるのは引数が 1 つのときだけ。§1-⑥）。受け取る名前を書く必要があるが、
使わないなら名前の代わりに `_`（アンダースコア）を置くと「受け取るけど使わない」の印になる。
Preview で呼び鈴を空にしておくときによく出てくる。

## §2 コルーチン（時間のかかる処理）

### ⑨ `suspend` — 待てる関数

`suspend`（サスペンド）が付いた関数は「終わるまで**待てる**関数」。

- 待てる関数は、**待てる場所でしか呼べない**
- ボタンの `onClick` は待てない普通の場所
- だから `scope.launch { }` で「待てる場所」を作り、その中で呼ぶ

`rememberCoroutineScope()` と `scope.launch { }` が必要になる理由はこれ1つ。

### ⑩ `viewModelScope.launch { }`

ViewModel の中で「待てる場所」を作る書き方。
ViewModel が捨てられるとき、中で走っている処理も自動で打ち切られる。

### ㊸ `.await()` — 「作業の引換券」が完了するまで待つ

Firebase の書き込み・読み込みを呼ぶと、**その場では通信していない**。
「受け付けました」と即座に返ってきて、実際の通信は裏で走る。
返ってくるのは結果ではなく **`Task`（作業の引換券）**。

`.await()`（アウェイト＝待つ）は「その引換券が『完了』になるまでここで待つ」という命令。
待つ処理なので `suspend`（⑨）が付いており、呼ぶ側の関数にも `suspend` が要る。

**書き忘れるとどうなるか。**

```kotlin
firestore.collection(...).document(...).set(...)   // await 無し
Result.success(Unit)     // ← まだ保存できていないのに「成功」を返してしまう
```

さらに、**通信が失敗しても `catch` に飛んでこない**（失敗したときにはもう `try` を抜けている）。
「成功したはずなのにデータが無い」という追いにくい不具合になる。
`.await()` があって初めて `try` / `catch`（§6-㉔）が機能する。

💡 これを使うために `kotlinx-coroutines-play-services` を入れてある。
import は `kotlinx.coroutines.tasks.await`。

### ㊹ メソッドチェーンは「手に持っているもの」が変わっていく

⑦ のチェーンは、`.` を 1 つ進むごとに手にしているものが変わる。ここを意識すると読める。

```kotlin
firestore.collection("events").document(id).set(map).await()
```

| 書いたところまで | 手に持っているもの | たとえ |
|---|---|---|
| `firestore` | Firestore 全体 | **図書館そのもの** |
| `.collection("events")` | events コレクション | 図書館の中の **1 つの棚** |
| `.document(id)` | 1 件のドキュメント | 棚に並んだ **1 冊の本** |
| `.set(map)` | 作業の引換券（`Task`） | 「書き換えといて」と頼んだ**受付票** |
| `.await()` | 作業完了 | 受付票を持って**終わるまで待つ**（㊸） |

`.collection()` と `.document()` は「**指すだけ**」で通信しない。住所を絞り込んでいるだけ（②）。
実際に通信するのは `.set()` から。

### ㉝ `Flow<T>` — 値が何度も流れてくる管

```kotlin
fun observeItems(calendarId: String): Flow<List<ScheduleItem>>
```

`suspend` との違いは「**返事の回数**」。

| | 回数 | たとえ |
|---|---|---|
| `suspend fun ...: List<T>` | **1回だけ** | 手紙を出して、返事を1通受け取る |
| `fun ...: Flow<List<T>>` | **何度でも** | 蛇口をひねる。以降、水が流れ続ける |

`Flow`（フロー＝流れ）が返すのは**値そのものではなく「管の口」**。
だから関数自体は一瞬で終わり、`suspend` は要らない。

受け取る側は「流れてきたら何をするか」を登録する。

```kotlin
repository.observeItems(id).collect { list ->
    // 新しい一覧が流れてくるたび、ここが実行される
}
```

- `collect`（コレクト＝集める）＝「管に口をつけて、流れてくるものを受け取り続ける」
- **`collect` は終わらない**（流れ続ける限り待ち続ける）ので `suspend` が付いている。
  §2-⑨ の通り「待てる場所」＝ `viewModelScope.launch { }` の中で呼ぶ

Firestore は「データが変わったら教える」機能を標準で持っているので、
それを `Flow` に流し込むと**画面が勝手に最新になる**。

### (62) `Flow` は `collect` するまで何もしない（コールド）

```kotlin
scheduleRepository.observeItems(calendarId, from, to)   // ① まだ何も起きていない
    .collect { list -> ... }                            // ② ここで初めて動き出す
```

- **①の時点では Firestore と一切通信していない。** 返ってくるのは「まだ水の流れていない蛇口」
- **②の `.collect` を付けた瞬間に、`callbackFlow { }`（㊾）の中身が実行される。**
  `addSnapshotListener` で見張りが付くのはこの瞬間

この性質を**コールド**（冷たい）という。「**誰かが受け取ろうとするまで何もしない**」ので、
誰も見ていない画面のために通信し続けることがない。

⚠️ 逆に言うと、**`collect` を書き忘れると永久に何も起きない**。エラーも出ないので気づきにくい。
「Repository は正しいのにデータが来ない」ときは、まずここを疑う。

💡 `StateFlow`（(58)）は逆で**ホット**。`collect` していなくても最新の値を持ち続けている。
画面が回転して作り直されても、すぐ今の状態を渡せるのはそのため。

### (74) `Job` と `.cancel()` — 走らせた処理を後から止める

`viewModelScope.launch { }`（⑩）は、実は**戻り値**を持っている。それが `Job`（ジョブ＝仕事）。
「いま走らせているこの仕事」を指す**整理券**で、`val` で受けておくと後から止められる。

```kotlin
private var observeJob: Job? = null          // 今走っている購読の整理券

private fun observe(month: YearMonth) {
    observeJob?.cancel()                     // ① 前の購読を止める
    observeJob = viewModelScope.launch {     // ② 新しい購読を始めて、券を持ち直す
        repository.observeItems(...).collect { ... }
    }
}
```

**なぜ止める必要があるのか。** `collect`（㉝）は**終わらない**。9 月の購読を張ったまま
10 月の購読を足すと、**2 本の管から交互に値が流れてきて**、一覧が 9 月と 10 月で
ちらつく。古い方を止めてから新しい方を張る、が鉄則。

| 書き方 | 意味 |
|---|---|
| `observeJob?.cancel()` | 「**あれば**止める」（§4-㊻）。初回は `null` なので何も起きない |
| `observeJob = launch { }` | 新しい仕事の券を受け取って持っておく |

⚠️ **`var` で持つこと**（§1-①）。券は張り直すたびに入れ替わる。
`Job?` の `?` は「まだ一度も始めていない状態」を表す（§4-⑯）。

💡 **`cancel()` すると後片付けも走る。** `collect` が終わる → `callbackFlow` の管が閉じる →
`awaitClose { registration.remove() }`（㊾）が動いて **Firestore の見張りも外れる**。
つまり券を 1 枚捨てるだけで、通信まで含めてきれいに止まる。

💡 ViewModel が捨てられるときは `viewModelScope` が中の仕事を**全部まとめて止める**（⑩）ので、
そのための `cancel()` は書かなくてよい。自分で止めるのは「**まだ生きているが、張り替えたい**」ときだけ。

⚠️ **`cancel()` は「例外」の形で伝わる。`catch (e: Exception)` で受けてはいけない。**

止められた `collect`（㉝）は **`CancellationException`**（キャンセルされました、という例外）を投げる。
これは失敗ではなく「**こちらから意図して取り止めた**」という合図だが、
`Exception` はすべての例外の親分格なので、`catch (e: Exception)` はこれごと拾ってしまう。

```kotlin
} catch (e: Exception) {
    _uiState.update { it.copy(errorMessage = e.message) }   // ❌ 月を送るたびにエラー表示
}
```

> 画面に `StandaloneCoroutine was cancelled` と出る（2026-09-20 に実際に発生）

**対処は、キャンセルだけ先に受けてそのまま投げ直す。**

```kotlin
} catch (e: CancellationException) {
    throw e                      // ← 握り潰さず、そのまま上へ通す
} catch (e: Exception) {
    _uiState.update { it.copy(errorMessage = "…") }
}
```

- **順番が命。** 具体的な `CancellationException` を**上**、おおまかな `Exception` を**下**に置く（§6-㉕）
- `throw e`（§6-㊺）で投げ直すのは、**キャンセルは仕組みが最後まで伝える必要がある**ため。
  ここで止めると「止めたはずの処理が止まりきらない」状態になりうる
- import は `kotlin.coroutines.cancellation.CancellationException`

💡 **見分け方**：`catch` の中で「エラーを画面に出す」処理を書いているなら、
その上に `CancellationException` の枝が要るか必ず考える。
`suspend` を跨ぐ `try`/`catch`（§6-㉔）ではいつでも起きうる。

### (58) `StateFlow` — 「今の値」を必ず持っている管

㉝ の `Flow` は**流れてくるだけ**で、「今いくつ？」と聞いても答えられない（蛇口は水を出すが、
出した水を覚えてはいない）。画面は「今の状態」をいつでも知る必要があるので、それでは困る。

`StateFlow`（ステートフロー＝状態の管）は「**最新の1つを常に手元に持っている管**」。

| | 今の値を聞けるか | たとえ |
|---|---|---|
| `Flow` | ✕ | 蛇口 |
| `StateFlow` | ○（`.value`） | **中身が見えるタンク付きの蛇口** |

画面が回転して作り直されても、`StateFlow` に聞けば最新の状態がすぐ手に入る。

**3点セットで使う。**

```kotlin
private val _uiState = MutableStateFlow(LoginUiState())        // ①内部用
val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()  // ②公開用

_uiState.update { it.copy(isLoading = true) }                  // ③書き換え
```

| | 役割 |
|---|---|
| `MutableStateFlow(初期値)` | **書き換えられる**版。`Mutable`（ミュータブル＝変えられる） |
| `.asStateFlow()` | 書き換え機能を隠して「**読むだけ**」の姿にする |
| `.update { }` | 今の値を `it` で受け取り、`copy()`（㉗）で一部だけ変えて入れ直す |

**なぜ2つに分けるのか。** 画面から勝手に状態を書き換えられると、どこで値が変わったのか
追えなくなる。「**書き換えていいのは ViewModel だけ**」という約束を型で強制している。
`_` 始まりの名前は「内部用」を示す慣習。

💡 画面側で受け取るときは `by ... collectAsStateWithLifecycle()`（§3-⑫）を使う。

### ㊾ `callbackFlow { }` — 「呼び返し」を `Flow` の管に変える変換器

㉝ で「Firestore の変更通知を `Flow` に流し込む」と書いたが、**そのままでは繋がらない**。
両者はデータの渡し方が違うからだ。

| | やり方 | たとえ |
|---|---|---|
| Firestore の見張り | **コールバック**（呼び返し）。「変化したら、この `{ }` を呼ぶね」 | 店から**電話がかかってくる** |
| `Flow` | 管。`collect` した側へ流れていく | **蛇口から水が出る** |

電話を水道に変える変換器が `callbackFlow`（コールバックフロー）。

```kotlin
fun observe(): Flow<T> = callbackFlow {
    val 解除券 = ライブラリ.見張りを付ける { 新しい値 ->
        trySend(新しい値)          // ← 電話で聞いた内容を管に流す
    }
    awaitClose { 解除券.外す() }   // ← 管が閉じられたら見張りを外す
}
```

- **`trySend(値)`** … try（やってみる）＋ send（送る）＝「**送ってみる**」。管に値を1つ流す。
  ここで流したものが、そのまま `collect`（㉝）している側に届く

  **なぜ「try」なのか。** 流し込みは失敗することがあるため。

  | 失敗する状況 | 何が起きているか |
  |---|---|
  | 管がもう閉じている | 画面が閉じられ、受け取り手がいなくなった後 |
  | 管が詰まっている | 受け取り手が遅く、溜め置き場（バッファ）が一杯 |

  `trySend` はどちらでも**例外を投げず黙って諦める**。戻り値で成否が分かるが、
  受け取り手がいないなら流す意味もないので、普通は捨ててよい。

  **`send()` との違い。**

  | | 待つか | 失敗したら |
  |---|---|---|
  | `send(値)` | **待つ**（`suspend`）。詰まっていれば空くまで待機 | 例外を投げる |
  | `trySend(値)` | **待たない** | 黙って諦める |

  コールバックの中は「待てない普通の場所」（§2-⑨）なので、`send()` は**呼べない**。
  `trySend` しか選択肢がない
- **`awaitClose { }`** … 「管が閉じられるまでここで待ち、閉じられたら `{ }` を実行する」。
  `callbackFlow` では**必須**。書かないと実行時にエラーになる

**なぜ `awaitClose` が要るのか。** 見張りは付けっぱなしにすると、画面が消えた後も
通信し続けて電池と通信量を食う（さらに古い画面が参照され続けてメモリリークになる）。
`collect`（㉝）をやめた瞬間に管が閉じ、`awaitClose` の `{ }` で後片付けが走る、という仕組み。

**「解除券」とは何か。** 見張りを付ける命令は、戻り値として「**この見張りを外すための券**」を返す
（Firestore では `ListenerRegistration`）。`val` で受けておかないと外せなくなる（§1-①）。

**`close(値)`** … `trySend` が「管に流す」なら、`close`（クローズ＝閉じる）は「**管を閉じる**」。

| 書き方 | 意味 |
|---|---|
| `close()` | 正常に終わった。`collect` 側は普通に終了する |
| `close(error)` | **異常で終わった**。`collect` 側に例外として届く |

閉じると `awaitClose { }` が走るので、後片付けも自動で行われる。

---

### (121) `StateFlow` を `collect` すると、まず「今の値」が 1 回流れてくる

```kotlin
init {
    viewModelScope.launch {
        selectedCalendarRepository.selected.collect { calendar ->
            calendarId = calendar?.id ?: uid
            observeMonth(_uiState.value.currentMonth)
        }
    }
}
```

2026-10-18、Step 33-C で記録。

普通の `Flow`（§2-㉝）は、**次に何かが流れてくるまで**黙って待つ。
`StateFlow`（§2-(58)）は「今の値」を必ず持っているので、`collect` を始めた**その瞬間に今の値を 1 回**流し、
そのあとは**値が変わるたびに**流してくる。

```
画面を開く → collect 開始 → 今の紙（白紙）が流れる → マイカレンダーを購読
           …
一覧で「家族」を選ぶ → 掲示板が貼り替わる → 家族が流れる → 家族を購読し直す
```

だから `init` で `observeMonth(...)` を直接呼ばなくても、最初の購読は `collect` の 1 回目から始まる。
直接呼ぶと、**同じ購読が 2 回**始まってしまう（すぐ `observeJob?.cancel()` で片方は止まるが、無駄な通信が 1 回増える）。

**`collect` は終わらない**（§2-㉝）。なので `init` の中でも、必ず `viewModelScope.launch { }` で包んで別の作業として走らせる。
包まないと `init` が `collect` で止まったままになる（そもそも `suspend` なのでビルドが通らない）。

### (143) 管（Flow）を加工する・束ねる — `map` / `combine` / `flatMapLatest`

Step 47 のタスク一覧は「カレンダーの数だけある見張り（管）」を 1 本にまとめて画面に流す。そのための 3 つの道具。

**① `管.map { }` — 流れてくる中身を 1 つずつ作り変える**

```kotlin
scheduleRepository.observeTasks(uid)                    // List<Task> が流れてくる管
    .map { tasks -> tasks.map { task -> TaskRowItem(task, "マイカレンダー", true) } }
                                                        // → List<TaskRowItem> が流れてくる管
```

外側の `.map` は**管**の map（流れてくるたびに作り変える）、内側の `tasks.map` は**並び**の map（§4-(55)）。名前は同じだが相手が違う。

**② `combine(管A, 管B) { a, b -> … }` — 2 本以上の管を束ねる**

```kotlin
combine(
    scheduleRepository.observeTasks(calendarId),       // タスクの管
    calendarRepository.observeMembers(calendarId),     // 名簿の管
) { tasks, members -> /* 両方の最新を使って行を作る */ }
```

- **どちらか 1 本が流れてきたら**、もう片方の「最後に流れてきた値」と組にして `{ }` を動かす
- 最初の 1 回は、**全部の管が 1 回ずつ流れてくるまで待つ**
- 管が何本もある（並びで持っている）ときは `combine(管の並び) { 中身の配列 -> … }`。中身は `Array` で届くので `toList()` で並びにする

**③ `管.flatMapLatest { 値 -> 新しい管 }` — 流れてきた値で「管そのもの」を作り直す**

```kotlin
calendarRepository.observeMyCalendars(uid)              // カレンダーの一覧が流れてくる管
    .flatMapLatest { calendars ->
        combine(カレンダーごとのタスクの管) { … }          // 一覧に合わせた「束ねた管」を返す
    }
```

- カレンダーの一覧が変わる（招待を承認した、外された）と、**前の束を止めて**、新しい一覧で束ね直す
- Latest（レイテスト）＝「いちばん新しいものだけ」。古い一覧の見張りは自動で止まる（Step 23 で `observeJob?.cancel()` を手で書いたのと同じことを、自動でやってくれる）
- 実験中の道具なので `@OptIn(ExperimentalCoroutinesApi::class)` が要る（§7-(86)）

💡 3 つとも**管を作り変えるだけで、まだ何も流れない**。最後に `collect`（§2）したとき、初めて見張りが始まる。

### (158) 見張る管から「最初の 1 回だけ」もらう `管.first()`（2026-12-08、Step 53-F で追記）

```kotlin
val myCalendars = calendarRepository.observeMyCalendars(uid).first()
```

| 部分 | 読み方 | 意味 |
|---|---|---|
| `observeMyCalendars(uid)` | 〔係〕 | 見張り続ける管（Flow）をもらう |
| `.first()` | 「〜の最初の 1 つ」 | 最初に流れてきた 1 回分だけ受け取り、**そこで見張りをやめる**。`suspend` なので `launch` の中で呼ぶ |

- `collect { }` は「流れてくるたびに { } を動かす（ずっと続く）」、`first()` は「1 回もらったら終わり」。
  📎 の一覧は選ぶ間しか開かないので、見張り続ける必要がない（Step 20 の「1 回きり／購読」の使い分けで、1 回きりの側）
- 管が失敗で閉じられると（ルールに断られたなど）、`first()` はその失敗を投げる。`runCatching { … .first() }` で包むと、1 つ失敗してもほかを続けられる
- 💡 窓口に「1 回だけ読む」係を新しく足さなくても、見張る係 ＋ `first()` で代わりになる

### (166) 終わるまでその場で待つ `runBlocking { }`（2026-12-13、Step 56-D で追記）

```kotlin
override fun onMessageReceived(message: RemoteMessage) {
    …
    runBlocking { refreshReminder(reminderItemId, deleted) }   // 中の suspend が全部終わってから次の行へ
    return
}
```

| 書き方 | 意味 | 呼んだ場所は |
|---|---|---|
| `scope.launch { … }` | 「裏でやっておいて」と頼んで、**すぐ次の行へ進む** | 待たない |
| `runBlocking { … }` | `{ }` の中（`suspend` も呼べる）が**終わるまで、その場で待つ** | 待つ |

**ふだんは使わない。** 画面の作業場（メインスレッド）で待つと、その間アプリが固まる。
**Step 56-D で使う理由。** `onMessageReceived` は Firebase が**裏の作業場**で呼ぶので、待っても画面は固まらない。
逆に `scope.launch` にすると、`onMessageReceived` から戻った直後に Firebase が係を片付け（`onDestroy` → `scope.cancel()`）、
予約の付け直しが途中で止められることがある。だから「終わってから戻る」にする。

### (170) 重い作業を裏の作業場でする `withContext(Dispatchers.IO) { … }`（2026-12-18、Step 58-C で追記）

```kotlin
suspend fun loadSquareJpeg(context: Context, uri: Uri, size: Int = 256): ByteArray = withContext(Dispatchers.IO) {
    …写真を読む・切り抜く・縮める…
    out.toByteArray()          // { } の最後の値が答えになる
}
```

| 部品 | 意味 |
|---|---|
| `withContext(作業場) { … }` | `{ }` の中だけ別の作業場で動かし、終わるまで待って、最後の値を答えにする（`suspend` の中でだけ使える） |
| `Dispatchers.IO` | ファイル・通信・画像の読み書きなど、**待ち時間や重い処理**のための裏の作業場（§8-(138) でも使った） |

画面の作業場（メインスレッド）で写真を縮めると、その間アプリが固まる。`launch` は「頼んで先へ進む」、`withContext` は「別の場所でやって、答えを持って帰ってくる」。

### (172) 流れてくる管を「今の値を持つ箱」にする `.stateIn(…)`（2026-12-18、Step 58-D で追記）

```kotlin
val profile: StateFlow<User?> = profileRepository.observeMyProfile(uid)
    .catch { emit(null) }                                           // 失敗したら null を流して止まる
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
```

| 部品 | 意味 |
|---|---|
| `.stateIn(場所, いつ動くか, 最初の値)` | ふつうの `Flow`（管）を `StateFlow`（今の値をいつも持っている箱。§2-(58)）に変える。画面は `collectAsStateWithLifecycle()` でそのまま読める |
| `viewModelScope` | 見張りを動かす場所。頭脳が捨てられたら見張りも止まる |
| `SharingStarted.WhileSubscribed(5_000)` | 画面が見ている間だけ見張る。画面が消えても 5 秒は続ける（画面を回転したときに見張り直さないため） |
| `null`（3 つ目） | 最初の 1 回が届くまでの値 |
| `.catch { emit(null) }` | 管が失敗で閉じたとき、代わりに `null` を流す（ログアウトの瞬間の `PERMISSION_DENIED` で落ちないように） |

今までは `init` で `launch { collect { _uiState.update { … } } }` と書いていた（Step 16-C など）。
**見張った値をそのまま 1 つ出すだけ**なら、`stateIn` の 1 行で同じことができる。ほかの箱と組み合わせて UiState を作るときは今までの形を使う。

### (182) 並びの並びを 1 本に `flatten()` ／ 先頭を飛ばす `drop(n)` ／ 管の 1 本が失敗しても続ける `.catch { emit(…) }`（2026-12-19、Step 67 で追記）

マイカレンダーの升目に、共有カレンダーのタスクも束ねるときに使った。

```kotlin
combine(listOf(own) + sharedTasks) { lists ->      // lists ＝ [マイの並び, school の並び, school2 の並び]
    val ownItems = lists.first()                   // 先頭 1 つ
    val sharedItems = lists.drop(1).flatten()      // 先頭を飛ばした残りを、1 本の並びにつなげる
}
```

| 書き方 | 読み方 | 意味 |
|---|---|---|
| `並び.first()` | 「先頭」 | 1 つ目。空だと落ちる（ここは必ずマイの管があるので空にならない） |
| `並び.drop(n)` | 「先頭 n 個を飛ばす」 | 残りで新しい並びを作る。`take(n)`（§4-(180)）の逆 |
| `並びの並び.flatten()` | 「平らにする」 | `[[a, b], [c]]` → `[a, b, c]` |
| `管.catch { emit(値) }` | 「失敗したら代わりに値を流す」 | 管が失敗で閉じたとき、`collect` 側まで失敗を届けずに値を 1 つ流す（§2-(172) と同じ） |

- `.catch` を 1 枚ずつの管に付けているのは、外された直後のカレンダーが `PERMISSION_DENIED` になっても**束ね全体が止まらない**ようにするため。束ねたあとに付けると、1 枚の失敗で全部が止まる

### (188) 「答えが出たら知らせて」を suspend で待つ `suspendCancellableCoroutine { cont -> … cont.resume(答え) }`（2026-12-31、Step 81-D-2 で追記。Claude が書いた部分）

`GeocoderPlaceSearchRepository` の中身。ユーザーが書く穴ではないが、読めるように説明しておく。

Android 13 以上の Geocoder は、`suspend` ではなく「**答えが出たら、この係（リスナー）に知らせて**」という形で答えを返す。
このアプリの窓口は `suspend fun findPoint(…)`（待てる関数。§2-⑨）にそろえたいので、間に**待ち合わせの札**を挟む。

```kotlin
suspendCancellableCoroutine { cont ->                   // ① ここで一旦止まり、札（cont）をもらう
    geocoder.getFromLocationName(name, 1, object : Geocoder.GeocodeListener {
        override fun onGeocode(addresses: MutableList<Address>) {
            cont.resume(addresses.firstOrNull())        // ② 答えが来たら、札で「再開して、答えはこれ」
        }
        override fun onError(errorMessage: String?) {
            cont.resumeWithException(IOException(…))   // ③ 失敗なら「再開して、ただしエラー」
        }
    })
}
```

| 部分 | 読み方 |
|---|---|
| `suspendCancellableCoroutine { cont -> }` | 「ここで止まって待つ。再開の合図は `cont`（continuation＝続き）でする」。取り止め（画面を閉じた）にも対応する |
| `object : Geocoder.GeocodeListener { … }` | その場で作る「知らせを受ける係」。`override fun` の 2 つ（成功・失敗）が知らせの受け口 |
| `cont.resume(値)` | 止まっていたところを、答え `値` を持って再開する |

Android 12 以下は古い「その場で答えが出るまで待つ」形しか無いので、画面が固まらないよう §2-(170) の `withContext(Dispatchers.IO)` で裏の作業場に任せる。
どちらにするかは `if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)`（Android 13 以上か。Step 79 と同じ見分け方）で分ける。

## §3 Compose 特有

### ⑪ `remember` 系 — 作り直しを防ぐ

Compose の画面は、状態が変わるたびに関数が**まるごと何度も再実行**される（再コンポーズ）。
何もしないと毎回新しく作られてしまうので、`remember` 系で「一度作ったら使い回す」と宣言する。

例：`rememberCoroutineScope()`, `rememberScrollState()`

### ⑫ `by` — 委譲（いじょう）

```kotlin
val uiState by viewModel.uiState.collectAsStateWithLifecycle()
```

`by` は「この箱の出し入れは、右の人に任せる」という意味。
`=` で受け取ると `uiState.value` と書く必要があるが、`by` にすると `uiState` だけで中身を取り出せる。

### ⑬ `LaunchedEffect(キー) { }`

「キーが変わった瞬間に1回だけ、`{ }` の中を実行する」という部品。
再コンポーズのたびに何度も実行されては困る処理（画面遷移など）に使う。

### ⑭ `@Composable` — アノテーション

`@` で始まるものは**アノテーション**＝「この関数はこういう性質です」という付箋。
`@Composable` は「これは画面を描く関数です」という印。

### (66) `LazyColumn` — 見えている分だけ描く縦のリスト

`Column`（縦に並べる）との違いは「**いつ描くか**」。

| | 描くもの | 向いている場面 |
|---|---|---|
| `Column` | **中身を全部**。最初に全部作る | 数個の部品を縦に並べる |
| `LazyColumn` | **画面に見えている分だけ**。スクロールに応じて作る | 件数が分からない一覧 |

`Lazy`（レイジー＝怠け者）＝「必要になるまで作らない」。予定が 1000 件あっても、
画面に映る 10 件ぶんしか作らないので固まらない。

```kotlin
LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
) {
    items(
        items = uiState.items,
        key = { item -> item.id },
    ) { item ->
        Text(item.title)
    }
}
```

| 部分 | 意味 |
|---|---|
| `items(items = リスト) { 要素 -> }` | リストの 1 件ごとに `{ }` を呼んで行を作る（§1-㊿） |
| `key = { it.id }` | **各行を見分ける目印**。下の⚠️を参照 |
| `contentPadding` | **リストの内側**の余白。スクロールすると余白も一緒に動く |
| `verticalArrangement = Arrangement.spacedBy(8.dp)` | 行と行のすき間 |

⚠️ **`key` は付けること。** 無いと Compose は「上から何番目か」でしか行を見分けられない。
先頭に 1 件挿入すると全部が 1 つずつずれ、**全行を作り直す**ことになる。
`key` に `id` を渡しておけば「この行はさっきと同じもの」と分かり、
**動いた行だけ**を描き直せる（速いうえに、入力中の状態も保たれる）。

⚠️ `contentPadding` と `Modifier.padding` は別物。`Modifier.padding` はリスト**の外側**を縮めるので、
スクロールしたとき端で内容が切れて見える。一覧の余白は `contentPadding` を使う。

💡 `dp`（ディーピー）は画面の密度に依らない長さの単位。`16.dp` は「どの端末でも同じくらいの見た目の 16」。

### ㉜ `@Composable` 関数は `@Composable` の中でしか呼べない

`suspend`（§2-⑨）とまったく同じ形のルールがもう1つある。

| 種類 | 呼べる場所 |
|---|---|
| `suspend` 関数 | 待てる場所（`launch { }` の中、他の `suspend` 関数の中） |
| `@Composable` 関数 | 画面を描いている場所（他の `@Composable` 関数の中） |

`stringResource(R.string.xxx)`（文字列リソースを読む部品）は `@Composable` が付いている。
だから**ボタンの `onClick` や `scope.launch { }` の中では呼べない**。あそこは画面を描く場所ではなく、
「あとで実行される作業メモ」（§1-⑥ ラムダ）だから。

対処は**外で受け取っておく**こと。

```kotlin
@Composable
fun LoginScreen() {
    val webClientId = stringResource(R.string.default_web_client_id)  // ここは描画中なのでOK

    Button(onClick = {
        scope.launch {
            useIt(webClientId)   // 中では、外で取った値を使うだけ
        }
    })
}
```

「値を先に取り出して、ラムダには結果だけ持ち込む」——`@Composable` でも `suspend` でも使える定石。

### (69) `@Preview` — アプリを起動せずに見た目だけ確かめる

`@Composable`（⑭）と同じアノテーション（＝名前に付ける札）の一種。
これを付けた関数は **Android Studio の右側のパネルに絵として表示される**。
エミュレータの起動もログインも Firestore への接続も要らない。

```kotlin
@Preview(showBackground = true)
@Composable
private fun ScheduleItemRowPreview() {
    KotonowaTheme {
        ScheduleItemRow(item = サンプルデータ)
    }
}
```

| 部品 | なぜ必要か |
|---|---|
| `@Preview` | 「これを絵にして見せて」という札。**ビルドされたアプリには含まれない** |
| `showBackground = true` | 背景を白く塗る（§1-⑤ 名前付き引数）。付けないと背景が透明で文字が見にくい |
| `@Composable` | 中で `ScheduleItemRow` を呼ぶため。§3-㉜ のルールどおり |
| `private` | この画面の中だけで使う確認用。外から呼ばれる必要がない |
| `KotonowaTheme { }` | **色や文字サイズを本番と同じにする**包み。忘れると `MaterialTheme.typography.…` が既定値になり、実機と違う見た目になる |

**⚠️ `@Preview` を付けた関数は引数を取れない。** 誰も値を渡してくれないため。
だから確認したいデータは、**関数の中に手で書く**か、ファイル内のサンプル定数から渡す。

**ViewModel を受け取る関数は Preview できない。** `hiltViewModel()` は実際のアプリの
仕組みが動いていないと作れないため。だから「画面全体」ではなく、
`ScheduleItemRow` のような**データを引数でもらうだけの部品**に付けるのが基本。
Phase1 の `LoginScreen.kt` で `LoginScreen` ではなく `LoginContent` に付けているのはこの理由。

💡 **1つの関数に `@Preview` を何個も重ねられる。** `name = "完了"` のように名前を付けて
状態ごとに並べると、正常・エラー・空といったパターンを一覧で見比べられる。

### (70) `MaterialTheme.colorScheme` — 色は「テーマから借りる」

`Color.Blue` のように**色を直接書かない**。`MaterialTheme.colorScheme.〇〇` で借りる。

```kotlin
MaterialTheme.colorScheme.primaryContainer
```

**なぜ直接書かないのか。**

| 直接書くと | テーマから借りると |
|---|---|
| ダークモードで背景が黒になっても青のまま → 読めない | 暗い画面用の色に**自動で切り替わる** |
| アプリの色を変えたいとき全ファイルを直す | `ui/theme/Theme.kt` の1か所だけ直せば済む |

切り替えているのは `KotonowaTheme`（`ui/theme/Theme.kt`）。だから Preview でも
`KotonowaTheme { }` で包む必要がある（(69) 参照）。

**色は必ず2つで1組。** 「背景の色」と「その上に載せる文字の色」がペアで用意されている。

| 背景に使う色 | その上の文字に使う色 | 見え方 |
|---|---|---|
| `primary` | `onPrimary` | 濃い。ボタンなど目立たせたいもの |
| `primaryContainer` | `onPrimaryContainer` | **淡い**。バッジなど小さい面に向く |
| `tertiaryContainer` | `onTertiaryContainer` | 淡い（別系統の色） |
| `surfaceVariant` | `onSurfaceVariant` | 灰色。控えめにしたいもの |

**`on` は「〜の上に載せる」という意味。** `onPrimary` は「`primary` の上に置く文字の色」。
このペアを守る限り、明るい画面でも暗い画面でも**文字が読めなくなることはない**（そう設計されている）。

⚠️ `primary` と `onSurface` のように**組を崩して混ぜると読めなくなる**ことがある。

### (71) `Surface` — 色と形を持つ「板」

中に置いたものの背後を塗り、形（角丸など）を与える入れ物。

```kotlin
Surface(
    color = MaterialTheme.colorScheme.primaryContainer,
    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    shape = MaterialTheme.shapes.small,
) {
    Text("予定", modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
}
```

| 受け口 | 意味 |
|---|---|
| `color` | 板そのものの色 |
| `contentColor` | **中に置いた文字の色**。`Text` に `color =` を書かなくても伝わる |
| `shape` | 形。`MaterialTheme.shapes.small` で角丸になる |

💡 **`contentColor` は中の部品に自動で伝わる。** `Text` は「自分の色が指定されていなければ、
包んでいる `Surface` の `contentColor` を使う」という約束で動いている。
だから板の色と文字の色を**同じ場所で1組にして書ける**（(70) のペアがそのまま置ける）。

⚠️ **内側の余白は `Surface` ではなく中の `Text` に付ける。** `Surface` に `padding` を付けると
「板の外側の余白」になり、板が小さいまま文字だけはみ出す。
`Modifier.padding(horizontal = …, vertical = …)` は「左右」「上下」を別々に指定する書き方。

### (77) `Column { }` の中の `if` — そのまま「出す / 出さない」になる

`Column` や `Row`（(75)）の `{ }` の中は「**部品を順に並べる場所**」。
ここに `if`（§5-㉑）を書くと、そのまま「**条件が成り立つときだけ並べる**」という意味になる。

```kotlin
Column {
    Text("タイトル")                       // いつも並ぶ

    if (uiState.itemType == ScheduleItemType.EVENT) {
        Text("終日")                       // 予定のときだけ並ぶ
    }

    Text("保存")                           // いつも並ぶ
}
```

条件が `false` のとき、その部品は**隠れているのではなく、そもそも作られない**。
だから場所も取らず、下の部品がそのぶん上へ詰まる。

⚠️ **`if` を書く場所は、他の部品と同じ高さ。** 部品の `( )` の中ではない。

```kotlin
Button(
    if (条件) { }        // ❌ Button の引数に if は置けない
) { }
```

`( )` の中に入るのは `onClick = …` のような**荷札付きの材料**（§1-⑤）だけ。
「出すかどうか」は部品の外側で決める。

💡 `else` は要らない（§5-(68) の「やるだけの if」）。
「予定のときはスイッチ、タスクのときは別の部品」と**出し分けたい**ときだけ `else` を足す。

### (75) `Row` / `Column` — 並べる向きと、余った場所の配り方

| 部品 | 並べる向き |
|---|---|
| `Column`（コラム＝縦の列） | **縦**に積む |
| `Row`（ロウ＝横の行） | **横**に並べる |

どちらも入れ物で、`{ }` の中に置いたものが順に並ぶ。**向きが違うだけで使い方は同じ。**

⚠️ **向きによって受け口の名前が入れ替わる。** ここが混乱しやすい。

| | 並ぶ方向（主役の向き） | それと直角の方向 |
|---|---|---|
| `Column` | `verticalArrangement` | `horizontalAlignment` |
| `Row` | `horizontalArrangement` | `verticalAlignment` |

- **`Arrangement`**（アレンジメント＝配置）… **並ぶ方向**に、部品どうしをどう配るか
- **`Alignment`**（アラインメント＝そろえ）… **直角の方向**に、どこへ寄せるか

```kotlin
Row(verticalAlignment = Alignment.CenterVertically) { ... }
```

横並びなので、直角＝上下方向のそろえ方が `verticalAlignment`。
`CenterVertically`（上下の中央）にすると、背の高い部品と低い部品の**中心線がそろう**。
指定しないと上端でそろい、文字だけ浮いて見える。

**`Arrangement` の主な選択肢**

| 書き方 | 意味 |
|---|---|
| `Arrangement.spacedBy(8.dp)` | 部品どうしのすき間を空ける（§3-(66)） |
| `Arrangement.SpaceBetween` | **両端に寄せ、余りを間に配る**。「左に文字・右にスイッチ」がこれ |
| `Arrangement.Center` | まとめて中央に寄せる |

⚠️ **`SpaceBetween` は `Modifier.fillMaxWidth()` とセット。** 入れ物が中身のぶんしか
広がっていなければ「余った場所」が存在せず、見た目が変わらない。

**`Modifier.weight(1f)` — 余った場所を吸い取る**

```kotlin
Row {
    Text("終日", modifier = Modifier.weight(1f))   // 余りを全部もらう
    Switch(...)                                    // 必要なぶんだけ
}
```

`weight`（ウェイト＝重み）を付けた部品が、**残りの幅を分け合って広がる**。
1 つだけに付ければその部品が余りを全部もらうので、隣は端へ押しやられる。

💡 `SpaceBetween` と `weight(1f)` は見た目がほぼ同じになる。違いは「**誰が広がるか**」。
`SpaceBetween` は部品の大きさを変えず**すき間**を広げ、`weight` は**部品自体**を広げる。
文字が長くて折り返してほしいときは `weight`、そうでなければどちらでもよい。

### (76) `checked` / `onCheckedChange` — 部品は状態を持たない（状態ホイスティング）

Compose の入力部品は、**すべて同じ 2 点セット**でできている。

| 部品 | 今の値 | 変わったときの知らせ |
|---|---|---|
| `OutlinedTextField` | `value` | `onValueChange` |
| `Switch` | `checked` | `onCheckedChange` |
| `Checkbox` | `checked` | `onCheckedChange` |

```kotlin
Switch(
    checked = uiState.allDay,          // 今 ON か OFF か（外から教えてもらう）
    onCheckedChange = onAllDayChange,  // 押されたら「こうなったよ」と外へ伝える
)
```

⚠️ **`Switch` は自分では切り替わらない。** 指で押しても絵は変わらない。
やることは「`onCheckedChange` を呼ぶ」だけ。

```
押す → onCheckedChange(true) → ViewModel が UiState.allDay を true にする
     → StateFlow が流れる → 画面が描き直される → checked = true になって初めて絵が変わる
```

**遠回りに見えるが、これが狙い。** 部品が自分の中に状態を持つと、「画面が知っている ON/OFF」と
「部品が知っている ON/OFF」の 2 つができてズレる。状態を**上（ViewModel）へ持ち上げて
1 か所にまとめる**ので、これを**状態ホイスティング**（hoisting＝持ち上げ）という。

💡 だから `onCheckedChange = { }`（空のラムダ）を渡すと、**押しても永久に切り替わらない
スイッチ**ができる。`@Preview`（§3-(69)）で見た目だけ確かめるときはこれで十分。

💡 `onAllDayChange` をそのまま渡せるのは、両者の型が `(Boolean) -> Unit` で一致するから（§1-(74)）。

### (90) `Scaffold` の `topBar` / `TopAppBar` — 画面の骨組みに部品を差し込む

`Scaffold`（スキャフォールド＝足場）は**画面の骨組み**を作る部品。
`CalendarScreen` では既に `floatingActionButton`（「＋」ボタン）で使っている。
同じ形の差込口（**スロット**、§3-(83)）が上下に用意されている。

| 受け口 | 置かれる場所 |
|---|---|
| `topBar` | 画面のいちばん上（帯） |
| `floatingActionButton` | 右下に浮くボタン |
| 最後の `{ }`（`content`） | 残りの領域 |

```kotlin
Scaffold(
    topBar = {
        TopAppBar(
            title = { Text("ことのわ") },
            actions = {
                TextButton(onClick = onLogout) { Text("ログアウト") }
            },
        )
    },
    floatingActionButton = { ... },
) { innerPadding ->
    // 中身
}
```

- `title` も `actions` も**スロット**。文字列ではなく**部品を丸ごと渡す**ので `{ Text("…") }` と書く
- **`actions` の中は横に並ぶ**（`Row`（§3-(75)）の中にいるのと同じ）。2 つ置けば左から順に並び、右端に寄る
- **`navigationIcon`** … 帯の**左端**に置くスロット。「戻る」など、**今いる画面から出る操作**を置く

| スロット | 置く場所 | 何を置くか |
|---|---|---|
| `navigationIcon` | 帯の**左端** | 戻る・閉じる（画面から出る操作） |
| `title` | 左寄りの本文 | 画面名 |
| `actions` | 帯の**右端** | その画面で行える操作（設定・ログアウトなど） |

💡 左右で役割が分かれている。**左＝出る、右＝その画面ですること**と覚えると迷わない。
- `TopAppBar` は実験中の API なので **`@OptIn(ExperimentalMaterial3Api::class)`** が要る（§7-(86)）

⚠️ **`innerPadding` を中身に付けるのを忘れないこと。** `topBar` を足すと画面の上が帯で
埋まるため、`content` に渡される `innerPadding`（帯の高さぶんの余白）を
`Modifier.padding(innerPadding)` で当てないと、**一覧の先頭が帯の下に隠れる**。
`CalendarScreen` は既に書いてあるので、`topBar` を足すだけで自動的に下がる。

💡 `title` に置くのは普通アプリ名や画面名。`actions` に置くのは**その画面で行える操作**
（設定・ログアウトなど）。「＋」のような主要な操作は `floatingActionButton` に置く、と使い分ける。

### (96) 見た目を整える 4 つの道具（`Box` / `height` / `CircleShape` / `FontWeight`）

**① `Box` — 重ねる入れ物**

`Column`（縦）や `Row`（横）（§3-(75)）と並ぶ 3 つ目の入れ物。中身を**重ねて**置く。

```kotlin
Box(
    contentAlignment = Alignment.Center,   // 中身をどこに寄せるか
    modifier = Modifier.weight(1f),
) {
    Text("13")
}
```

中身が 1 つだけなら「**置き場所を決めるための枠**」として使える。
`Column` の中で `Modifier.weight(1f)` を付けた `Box` は「**残りの高さを全部もらう領域**」になる。

**② `Modifier.height(48.dp)` — 高さを決める**

| 書き方 | 意味 |
|---|---|
| `Modifier.height(48.dp)` | 高さを 48dp に固定する |
| `Modifier.fillMaxWidth()` | 横幅いっぱいに広げる |
| `Modifier.fillMaxSize()` | 縦横とも**親の全部**を要求する |
| `Modifier.weight(1f)` | **残った**ぶんを分け合う（§3-(75)） |

⚠️ **`Column` の中で `fillMaxSize()` を使うと、上の部品が取った残りを無視して
「画面全部」を要求する**ので、はみ出して切れることがある。
「上の部品のあとに残ったぶん」が欲しいときは **`weight(1f)`** を使う。

**③ `CircleShape` — 真円の形**

```kotlin
Surface(shape = CircleShape, color = …) { … }
```

`MaterialTheme.shapes.small`（§3-(71) で角丸に使ったもの）と同じ「形」の指定。
`CircleShape`（サークルシェイプ＝円の形）は**正円**。カレンダーで選択中の日を丸く塗るのに使う。
import は `androidx.compose.foundation.shape.CircleShape`。

💡 円にするには**縦横が同じ大きさ**である必要がある。縦長の領域に `CircleShape` を当てると
楕円になるので、`Modifier.size(32.dp)`（縦横とも 32dp）のように正方形にしてから塗る。

**④ `FontWeight.Bold` — 文字の太さ**

```kotlin
Text("13", fontWeight = FontWeight.Bold)
```

`style`（§3 で使ってきた `MaterialTheme.typography.…`）が**文字の大きさや行間のまとまり**を決めるのに対し、
`fontWeight` は**太さだけ**を上書きする。`FontWeight.Bold`（太字）／`FontWeight.Normal`（普通）。
import は `androidx.compose.ui.text.font.FontWeight`。

💡 **「今日」と「選択中」は別々の表し方にする。** 同じ強調を使うと区別できない。
例：今日＝**太字**、選択中＝**丸く塗る**。

### (97) `BorderStroke` — 枠線（太さと色をひとまとめにしたもの）

```kotlin
Surface(
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
    shape = CircleShape,
) { … }
```

`BorderStroke`（ボーダーストローク＝境界線の一筆）は「**線の太さ**」と「**線の色**」の 2 つを
1 つにまとめた値。`Surface`（§3-(71)）の `border` はこれを受け取る。

| 受け口 | 渡すもの | 無しにしたいとき |
|---|---|---|
| `color` | 板の色 | `Color.Transparent`（透明） |
| `border` | **`BorderStroke`** | **`null`**（`BorderStroke?` なので） |

**枠線は `shape` の形に沿って引かれる。** `CircleShape`（§3-(96) ③）と組み合わせると
**輪郭だけの丸**になる。

```kotlin
border = if (isToday) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
```

読み下すと「今日なら 1dp の線を引き、そうでなければ枠なし」（§5-(68) 値を返す `if`）。

💡 **「塗り」と「枠」は別々の印として使える。** カレンダーで
**選択中＝塗りつぶし、今日＝枠線**とすると、両方が同じ日でも重ねて表現できる。
§3-(96) ④の「今日と選択中は別の表し方にする」を、太字ではなく枠で実現する形。

import は `androidx.compose.foundation.BorderStroke`。

### (107) `DropdownMenu` — 押すと一覧が出る選択

選択肢が多い・場所を取りたくないときに使う。`SegmentedButton`（横に全部並べる）との
使い分けは「**選択肢の数**」。

```kotlin
Box {
    TextButton(onClick = onOpen) {
        Text("リマインダー：10分前")        // いま選ばれているものを表示
    }

    DropdownMenu(
        expanded = uiState.isMenuOpen,     // 開いているか
        onDismissRequest = onDismiss,      // 外側を押されたとき
    ) {
        DropdownMenuItem(
            text = { Text("なし") },
            onClick = { onSelect(null) },
        )
        DropdownMenuItem(
            text = { Text("10分前") },
            onClick = { onSelect(10) },
        )
    }
}
```

| 部分 | 意味 |
|---|---|
| `Box { }` | **重ねる入れ物**（§3-(96) ①）。メニューは「ボタンの上に浮く」ので同じ `Box` に入れる |
| `expanded` | 開いているか（`Boolean`）。**部品は自分で開かない**（§3-(76) と同じ） |
| `onDismissRequest` | **外側を押された／戻るを押された**ときに呼ばれる。閉じる処理をここに書く |
| `DropdownMenuItem(text = { … }, onClick = { … })` | 1 項目。`text` はスロット（§3-(83)）なので `{ Text(…) }` と包む |

⚠️ **`DropdownMenu` を `Box` の外に置くと、ボタンとは無関係の位置に出る。**
「どのボタンから出たメニューか」は**同じ `Box` に入っていること**で決まる。

⚠️ **選んでも自動では閉じない。** `onClick` の中で「値を変える」と「閉じる」の
**両方**をやる必要がある（`Switch` が自分では切り替わらないのと同じ考え方）。

💡 **開閉状態をどこに持つか。** このプロジェクトは日時ピッカーの開閉を
`pickerTarget` として UiState に持たせている（Step 17-G-4）。同じ考え方で
`isMenuOpen` も UiState に置くと、「画面は状態を持たない」方針が揃う。

### (82) `rememberXxxState()` — 部品が自分で持つ「下書き」

```kotlin
val pickerState = rememberDatePickerState(initialSelectedDateMillis = ...)
DatePicker(state = pickerState)
```

日付ピッカーは「どの日をハイライトしているか」「今どの月を表示しているか」を
自分で覚えていないと動けない。その覚え書きが `DatePickerState` で、
作るのが `rememberDatePickerState()`（`remember` 系＝§3-⑪）。

`initial〇〇` という名前の引数は**最初の1回だけ**使われる。あとから引数の値を変えても、
画面の中の状態は書き変わらない（`remember` されているため）。

**(76) の状態ホイスティングと矛盾しないのか。** しない。区別は「**保存される値かどうか**」。

| | 持ち主 | 例 |
|---|---|---|
| アプリのデータ | UiState（ViewModel） | 確定した開始日時。Firestore に保存される |
| 部品の下書き | `rememberXxxState()` | ダイアログの中でぐるぐる選んでいる途中の値 |

ダイアログを「キャンセル」で閉じたら下書きは捨てる。OK を押したときだけ
ViewModel に渡して、そこで初めてアプリのデータになる。

### (83) スロット — 「中身」を引数で渡す

```kotlin
DatePickerDialog(
    onDismissRequest = onDismiss,
    confirmButton = { TextButton(onClick = ...) { Text("OK") } },
    dismissButton = { TextButton(onClick = onDismiss) { Text("キャンセル") } },
) {
    DatePicker(state = pickerState)
}
```

`confirmButton = { ... }` の `{ }` はラムダ（§1-⑥）だが、中に書くのは**部品**。
つまり「ここに置く中身を、丸ごと引数として渡している」。この差込口を**スロット**という。

Compose の部品は「OK ボタンを出す」ではなく「**OK ボタンの位置に、あなたがくれた物を置く**」
という作りになっている。だからボタンの文字も色も呼ぶ側が自由に決められる。

最後の `{ }` が `()` の外に出ているのは、`content`（最後の引数）が同じくスロットだから。
**最後の引数がラムダのときはカッコの外に出せる**という Kotlin の決まりで、
`Column { }` や `Button { }` が読みやすいのもこれのおかげ。

---

### (115) `Color(hex.toColorInt())` — 色の文字 `"#4CAF50"` を画面の色に変える

```kotlin
Color("#4CAF50".toColorInt())
```

| 部分 | 意味 |
|---|---|
| `"#4CAF50"` | 色を 16 進数で書いた**ただの文字**。Firestore にはこの形で保存している |
| `.toColorInt()` | 文字を Android の色の**数値**（`Int`）に直す。`androidx.core.graphics.toColorInt` を import する |
| `Color(...)` | その数値を Compose の**色**（`Color` 型）に包む。`Surface` の `color =` などはこれしか受け取らない |

保存用（文字）と表示用（`Color`）で形が違うので、**画面に出す直前に 1 回だけ変換する**。
UiState や Firestore は文字のまま持つ（§4-(111) の「境界で変換する」と同じ考え方）。

⚠️ `"#4CAF5"` のように桁が足りない文字を渡すと**実行時に落ちる**。
だから色は自由入力にせず、決まった候補（`CALENDAR_COLORS`）から選ばせている。

### (116) `Surface(onClick = …)` — 押せる版の板

```kotlin
Surface(
    onClick = { onColorChange(hex) },
    shape = CircleShape,
    color = Color(hex.toColorInt()),
    modifier = Modifier.size(36.dp),
) { }
```

`Surface`（§3-(71)）には **`onClick` を受け取る版**も用意されている。`onClick =` を書くと
こちらが選ばれ、押したときに波紋が出て、波紋も `shape` の形（丸）に切り抜かれる。
Step 18-A で `Card` を押せる版に替えたのと同じ仕組み。

最後の `{ }` は板の**中身**。色の丸は中に何も置かないので空にする（省略はできない）。

### (117) 画面遷移の 3 点セット（`Routes` の `const val` ／ `composable(…) { }` ／ `navigate` ・ `popBackStack`）

```kotlin
object Routes {
    const val CALENDAR_CREATE = "calendar_create"
}

composable(Routes.CALENDAR_CREATE) {                 // ① この住所に来たら
    CalendarCreateScreen(                            //    この画面を出す
        onSaved = { navController.popBackStack() },  // ③ 1 枚前に戻る
    )
}

onAddClick = { navController.navigate(Routes.CALENDAR_CREATE) }  // ② この住所へ行く
```

Phase 1 から使っていたが、まとめて説明していなかったのでここに記録する（2026-10-14、Step 32-D）。

| 部品 | たとえ | 何をしているか |
|---|---|---|
| `object Routes` | 住所録 | `object`（オブジェクト）は「アプリ全体で 1 つしか作られない入れ物」。`class` と違って `Routes()` と作る必要がなく、いきなり `Routes.〇〇` と読める。画面の住所（ルート）を書き並べる |
| `const val 名前 = "文字"` | 住所録の 1 行 | `const`（コンスト＝constant・定数）は「アプリを作る時点で中身が決まっていて、二度と変わらない」印。`val` よりさらに固い |
| `composable(住所) { 画面 }` | 地図に「この住所にはこの建物」と書く | `NavHost { }` の中に並べる。`{ }` の中身は、その住所に来たときに描く画面（§1-⑥ のラムダ） |
| `navController.navigate(住所)` | その住所へ行く | 新しい画面を履歴の**上に積む**。`.` は「〜の」なので「案内係の、行く」 |
| `navController.popBackStack()` | 1 枚前に戻る | 履歴のいちばん上を**捨てる**。下にあった画面が見える。端末の「戻る」ボタンと同じ |

**なぜ文字を直接書かず `Routes.〇〇` を使うのか。** `navigate("calender_create")` のように
綴りを間違えても、文字はただの文字なのでコンパイラは気づかず、**実行して押した瞬間に落ちる**。
`Routes.CALENDAR_CREATE` なら、綴りを間違えた時点で「そんな名前は無い」とコンパイルエラーになる。
住所を 1 か所に書いておけば、行く側（`navigate`）と受ける側（`composable`）で食い違うこともない。

**大文字の名前**（`CALENDAR_CREATE`）は「変わらない値」の慣習（§1-⑧ とは別の、定数のための書き方）。
単語の区切りは `_`（アンダースコア）。

**履歴は積み木。** `navigate` で積み、`popBackStack` で 1 つ下ろす。
`[HOME] → [SETTING] → [CALENDAR_LIST] → [CALENDAR_CREATE]` の状態で `popBackStack()` すると
一覧（`CALENDAR_LIST`）に戻る。ログアウトで使う `popUpTo(…) { inclusive = true }` は
「そこまでまとめて下ろす」版（Step 22）。

### (120) `LazyColumn` の `item { }` と、`popBackStack(住所, inclusive = false)`

```kotlin
LazyColumn {
    item {                                   // 1 行だけ足す
        PersonalCalendarRow(onClick = { onCalendarClick(null) })
    }
    if (uiState.calendars.isEmpty()) {       // 中で if も使える
        item { Text("共有カレンダーはまだありません。") }
    } else {
        items(uiState.calendars, key = { calendar -> calendar.id }) { calendar ->
            CalendarRow(calendar = calendar, onClick = { onCalendarClick(calendar) })
        }
    }
}

onCalendarSelected = { navController.popBackStack(Routes.HOME, inclusive = false) }
```

2026-10-14、Step 33-B で記録。

**`item { }`（s が無い）と `items(リスト) { }`（s がある）。** `LazyColumn` の `{ }` の中では、
行の足し方が 2 つある。`items` はリストの 1 件ごとに行を作る（§3-(66)）。`item` は**決まった 1 行**を足す。
並べた順に上から描かれるので、`item` を先に書けば先頭に固定の行が出る。
`{ }` の中では `if` も使える。普通の Kotlin なので、条件によって足す行を変えられる。

**`popBackStack(住所, inclusive = false)`。** 引数なしの `popBackStack()` は 1 枚だけ下ろす（§3-(117)）。
住所を渡すと「**その画面が一番上に来るまで**まとめて下ろす」。

```
[HOME] → [SETTING] → [CALENDAR_LIST]
popBackStack()                              → [HOME] → [SETTING]          （設定画面に戻る）
popBackStack(Routes.HOME, inclusive = false) → [HOME]                     （ホームまで一気に戻る）
```

`inclusive`（インクルーシブ＝含める）は「指定した住所の画面**自身も**下ろすか」。
`false` なら HOME は残す（そこへ戻りたいので）。ログアウトの `popUpTo(HOME) { inclusive = true }`（Step 22）は
HOME **ごと**消して LOGIN を積む、という逆の使い方。

### (123) `DropdownMenuItem` の `leadingIcon` と `HorizontalDivider`

```kotlin
DropdownMenuItem(
    text = { Text("マイカレンダー") },
    leadingIcon = { CheckMark(visible = uiState.selectedCalendarId == null) },
    onClick = { viewModel.selectCalendar(null) },
)
HorizontalDivider()

@Composable
private fun CheckMark(visible: Boolean) {
    Text(if (visible) "✓" else "")
}
```

2026-10-22、Step 33-H で記録。§3-(107) の続き。

| 部分 | 意味 |
|---|---|
| `leadingIcon = { … }` | 項目の**左端**に置く小さな部品のスロット（§3-(83)）。`leading`（リーディング）＝「先頭の」。右端用の `trailingIcon` もある |
| `HorizontalDivider()` | **横の区切り線**を 1 本引く。`Horizontal`（ホリゾンタル）＝「横の」、`Divider`（ディバイダー）＝「仕切り」。メニューの中で「カレンダーを選ぶ」と「別の画面へ行く」の 2 種類を分けるのに使う |

**✓ が付かない行でも `leadingIcon` を渡す理由。** スロットを渡さない（`null`）と、その行は左端の場所ごと無くなり、
文字が左へ詰まる。✓ のある行とない行で文字の位置がずれてガタつく。
そこで**全部の行に `CheckMark` を置き、中身だけ `"✓"` と `""`（空の文字）で出し分ける**。
Step 24 で、選択中でない日にも `Color.Transparent` の `Surface` を置いて升目の大きさを揃えたのと同じ考え方。

`if (visible) "✓" else ""` は「値を返す `if`」（§5-(68)）。`else` を省略できないのはこのため。

**`== null` で判定してよい理由。** `selectedCalendarId` は「マイカレンダーなら `null`」と決めてあるので（33-H-1）、
`uiState.selectedCalendarId == null` がそのまま「マイカレンダーを表示中」の意味になる。

### (124) 住所に id を載せる — `"〇〇/{名前}"` と `"〇〇/$名前"`

```kotlin
const val CALENDAR_MEMBERS = "calendar_members/{calendarId}"          // ① 地図に書く「型」
fun calendarMembers(calendarId: String) = "calendar_members/$calendarId" // ② 実際に行く住所を作る
```

2026-10-23、Step 34-B で記録（Step 18-A の `SCHEDULE_DETAIL` / `scheduleDetail` から使っていた形）。

| 書き方 | 誰が使う | 意味 |
|---|---|---|
| `"calendar_members/{calendarId}"` | `composable(…)`（地図） | `{ }` は**穴**。「ここには何かの id が入る。その値を `calendarId` という名前で取っておいて」という型。中括弧はただの文字で、Kotlin の文法ではない |
| `"calendar_members/$calendarId"` | `navigate(…)`（行く側） | `$` は §6-㉖ の `${ }` の短縮形。変数の名前 1 つだけなら `{ }` を省ける。`calendarId` が `"abc"` なら `"calendar_members/abc"` になる |

**2 つの名前は揃える。** ① の `{ }` の中の名前は、受け取る頭脳が
`savedStateHandle["calendarId"]` と**同じ綴り**で取り出すときの名札（Step 18-B）。
② の `$` の後ろは**関数の引数の名前**。両方 `calendarId` にしておくと読みやすいが、
食い違って困るのは ① と `savedStateHandle[…]` の方。こちらは文字なのでコンパイラは見つけてくれない。

**載せられるのは文字だけ。** 住所は文字列なので、`Calendar` そのものは載せられない。
**id だけ載せ、行った先の画面が自分で読み直す**（詳細画面が `itemId` から予定を読んだのと同じ）。

### (129) `KeyboardOptions` と `enabled` — 入力欄に「どんなキーボードか」「今打てるか」を伝える

```kotlin
OutlinedTextField(
    ...,
    enabled = !isInviting,
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
)
```

2026-11-08、Step 35-E で記録（Phase 1 のサインアップ画面でも使っていたが、文法メモには未記載だった）。

| 書き方 | 読み方 | 何が起きるか |
|---|---|---|
| `enabled = 条件` | 「条件が『はい』のときだけ使える」 | 「いいえ」だと灰色になり、打てない／押せない。`Button` にも同じ名前の口がある |
| `!isInviting` | 「送っている途中**ではない**」（`!` は「〜ではない」。§5） | — |
| `KeyboardOptions(keyboardType = KeyboardType.Email)` | 「キーボードの設定。種類はメールアドレス用」 | `@` や `.com` が打ちやすいキーボードが出る |

💡 `keyboardType` は**キーボードの見た目を変えるだけ**で、打てる文字は制限しない。メールアドレスとして正しいかは確かめてくれないので、
中身の確認は ViewModel（または Firestore の検索結果）でする。
💡 仲間に `KeyboardType.Password`（サインアップ画面）、`KeyboardType.Number`（数字だけのキーボード）がある。

### (132) `BadgedBox` と `Badge` — 部品の角に小さな印を重ねる

```kotlin
BadgedBox(
    badge = {
        if (uiState.pendingInviteCount > 0) {
            Badge()
        }
    },
) {
    Text(" ▼")
}
```

2026-11-17、Step 36-D で記録。

| 書き方 | 読み方 | 意味 |
|---|---|---|
| `BadgedBox(badge = { … }) { 本体 }` | 「印付きの箱。印は `badge`、本体は後ろの `{ }`」 | badged（バッジド）は「バッジが付いた」。本体（▼）の**右上の角に**、`badge` の中身を重ねて描く |
| `Badge()` | 「印」 | 中身を書かないと**小さな赤い点**。`Badge { Text("3") }` と書くと数字入りの丸になる |
| `badge = { if (…) { Badge() } }` | 「条件が『はい』のときだけ印を描く」 | 条件が「いいえ」なら `badge` の中で何も描かれず、本体だけが出る |

**`{ }` が 2 つある形。** `badge = { }` は名前付きの引数、最後の `{ }` は**最後の引数のラムダは `( )` の外に出せる**決まり（§3-(83)）で外に出たもの。
`Scaffold(topBar = { … }) { 本体 }` と同じ形。

💡 色は `MaterialTheme.colorScheme.error`（赤）が自動で使われる。`Color.Red` を直書きしなくてよい（Step 16-D-3-d の色の決まりと同じ）。
💡 `if` を `BadgedBox` の**外**に書いて「点ありの版／無しの版」で部品ごと出し分けると、点が出た瞬間に ▼ の位置がずれることがある。
箱はいつも置いておき、**中の印だけ**出し分ける（Step 24 の「透明な `Surface` を置いたまま」と同じ考え方）。

### (133) `Button` と `OutlinedButton` — 目立たせたい方を塗りつぶす

```kotlin
Button(onClick = onAccept) { Text("承認") }
OutlinedButton(onClick = onDecline) { Text("拒否") }
```

2026-11-17、Step 36-E で記録。

| 部品 | 見た目 | 使いどころ |
|---|---|---|
| `Button` | 色で**塗りつぶした**ボタン | いちばん押してほしい操作（保存・承認） |
| `OutlinedButton`（アウトラインド） | **枠線だけ**のボタン | 2 番目の操作（拒否・キャンセル） |
| `TextButton` | 文字だけ | もっと控えめな操作（戻る・設定） |

使い方（`onClick` / `enabled` / 中身の `{ Text(…) }`）は 3 つとも同じ。違うのは見た目だけ。
並べたときに**どちらが主役かが一目で分かる**ように使い分ける。

### (145) `NavigationBar` と `NavigationBarItem` — 画面の下のタブ

```kotlin
NavigationBar {
    NavigationBarItem(
        selected = selected == MainTab.CALENDAR,
        onClick = { onTabSelected(MainTab.CALENDAR) },
        icon = { Text("📅") },
        label = { Text("カレンダー") },
    )
    // 2 つ目の NavigationBarItem …
}
```

2026-11-22、Step 47-E で記録。

| 部品 | 役割 |
|---|---|
| `NavigationBar`（ナビゲーションバー） | 画面の下の帯。中にタブを横に並べる |
| `NavigationBarItem` | タブ 1 つ。`selected`（選ばれているか）・`onClick`（押されたら）・`icon`（絵）・`label`（下の文字） |

- `selected` / `onClick` は `SegmentedButton`（Step 17・47-D）と**まったく同じ形**。今の値は外から渡し、押されたら呼び鈴を鳴らすだけ（§3-(76) 状態ホイスティング）
- `icon` は**必須**。アイコンの部品集（material-icons）はこのプロジェクトに入れていないので、「＋」ボタンや「▼」と同じく**文字（絵文字）**で描いている
- `Scaffold` の `bottomBar = { … }` に入れると、画面の下に固定される（`topBar` の下版。§3-(90)）

### (146) `navigate(住所) { popUpTo(住所); launchSingleTop = true }` — タブの行き来で履歴を積み上げない

```kotlin
navController.navigate(Routes.TASKS) {
    popUpTo(Routes.HOME)        // HOME より上の履歴を片付けてから行く（HOME 自身は残す）
    launchSingleTop = true      // もう一番上に TASKS がいるなら、もう 1 枚作らない
}
navController.popBackStack(Routes.HOME, inclusive = false)   // タスク → カレンダーは「戻る」
```

2026-11-22、Step 47-E で記録。

`navigate` は、ふつう**履歴の一番上に 1 枚積む**（本の上に本を重ねる）。タブを「カレンダー → タスク → カレンダー → タスク…」と
押すたびに積むと、端末の「戻る」を何度も押さないとアプリを閉じられなくなる。

| 書き方 | 意味 |
|---|---|
| `{ }`（navigate の後ろ） | 行き方の注文を書く場所（ラムダ。§1-⑤） |
| `popUpTo(Routes.HOME)` | HOME の**上**に積まれていたものを片付けてから行く。`inclusive = true` が無いので HOME は残る（§3-(120)、Step 22 との違い） |
| `launchSingleTop = true` | 行き先がすでに一番上なら作り直さない（タスクのタブを 2 回押しても 1 枚） |

結果、履歴はいつも `[HOME]` か `[HOME, TASKS]` のどちらか。タスク画面で「戻る」→ カレンダー、カレンダーで「戻る」→ アプリを閉じる。

### (148) チャット画面の部品 — `rememberLazyListState` / `LaunchedEffect(鍵)` / `animateScrollToItem` / `imePadding`

```kotlin
val listState = rememberLazyListState()                  // 一覧のスクロール位置を覚えておく係
LaunchedEffect(uiState.messages.size) {                  // 鍵（発言の数）が変わったときだけ中身が動く
    if (uiState.messages.isNotEmpty()) {
        listState.animateScrollToItem(uiState.messages.lastIndex)   // いちばん下まで、なめらかにスクロール
    }
}
LazyColumn(state = listState) { … }                      // 係を一覧に渡す
Modifier.imePadding()                                    // キーボードが出ている分だけ、下に余白を入れて押し上げる
```

2026-11-24、Step 49-D で記録。

| 書き方 | 意味 |
|---|---|
| `rememberLazyListState()` | 一覧が「今どこまでスクロールしているか」を覚えておく係。`LazyColumn(state = …)` に渡すと、外からスクロールを命令できる |
| `LaunchedEffect(鍵) { … }` | 画面を描いたときに 1 回、そのあとは**鍵の値が変わったときだけ**中身を動かす（Step 17-E-4 で `isSaved` を見て `onSaved()` を鳴らしたのと同じ道具。あのときの鍵は `isSaved`） |
| `animateScrollToItem(番号)` | その番号の行まで、なめらかにスクロールする。`suspend` なので `LaunchedEffect` の中から呼ぶ |
| `lastIndex` | 並びの最後の番号（件数 − 1）。番号は 0 から数えるため |
| `Modifier.imePadding()` | IME（アイエムイー＝キーボード）が出ている高さの分だけ余白を足す。入力欄がキーボードに隠れない |
| `Modifier.navigationBarsPadding()` | 画面の一番下の操作バー（ホームの横線）の分だけ余白を足す |

鍵を `messages.size` にしているので、**発言が増えたときだけ**下へスクロールする。入力欄に 1 文字打つたびに画面は描き直されるが、そのたびにスクロールはしない。

### (149) 長押しと確認ダイアログ — `combinedClickable` / `AlertDialog` / `Modifier.then`

```kotlin
Modifier.combinedClickable(onClick = {}, onLongClick = onLongPress)   // ふつうに押す・長押しを別々に受け取る
Modifier.widthIn(max = 280.dp).then(
    if (isMine) Modifier.combinedClickable(…) else Modifier           // 条件で飾りを足す／足さない
)
if (uiState.deleteTarget != null) {
    AlertDialog(
        onDismissRequest = onDismissDelete,                           // 外側・「戻る」で閉じようとした
        title = { Text("この発言を消しますか？") },
        text = { Text("…") },
        confirmButton = { TextButton(onClick = onConfirmDelete) { Text("消す") } },
        dismissButton = { TextButton(onClick = onDismissDelete) { Text("やめる") } },
    )
}
```

2026-11-24、Step 50-D で記録。

| 書き方 | 意味 |
|---|---|
| `combinedClickable(onClick, onLongClick)` | 「押す」と「長押し」を別々の呼び鈴で受け取れる飾り。`clickable` は押すだけ。押すのに用が無いときは `onClick = {}`（何もしない） |
| `.then(飾り)` | 飾りの鎖に、もう 1 つ飾りをつなぐ。`if` を式として使い（§5-㊳）、自分の発言なら長押し、違えば `Modifier`（何も足さない空の飾り）をつなぐ |
| `AlertDialog(…)` | 画面の上に重ねて出す確認の小窓。**描かれている間だけ出る**ので、`if` で出す・出さないを決める（画面が「開いている」を覚えるのではなく、頭脳の箱 `deleteTarget` を見る。§3-(76)） |
| `onDismissRequest` | 小窓の外を押した・端末の「戻る」を押したときに鳴る。ふつうは［やめる］と同じ呼び鈴を渡す |
| `confirmButton` / `dismissButton` | 右側の「する」ボタン／左側の「やめる」ボタン。中身は自分で `TextButton` を置く |

⚠️ `AlertDialog` は自分では閉じない。［消す］を押しても、頭脳が `deleteTarget = null` に戻すまで出たまま。
閉じ忘れると、消し終わったのにダイアログが残る（`confirmDelete` の `onSuccess` / `onFailure` の両方で `null` に戻しているのはこのため）。

### (154) 長い文字を 1 行で「…」と切る — `maxLines` / `overflow = TextOverflow.Ellipsis`（2026-11-30、Step 51-H-C で追記）

```kotlin
Text(
    row.title,
    maxLines = 1,                         // 何行まで出すか
    overflow = TextOverflow.Ellipsis,     // 入りきらないときの切り方：最後を「…」にする
    modifier = Modifier.weight(1f),       // 名前は残りの幅いっぱい（右の時刻のぶんを空けておく）
)
```

| 書き方 | 札 | 意味 |
|---|---|---|
| `maxLines = 1` | 〔箱〕に渡す値 | 文字が長くても 1 行までしか使わない。書かないと何行でも折り返す |
| `overflow = TextOverflow.Ellipsis` | `TextOverflow` は〔型〕、`Ellipsis` はその中の決まった値 | 入りきらない分を「…」にする。Ellipsis（イリプシス）＝英語で「省略記号」 |
| `Modifier.weight(1f)` | | 同じ `Row` の中の残りの幅を全部もらう（§3-(96)）。名前にこれを付けると、右端の時刻は自分の幅だけ取り、名前が長くても押し出されない |

💡 トーク一覧では、DM の名前がメールアドレスのままだと長く、時刻を右端から押し出してしまう。`weight(1f)` ＋ `maxLines = 1` ＋ `Ellipsis` の 3 つ組で「名前は縮む・時刻は必ず見える」にしている。

### (159) 画面の下からせり上がる小窓 `ModalBottomSheet`（2026-12-08、Step 53-F で追記）

```kotlin
if (uiState.isPickerOpen) {
    ModalBottomSheet(onDismissRequest = onClosePicker) {
        Text("貼る予定を選ぶ")
        // …一覧
    }
}
```

- `AlertDialog`（§3-(149)）の仲間で、真ん中ではなく**画面の下から**出る。選ぶものが多いときに向く
- `onDismissRequest` は「小窓の外を押した・下へスワイプした・端末の『戻る』」で鳴る。開く・閉じるは画面が持たず、頭脳の箱（`isPickerOpen`）を見るだけ（消す確認のダイアログと同じ）
- 実験中の部品なので `@OptIn(ExperimentalMaterial3Api::class)` が要る（§3-(90)）
- ⚠️ Preview では開かないので、中の行だけを別の Preview で並べて見る

### (161) 住所の「付けても付けなくてもよい欄」 `"chat_room/{calendarId}?attach={attachItemId}"`（2026-12-08、Step 53-G で追記）

```kotlin
const val CHAT_ROOM = "chat_room/{calendarId}?attach={attachItemId}"

fun chatRoom(calendarId: String, attachItemId: String? = null) =
    if (attachItemId == null) "chat_room/$calendarId" else "chat_room/$calendarId?attach=$attachItemId"

navArgument("attachItemId") {
    type = NavType.StringType
    nullable = true      // 無くてもよい
    defaultValue = null  // 無いときは null
}
```

| 部分 | 意味 |
|---|---|
| `/{calendarId}` | **必ず要る**欄（§3-(124)）。無いと着地できない |
| `?attach={attachItemId}` | `?` から後ろは**おまけの欄**。付けても付けなくても同じ画面に着地する。`attach` は住所に書く札、`{attachItemId}` は頭脳が受け取る名前 |
| `nullable = true` / `defaultValue = null` | おまけの欄の宣言。これが無いと「おまけ」にならず、付いていない住所で落ちる |

- 今までの `navigate(Routes.chatRoom(id))` は、引数の既定値（`= null`）のおかげで 1 文字も変えずに動く
- 頭脳は `savedStateHandle["attachItemId"]` で受け取る。付いていなければ `null`（§4-(87) の「無いのはバグではない」側。`checkNotNull` は使わない）
- ⚠️ `{ }` の中の名前は、`navArgument("…")` と `savedStateHandle["…"]` の 3 か所で同じ綴りにする（49-F で踏んだところ）

### (169) インターネットの画像を出す `AsyncImage`（Coil）（2026-12-18、Step 58-C で追記）

```kotlin
AsyncImage(
    model = photo,                       // URL の文字・ByteArray など
    contentDescription = null,
    contentScale = ContentScale.Crop,    // 枠に合わせて真ん中を切り抜く
    modifier = Modifier.fillMaxSize(),
)
```

| 部品 | 意味 |
|---|---|
| Coil（コイル） | 画像を読み込んで出す部品集（`io.coil-kt.coil3`）。読み込み中・失敗・端末への一時保存を代わりにやってくれる |
| `model` | 何を出すか。Storage の URL（文字）でも、選んだばかりの写真の中身（`ByteArray`）でもよい |
| `contentScale = ContentScale.Crop` | 縦長・横長の写真を、ゆがめずに枠いっぱいに切り抜く |
| `coil-network-okhttp` | インターネットから取ってくる係。これを入れないと URL の画像が出ない（エラーも出ず真っ白） |

`Image(…)` はアプリに入っている絵（`painterResource`）を出す部品で、ネットの画像は出せない。だから Coil を使う。

### (174) 何番目かも一緒にもらう `itemsIndexed(並び) { index, 1 つ分 -> }`（2026-12-18、Step 60 で追記）

```kotlin
itemsIndexed(uiState.messages, key = { _, message -> message.id }) { index, message ->
    val showHeader = index == 0 || uiState.messages[index - 1].senderUid != message.senderUid
}
```

| 部品 | 意味 |
|---|---|
| `items(並び) { 1 つ分 -> }`（今まで） | 1 つずつ描く。何番目かは分からない |
| `itemsIndexed(並び) { index, 1 つ分 -> }` | 何番目か（`index`。0 から数える）も一緒にくれる |
| `key = { _, message -> message.id }` | 目印の決め方。`itemsIndexed` は 2 つ（番号と 1 つ分）を渡してくるので、使わない番号は `_`（受け取るけど使わない印）にする |
| `並び[index - 1]` | 1 つ前のもの。`index` が 0 のときは -1 になって落ちるので、先に `index == 0 ||` で止める（§4-(122) の `||` は左が「はい」なら右を見ない） |

### (175) アプリ全体のフォントを変える — `GoogleFont` / `FontFamily` / `Typography`（2026-12-18、Step 61 で追記）

```kotlin
private val fontProvider = GoogleFont.Provider(providerAuthority = "…", providerPackage = "…", certificates = R.array.…)
private val mPlusRounded = GoogleFont("M PLUS Rounded 1c")
val KotonowaFontFamily = FontFamily(
    Font(googleFont = mPlusRounded, fontProvider = fontProvider, weight = FontWeight.Normal),
)
private val base = Typography()
val Typography = Typography(
    bodyLarge = base.bodyLarge.copy(fontFamily = KotonowaFontFamily),
)
```

| 部品 | 意味 |
|---|---|
| `GoogleFont.Provider(…)` | フォントを**届けてくれる係**（Google Play 開発者サービス）の連絡先。`.` は「〜の」で、「GoogleFont の Provider」という〔型〕 |
| `certificates = R.array.…` | 係が本物か確かめる**身分証明書**の置き場所（`res/values/font_certs.xml`）。`R.array` は「res の中の配列」（`R.string` と同じ仲間。§1 の 98 行目の表） |
| `GoogleFont("名前")` | 取り寄せるフォントの名前。Google Fonts のサイトの表記どおりに書く。違ってもビルドは通り、**エラーも出ず標準フォントのまま**になる |
| `Font(googleFont = …, fontProvider = …, weight = …)` | 「このフォントを・この係から・この太さで」の 1 本。`import` は `androidx.compose.ui.text.googlefonts.Font`（同じ名前の別物 `…text.font.Font` はアプリに入れたファイル用） |
| `FontFamily(1 本, 2 本, …)` | 太さ違いを**一家**にまとめる。`FontWeight.Bold` の文字を描くとき、一家の中から Bold の 1 本を選んでくれる。入れていない太さは近いものを機械的に太らせて代用する |
| `Typography()` | Material3 が決めている**文字の種類 15 個**（`titleLarge` / `bodyMedium` / `labelSmall` など）の既定のまとまり。画面の `MaterialTheme.typography.bodyMedium` はここから来る |
| `base.bodyLarge.copy(fontFamily = …)` | 既定の `bodyLarge`（大きさ・行間・太さ）を写して、**フォントだけ替える**（§7-㉗ の `copy`）。書かなかった大きさなどはそのまま |

**ダウンロード式の動き。** 初めて画面を描くとき、係にフォントを頼む。届くまでの一瞬は標準フォントで描き、届いたら描き直す。
電波が無い・Google Play 開発者サービスが無い端末では標準フォントのまま（落ちない）。一度届いたフォントは端末に残るので、2 回目からはすぐ出る。

**`Typography` が 2 回出てくる。** `val Typography = Typography(…)` の左は**自分で付けた〔箱〕の名前**、右は Material3 の〔型〕の名前（`( )` で値を作る）。
同じ綴りだが別物で、`Theme.kt` の `typography = Typography` は左の〔箱〕を渡している（`=` の左の `typography` は小文字で、`MaterialTheme` の引数の名前）。

### (176) アプリ全体の色を決める — `Color(0xFF…)` / `lightColorScheme` / `dynamicColor`（2026-12-18、Step 62 で追記）

```kotlin
val LightPrimary = Color(0xFFB05A6E)                       // Color.kt：色を 1 つ作って〔箱〕に入れる
private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,                                // 役割 = 色
)
fun KotonowaTheme(darkTheme: Boolean = isSystemInDarkTheme(), dynamicColor: Boolean = false, …)
```

| 部品 | 意味 |
|---|---|
| `0xFFB05A6E` | 色を表す**数**。`0x` は「ここから 16 進数（0〜9 と A〜F で数える数）」の合図。続く 8 文字は 2 文字ずつ「不透明さ・赤・緑・青」。`FF` は「まったく透けない」で、残りの `B05A6E` が Web でよく見る色コード `#B05A6E` と同じ |
| `Color(0xFF…)` | その数から画面の色を作る。§3-(115) の `Color(hex.toColorInt())` は「文字の色コード」から作る版で、こちらは数を直接書く版 |
| `lightColorScheme(primary = …, …)` | Material3 の**色の役割**（主役 `primary`・背景 `background`・面 `surface` など）に、色を割り当てた一覧表。画面の `MaterialTheme.colorScheme.primary` はここから来る。`darkColorScheme` はダークモード用 |
| `on〇〇` | 「〇〇の上に乗せる文字の色」。背景と文字は必ずペアで使う（Step 16-D-3-d） |
| `〇〇Container` | 〇〇より**うすい**版。吹き出しやバッジのように面積の広いところに使う |
| `isSystemInDarkTheme()` | 端末がダークモードかを調べる〔係〕。既定値（§7-(57)）に書いてあるので、呼ぶ側は省略できる |
| `dynamicColor` | Android 12 以上で**壁紙から色を取る**仕組み（Dynamic Color）を使うか。`true` だと端末ごとに色が変わり、`lightColorScheme` で決めた色は使われない |

**左右の名前。** `primary = LightPrimary` の左は `lightColorScheme` の**引数の名前**（Material3 が決めた役割）、右は Color.kt で作った〔箱〕。
左右を取り違えてもどちらも `Color` なので**ビルドが通る**（Step 19-D の 3 行と同じ）。たとえば `onPrimary = LightPrimary` にすると、ボタンの文字がボタンと同じ色になって見えなくなる。


### (177) 時計の帯・ナビゲーションの帯をよける `systemBarsPadding()`（2026-12-18、Step 63-A で追記）

```kotlin
LoginContent(modifier = modifier.systemBarsPadding())
```

| 部品 | 意味 |
|---|---|
| `enableEdgeToEdge()`（`MainActivity`） | アプリの絵を画面の**端から端まで**描く設定。上の時計の帯（ステータスバー）と下のナビゲーションの帯の**裏側**にも描くので、何もしないと文字が帯に隠れる |
| `Modifier.systemBarsPadding()` | 2 つの帯の分だけ内側に余白を空ける（`padding` の仲間。§3-(96)）。帯の高さは端末ごとに違うので、数（dp）ではなくこれで空ける |
| `Scaffold` / `TopAppBar` / `NavigationBar` | 自分で帯の分の余白を空けてくれる。だから `Scaffold` のある画面には `systemBarsPadding()` は要らない |

⚠️ **余白は 1 回だけ空ける。** 外側（`MainActivity` の `Scaffold`）と内側（各画面の `Scaffold`）の両方で空けると、上に大きな空白・下のタブが分厚くなる（Step 63-A で直した）。
`modifier.systemBarsPadding()` の `.` は「〜に、さらに」。外から受け取った `modifier` に余白を**足した**ものを渡す（§3 の Modifier の鎖）。

### (178) 決まった型に「色の名前」を後から生やす `val ColorScheme.sunday: Color get() = …`（2026-12-18、Step 63-B で追記）

```kotlin
val ColorScheme.sunday: Color
    get() = error
// 使う側
color = MaterialTheme.colorScheme.sunday
```

| 部品 | 意味 |
|---|---|
| `val 型.名前: 型 get() = …` | **拡張プロパティ**。§1-㊱ の拡張関数（`Instant.toTimeText()`）の「`( )` の無い版」。読むたびに `get()` の右が計算される（§4-(135)） |
| `get() = error` | `{ }` の中と同じく、`ColorScheme` が「本人」（§1-㊲ の `this`）。`error` は本人の `error`（エラーの赤） |
| `background.luminance()` | 色の明るさ（0＝真っ黒〜1＝真っ白）。背景が 0.5 より暗ければ暗いテーマと判断している |
| `DateTimeFormatter.ofPattern("M月d日(E)", Locale.JAPAN)` | 2 つ目の `Locale.JAPAN` は「日本語で」。省くと端末の言語に合わせ、英語の端末では `(Fri)` になる（§4-(67) の続き） |

### (179) 画面からはみ出す縦長の中身をスクロールさせる `Modifier.verticalScroll(rememberScrollState())`（2026-12-18、Step 65-B で追記）

`Column` は、中身が画面より長くても**はみ出した分を切り捨てる**だけで、自分ではスクロールしない。
Step 65-B で作成画面に「カレンダーの印」の行（3 段）を足したら、［保存］が画面の下に押し出されて押せなくなった。

```kotlin
Column(
    modifier = modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())   // 縦に指でずらせるようにする
        .padding(16.dp),
)
```

| 書き方 | 読み方 | 意味 |
|---|---|---|
| `rememberScrollState()` | 「スクロールの位置を覚えておく箱」 | 今どこまでずらしたかを覚える〔箱〕。`remember` なので描き直しても位置が戻らない |
| `.verticalScroll(箱)` | 「その箱を使って縦にずらせる」 | 中身が長ければ指でずらせる |

- **`LazyColumn` との違い：** `LazyColumn` は「見えている分だけ描く」ので、件数が多い・決まっていない一覧向け（§3 の一覧）。作成画面のように**部品の数が決まっている入力欄の並び**は `Column` ＋ `verticalScroll` でよい
- ⚠️ 順番：`.padding` より**前**に `.verticalScroll` を置くと、余白ごとずれる（余白も中身の一部になる）。後ろに置くと、スクロールしても外枠の余白は動かない。ここでは前に置いている
- ⚠️ `verticalScroll` の中に `LazyColumn` を入れると「高さが無限」でエラーになる。片方だけにする

### (183) 角を 1 つずつ決める `RoundedCornerShape(topStart = …, …)` ／ 丸いアイコンのボタン `FilledIconButton`（2026-12-21、Step 68 で追記）

**① 吹き出しの「しっぽ」**

```kotlin
private val MY_BUBBLE_SHAPE = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 4.dp, bottomStart = 16.dp)
```

| 書き方 | 意味 |
|---|---|
| `RoundedCornerShape(16.dp)` | 4 つの角を全部同じ丸みに |
| `RoundedCornerShape(topStart = …, topEnd = …, bottomEnd = …, bottomStart = …)` | 角を 1 つずつ。**Start は「書き始めの側」**（日本語・英語なら左）、End はその反対（右） |

- 名前を付けずに 4 つ並べると、順番は「左上・右上・**右下・左下**」（時計回り）。下の 2 つを取り違えやすいので、名前付き引数（§1-(78)）で書く
- 1 つだけ小さい角にすると、その角が吹き出しの「出どころ」に見える。自分は右下、相手はアイコンのある左上

**② 丸い矢印のボタン**

```kotlin
FilledIconButton(onClick = onSend, enabled = …) { Text("➤") }
```

- `Button` は横長の文字ボタン、`FilledIconButton` は**色で塗った丸いボタン**（中身はふつうアイコン 1 つ）。押せないとき（`enabled = false`）は自動で灰色になる
- アイコンの部品集を入れていないので、中身は絵文字・記号の `Text` で描いている（下のタブと同じ）

**③ 2 つの部品を、下の端をそろえて横に並べる**

```kotlin
Row(verticalAlignment = Alignment.Bottom) { TimeText(…); BubbleBody(…) }
```

- `Row` の中は**書いた順に左から**並ぶ。自分の発言は「時刻 → 吹き出し」、相手は「吹き出し → 時刻」と順番を入れ替えるだけで、時刻がいつも内側に来る

### (184) 線の絵・塗りの絵のアイコン `Icon(Icons.Filled.〇〇 / Icons.Outlined.〇〇, contentDescription = …)`（2026-12-21、Step 69 で追記）

下のタブの絵を、絵文字から Material Icons（Google の決まったアイコン集）に替えた。依存 `material-icons-extended` を足すと `Icons.〇〇.名前` で使える。

```kotlin
Icon(
    if (selected == MainTab.CALENDAR) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth,
    contentDescription = null,
)
```

| 書き方 | 意味 |
|---|---|
| `Icons.Filled.名前` | 塗りつぶしの絵。選ばれているときに使う |
| `Icons.Outlined.名前` | 線だけの絵。選ばれていないときに使う。名前が少し違うものがある（`ChatBubble` ↔ `ChatBubbleOutline`） |
| `Icon(絵, contentDescription = 説明)` | 絵を描く部品。**色は周りから受け取る**（`Text` と同じ）。絵文字と違ってテーマの色で塗られる |
| `contentDescription` | 画面の読み上げ機能が読む説明。すぐそばに同じ意味の文字があるなら `null`（二重に読まれないように） |

- 絵文字はスマホの機種ごとに絵が違い、色も変えられない。`Icon` はどの機種でも同じ形で、テーマの色に従う
- 各絵は `import androidx.compose.material.icons.filled.CalendarMonth` のように 1 つずつ取り込む（Android Studio の Alt+Enter で入る）

### (189) 入力欄の右の部品 `trailingIcon` ／ キーボードの「検索」`ImeAction.Search` と `KeyboardActions(onSearch = { })`（2026-12-31、Step 81-D-2 で追記）

```kotlin
OutlinedTextField(
    leadingIcon = { Icon(…) },                                        // 左の絵（81-D-1）
    trailingIcon = { IconButton(onClick = onPlaceSearch) { Icon(…) } }, // 右の部品
    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
    keyboardActions = KeyboardActions(onSearch = { onPlaceSearch() }),
)
```

| 部分 | 読み方 |
|---|---|
| `trailingIcon = { … }` | 欄の**右端**に置く部品（スロット。§3-(83)）。`trailing`（トレイリング）＝後ろ側。左は `leadingIcon` |
| `ImeAction.Search` | キーボードの右下のボタンを「検索」（🔍）にする（§3-(129) の `KeyboardOptions` に足す項目） |
| `KeyboardActions(onSearch = { … })` | そのボタンが押されたときにすること |

⚠️ `onClick = onPlaceSearch`（`( )` なし）と `onSearch = { onPlaceSearch() }`（`{ }` で包んで `( )` あり）で書き方が違う。
`onClick` は型が `() -> Unit` で呼び鈴と同じ形なので**そのまま渡せる**（§1-(78) の①）。`onSearch` は Compose から「どのキーか」の情報を 1 つ受け取る形なので、`{ }` で包んで受け流し、中で鳴らす（①と②の違い）。

### (190) アプリの中に地図を出す `GoogleMap(cameraPositionState = …, onMapClick = { latLng -> })` ／ 画面いっぱいの小窓 `Dialog(properties = DialogProperties(usePlatformDefaultWidth = false))`（2026-12-31、Step 81-D-3 で追記）

```kotlin
val cameraPositionState = rememberCameraPositionState {
    position = CameraPosition.fromLatLngZoom(LatLng(35.681, 139.767), 11f)
}
GoogleMap(
    cameraPositionState = cameraPositionState,
    onMapClick = { latLng -> onPointChange(latLng.latitude, latLng.longitude) },
) {
    Marker(state = rememberUpdatedMarkerState(position = pin))
}
```

| 部分 | 読み方 |
|---|---|
| `LatLng(緯度, 経度)` | Google の地図の部品が使う「緯度・経度の組」の〔型〕。このアプリの `Place` とは別物（地図の部品の都合で決まった形） |
| `rememberCameraPositionState { position = … }` | 地図の**カメラ**（どこを・どれだけ寄って映すか）を覚えておく箱。`{ }` は**最初の 1 回だけ**動く（あとは指で動かした位置を覚える） |
| `CameraPosition.fromLatLngZoom(場所, 寄り具合)` | 「この場所を真ん中に、この寄り具合で」。寄り具合は数が大きいほど近い（11 ≒ 市、16 ≒ 駅のまわり） |
| `GoogleMap(…) { … }` | 地図そのもの。最後の `{ }` の中に、地図の**上に乗せる物**（ピンなど）を書く（スロット。§3-(83)） |
| `onMapClick = { latLng -> … }` | 地図が押されたら、押された所（`LatLng`）を受け取ってすること（§1-(78) の②） |
| `Marker(state = rememberUpdatedMarkerState(position = 場所))` | ピン。`Updated` の付いた版は、`position` が変わるたびにピンを動かす |

`Dialog(onDismissRequest = …)` は、今の画面の上に別の窓を重ねる部品（`AlertDialog` の中身を自分で描く版）。既定では端の余白が残るので、
`DialogProperties(usePlatformDefaultWidth = false)` で「Android の既定の幅を使わない」＝画面いっぱいにする。

**詳細画面の小さな地図（Step 81-E）**は、`uiSettings = MapUiSettings(scrollGesturesEnabled = false, zoomGesturesEnabled = false, …)` で指の操作を全部止めている。
スクロールする画面の中に動く地図を置くと、上下に動かしたつもりの指を地図が横取りして、画面が動かせなくなるため。

💡 地図の表示には 81-A の API キーが要る。キーが違うと、地図の所が**灰色の四角**になり、Logcat に `Authorization failure` と出る。


### (192) 前の画面の上に重ねて出す行き先 `dialog(route) { }` ／ 関数の中に置く小さな関数 `fun`（2026-12-31、Step 84-A で追記）

**`dialog(…)` は `composable(…)` の仲間。** どちらも NavHost に「この住所に来たら、これを描く」と登録する書き方だが、

| | `composable(住所) { }` | `dialog(住所) { }` |
|---|---|---|
| 前の画面 | 隠れる（入れ替わる） | **後ろに見えたまま**（上に重なる） |
| たとえ | 紙をめくって次のページへ | 机の紙の上に付箋を 1 枚貼る |
| 「戻る」 | 前のページに戻る | 付箋をはがす（`popBackStack()`） |

住所の欄（`navArgument`）や、頭脳（`hiltViewModel()`）が欄を `SavedStateHandle` で受け取る仕組みは `composable` とまったく同じ（§3-(124)）。
だから Step 84 の小窓は、住所の欄の名前（`itemId` / `date`）を作成・編集画面とそろえるだけで、**同じ頭脳 `ScheduleEditViewModel` をそのまま使える**。
`dialogProperties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)` は §3-(190) と同じく「画面いっぱいに広げる」設定（後半は「時計やナビの帯の下まで広げる」）。

**関数の中に `fun` を書ける。** `CalendarScreen` の中の `fun rowCanEdit(item: ScheduleItem): Boolean { … }` のように、関数の中に小さな関数を置くと、
その画面の中でだけ使える係になる（外からは見えない）。周りの箱（`uiState` など）をそのまま読めるので、引数に渡し直さなくてよい。
Step 84 では「行を書き換えてよいか」を、行のチェック（Step 38）と長押しの 2 か所で使うため、`when` を 1 か所にまとめた（2 か所に写すと、片方だけ直し忘れる）。


### (193) 時間割を描く道具 — `BoxWithConstraints` ／ `Modifier.offset(x, y)` ／ `drawBehind { drawLine(…) }` ／ `pointerInput { detectTapGestures(onLongPress = { offset -> }) }` ／ `enum.entries`（2026-12-31、Step 85 で追記）

Step 85 の週・日の時間割（`TimeGrid.kt`）は、ふつうの「縦に並べる・横に並べる」では作れない。予定の帯を**好きな高さ・好きな横位置**に置く必要があるため。

| 道具 | 何をするか | 時間割での使い方 |
|---|---|---|
| `BoxWithConstraints { maxWidth }` | 中で「自分に使える幅・高さ」を知れる `Box` | 列の幅 `maxWidth` を重なりの数で割って、帯 1 本の幅にする |
| `Modifier.offset(x = …, y = …)` | 本来の場所から、指定した分だけずらして置く | 10:30 の予定なら、上から `1 時間の高さ × 10.5` の所へ |
| `drawBehind { drawLine(色, 始点, 終点) }` | 部品の後ろに、線や図形を直接描く | 1 時間ごとの横線（部品を 24 個置くより軽い） |
| `pointerInput(…) { detectTapGestures(onLongPress = { offset -> }) }` | 押した**場所**（`offset`）まで受け取れる押し方の受付 | 押した高さ `offset.y` を 1 時間の高さで割って、何時の所かを出す |
| `CalendarViewMode.entries` | enum の仲間を全部、並びで取り出す | 「月・週・日」のボタンを、enum の順に 3 つ作る |

`combinedClickable`（§3-(149)）は「押された／長押しされた」しか分からない。**どこを押したか**が要るときは `pointerInput` を使う。
帯（子）にも `combinedClickable` が付いているので、帯の上を長押ししたときは帯の係が先に受け取り、列（親）の「空きを長押し」には届かない。

**`Dp` どうしの計算。** `HOUR_HEIGHT * 10.5f` や `maxWidth / 2` のように、`dp` の値はそのまま掛け算・割り算できる（答えも `dp`）。
`drawBehind` の中だけは画面の点（px）で描くので、`HOUR_HEIGHT.toPx()` で点の数に直してから使う。

## §4 その他

### ⑮ `?:` — エルビス演算子

```kotlin
error.message ?: "ログインに失敗しました"
```

「左が `null`（＝中身なし）だったら、右を使う」という意味。**最後の受け皿**。

### ㊼ `< >` — 「中身は何か」を指定する記号

`Result` は「成功か失敗かを包む封筒」（⑳）。でも封筒だけでは「中に何が入るか」が決まらない。
それを指定するのが `< >`（山カッコ）。

| 書き方 | 意味 |
|---|---|
| `Result<ScheduleItem>` | 成功したら **`ScheduleItem` が 1 件**入っている封筒 |
| `Result<Unit>` | 成功しても**中身は無い**封筒（㊶） |
| `List<ScheduleItem>` | `ScheduleItem` が**順番に並んだ列** |
| `Map<String, Any?>` | 名札が `String`、中身が `Any?` の辞書（㉟。2 つ要るので `,` で区切る） |
| `Flow<List<ScheduleItem>>` | `List<ScheduleItem>` が何度も流れてくる管（§2-㉝） |

**箱と中身を別々に指定する**仕組み。「入れ物の設計図」に「中身の設計図」を差し込んでいる。
だから `Result` だけでは書けず、必ず `< >` が要る。

💡 `Flow<List<ScheduleItem>>` のように二重にもなる。「管の中を流れるのはリストで、
リストの中身は `ScheduleItem`」と**内側から**読む。`>>` はカッコが 2 つ閉じているだけ。

⚠️ ここで宣言した中身の型と、実際に入れるものは対応している。
`Result<ScheduleItem>` の関数で `Result.success(Unit)` と書くとコンパイルエラーになる。

### (54) `return@ラベル` — ラムダだけを抜ける

㊵ の `return` は「**この関数の答えはこれ**」だった。ではラムダ（§1-⑥）の中で
「ここで打ち切りたい」ときはどう書くか。

```kotlin
.addSnapshotListener { snapshot, error ->
    if (error != null) {
        close(error)
        return@addSnapshotListener   // ← このラムダだけを抜ける
    }
    // エラーが無いときだけ、ここから下へ進む
}
```

`return` とだけ書くと「**外側の関数から抜ける**」意味になってしまうため、
`@` のうしろに「**どこを抜けるか**」を書いて区別する。これを**ラベル**という。

- `@` のうしろに書くのは、**そのラムダを渡した命令の名前**（`addSnapshotListener`）
- 読み方は「`addSnapshotListener` **に対して** return」

💡 この「異常なら早めに切り上げて、下は正常系だけにする」書き方を**ガード節**という。
`if` の入れ子が深くならず読みやすい。

⚠️ 打ち切る処理（`close` など）を書いても、`return@` を忘れると**下の行も実行される**。セットで書く。

### (59) `>` の直後の `=` — スペースが意味を変える唯一の場面

Kotlin は普通、スペースの有無で意味が変わらない。`a=b` も `a = b` も同じ。
**例外は「記号どうしが隣り合うとき」**で、2文字が合体して別の記号になる。

```kotlin
val uiState: StateFlow<CalendarUiState>=_uiState.asStateFlow()   // ❌
val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow() // ✅
```

❌ の方は `>` と `=` が **`>=`（以上、§5-(53)）** として読まれ、こうなる。

```
Syntax error: Expecting a '>'.        → '>' が必要です（< > が閉じていない）
Property must be initialized...       → 中身が決まらないので連鎖して出る
```

⚠️ **エラーが3つ出ても原因は1箇所**ということがよくある。上から順に、
**最初のエラーだけ**を見て直すのが早い。

💡 `< >`（§4-㊼）付きの型を書いた直後に `=` を置くときは必ずスペースを空ける。
**Ctrl + Alt + L**（Reformat Code）で自動的に正しくなる。

### (80) `isBlank()` / `ifBlank { }` — 「空っぽ」の判定

`""`（何も無い）と `"   "`（空白だけ）は、人から見ればどちらも「未入力」。
だが `""` と `"   "` は**別の文字列**なので、`== ""` で比べると空白入力を見逃す。

| 書き方 | 意味 |
|---|---|
| `text.isEmpty()` | 長さが 0 か（`""` だけが該当） |
| `text.isBlank()` | **空か、空白・改行だけか**（`""` も `"   "` も該当） |

`blank`（ブランク＝白紙）。**人の入力を見るときは `isBlank()`** を使う。

```kotlin
if (state.title.isBlank()) { /* 未入力として扱う */ }
```

**`ifBlank { }` は「空っぽだったら代わりにこれ」。**

```kotlin
description = state.description.ifBlank { null }
```

読み下すと「メモが**空っぽなら** `null`、**何か入っていればそのまま**」。
`{ }` の中（§1-⑥）が、空っぽだったときの代わりの値になる。

**なぜ `null` に変換するのか。** `ScheduleItem.description` は `String?`（§4-⑯）で
「メモ無し」を `null` で表す設計。`""` のまま保存すると、Firestore に
「中身が空の文字列」という**もう一つの『無し』**が生まれ、判定が 2 通りになる。
**入口で 1 つに揃えておく。**

💡 `?:`（⑮）と似ているが対象が違う。`?:` は **null** のときの受け皿、
`ifBlank` は **空文字・空白** のときの受け皿。

### ⑯ `?` — null（ヌル）かもしれない印

`String?` は「文字列、または中身なし」。`String` は「必ず文字列が入っている」。
Kotlin は中身なしの可能性を型で区別するので、うっかりアクセスして落ちるのを防げる。

### ㊻ `?.` — 「あれば、その〜」（セーフコール）

```kotlin
getDate("updatedAt")?.toInstant()
```

②の `.`（「〜の」）に `?` が付いた形。読み方は「**あれば、その〜**」。

- 左が中身を持っていれば → 右を実行する
- 左が `null` なら → **右を実行せず、全体が `null` になる**

`null` に対して `.toInstant()` を呼ぶと落ちる。かといって毎回 `if` で確かめるのは面倒。
`?.` は「中身があるときだけ先へ進む」を 1 文字で書ける。

⑮の `?:` と繋げるのが定石。

```kotlin
val updatedAt = getDate("updatedAt")?.toInstant()
    ?: throw IllegalStateException("updatedAt が無い")
```

読み下すと「日時として取り、**あれば** Instant に変換し、**それが無ければ**例外を投げる」。

| 記号 | 読み方 | やること |
|---|---|---|
| `?.` | 「あれば、その〜」 | null なら先へ進まず null を返す |
| `?:` | 「〜が無ければ」 | null だったときの代わりを出す |

### (61) `java.time` — 日時の型の使い分け

日時には**種類がいくつもある**。「情報をどこまで持っているか」が違う。

| 型 | 持っている情報 | 例 | たとえ |
|---|---|---|---|
| `Instant` | **世界共通の時刻の一点** | 2026-08-01T15:00:00Z | 「地球上のこの瞬間」 |
| `LocalDate` | 日付だけ | 2026-08-01 | **カレンダーの升目**。何時かは言っていない |
| `LocalTime` | 時刻だけ | 14:00 | **時計の針**。何月何日かは言っていない |
| `LocalDateTime` | 日付＋時刻 | 2026-08-01 00:00 | 壁掛け時計。**どこの国かは言っていない** |
| `ZonedDateTime` | 日付＋時刻＋**場所** | 2026-08-01 00:00 +09:00 | 「日本時間の8月1日0時」 |
| `ZoneId` | タイムゾーンそのもの | Asia/Tokyo | 「どこの国の時計か」 |
| `YearMonth` | 年と月だけ | 2026-08 | 「今月」 |

**なぜ分かれているのか。** 「8月1日 0:00」は**世界共通の瞬間ではない**。
日本の 0:00 とロンドンの 0:00 は 9 時間ずれた別の瞬間。
だから `LocalDateTime` のままでは「いつ」が決まらず、`Instant` に変換できない。
**タイムゾーンを当てて初めて一点に定まる。**

```kotlin
val zone = ZoneId.systemDefault()                    // 端末のタイムゾーン
val month = YearMonth.now(zone)                      // 2026-08
val from = month.atDay(1).atStartOfDay(zone).toInstant()
```

| 書いたところまで | 手に持っているもの |
|---|---|
| `YearMonth.now(zone)` | 2026-08（年と月） |
| `.atDay(1)` | 2026-08-01（`LocalDate`。at day＝その日の） |
| `.atStartOfDay(zone)` | 2026-08-01 00:00 +09:00（`ZonedDateTime`。start of day＝その日の始まり） |
| `.toInstant()` | 世界共通の時刻（`Instant`） |

`.plusMonths(1)` は「1か月足す」＝翌月にずらす（`plus`＝足す）。

**逆方向：入力から `Instant` を組み立てる。**

画面で選ぶのは「日付」と「時刻」の 2 つ（`LocalDate` と `LocalTime`）。
保存するのは `Instant`。**足りない情報を足しながら 3 段階で登っていく。**

```kotlin
startDate.atTime(startTime).atZone(ZoneId.systemDefault()).toInstant()
```

| 書いたところまで | 手に持っているもの | 足された情報 |
|---|---|---|
| `startDate` | 2026-08-17（`LocalDate`） | — |
| `.atTime(startTime)` | 2026-08-17 15:00（`LocalDateTime`） | **何時か** |
| `.atZone(zone)` | 2026-08-17 15:00 +09:00（`ZonedDateTime`） | **どこの国の時計か** |
| `.toInstant()` | 世界共通の時刻（`Instant`） | — |

`atTime`（at time＝その時刻の）は `atDay`（その日の）と同じ形の命令。
**タイムゾーンを当てるまで `Instant` にはできない**——「日本の 15 時」と
「ロンドンの 15 時」は別の瞬間だから（この節の冒頭の説明どおり）。

**`LocalTime` の決まった値**

| 書き方 | 中身 |
|---|---|
| `LocalTime.MIN` | `00:00`（その日のいちばん早い時刻） |
| `LocalTime.MAX` | `23:59:59.999999999`（いちばん遅い時刻） |
| `LocalTime.of(23, 59)` | `23:59`（時と分を指定して作る） |

全部大文字（§5-㉓）なので中身の変わらない定数。「終日」の開始に `MIN` を使うと
`00:00` が入り、その日の先頭に並ぶ。`MAX` は秒以下が半端なので、
`23:59` が欲しいときは `LocalTime.of(23, 59)` の方が素直。

💡 **アプリの中では常に `Instant` で持ち、表示するときだけタイムゾーンを当てる**のが定石
（`ScheduleItem.kt:12` のコメントがこれ）。国をまたいでも予定の時刻がずれない。

💡 minSdk 26 なのでそのまま使える（古い Android 向けの desugaring 設定は不要）。

**時間を足す・引く。**

```kotlin
Instant.now().plus(1, ChronoUnit.HOURS)   // 1 時間後
```

`plus(数, 単位)` の形で、単位は `ChronoUnit`（クロノユニット＝時間の単位）から選ぶ
（`MINUTES` / `HOURS` / `DAYS` など）。

⚠️ **`Instant` には月・年の単位が使えない。** 月は 28〜31 日と長さがバラバラで、
「世界共通の時刻の一点」だけでは何日足せばよいか決まらないため。
月単位でずらしたいときは `YearMonth` や `LocalDate` の `.plusMonths(1)` を使う。

**`truncatedTo(単位)` — その単位より下を切り捨てる。**

```kotlin
LocalTime.now()                              // 14:23:47.512（秒もミリ秒も入っている）
LocalTime.now().truncatedTo(ChronoUnit.HOURS) // 14:00
```

`truncate`（トランケート＝切り詰める）＋ `to`（〜まで）＝「**この単位まで残して、下は捨てる**」。
四捨五入ではなく**切り捨て**なので、14:59 でも 14:00 になる。

**なぜ要るのか。** `LocalTime.now()` は秒やナノ秒まで持っている。そのまま予定の時刻にすると
「14:23:47 開始」という不自然な値になり、画面には `14:23` としか出ないのに保存される値だけ
半端になる。**入力の既定値には、切り捨ててから使う。**

💡 `.plusHours(1)` と組み合わせると「次の正時」が作れる（14:23 → 14:00 → 15:00）。

**エポックミリ秒 ⇄ `LocalDate`（ピッカーとのやりとり）**

「エポック（epoch）」＝起点・紀元。コンピュータの世界では **1970-01-01 00:00:00 UTC** を
時刻の原点と決めていて、そこからの経過ミリ秒を数えれば、どんな日時も `Long` 1 つで表せる。

| 時刻 | エポックミリ秒 |
|---|---|
| 1970-01-01 00:00:00 UTC | `0` |
| 1970-01-01 00:00:01 UTC | `1000`（1 秒 = 1000 ミリ秒） |
| 2026-08-20 00:00:00 UTC | `1787529600000` |

`DatePicker` が日付をこの形で受け渡しするのは、**どこでも同じ意味を持つただの数**だから。
`LocalDate` のような Java の日時型に依存せずに済む。しかも渡す値は
**UTC の 0 時ちょうど**と決められている。

```kotlin
// LocalDate → ミリ秒（ピッカーに渡す）
date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

// ミリ秒 → LocalDate（ピッカーから受け取る）
Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
```

**行き（`LocalDate` → `Long`）のはしご。** 足りない情報を足しながら登る。

| 書いたところまで | 手に持っているもの | 足された情報 |
|---|---|---|
| `date` | 2026-08-20（`LocalDate`） | — |
| `.atStartOfDay(ZoneOffset.UTC)` | 2026-08-20 00:00 ±0（`ZonedDateTime`） | **何時か**＋**どこの時計か** |
| `.toInstant()` | 世界共通の時刻（`Instant`） | — |
| `.toEpochMilli()` | 1787529600000（`Long`） | — |

**帰り（`Long` → `LocalDate`）のはしご。** 今度は情報を捨てながら降りる。

| 書いたところまで | 手に持っているもの | 捨てた情報 |
|---|---|---|
| `Instant.ofEpochMilli(millis)` | 世界共通の時刻（`Instant`） | — |
| `.atZone(ZoneOffset.UTC)` | 2026-08-20 00:00 ±0（`ZonedDateTime`） | — |
| `.toLocalDate()` | 2026-08-20（`LocalDate`） | **時刻とタイムゾーン** |

- `atStartOfDay`（その日の始まり）＝ 0 時を足す
- `toEpochMilli`（エポックからのミリ秒にして）／`ofEpochMilli`（エポックからのミリ秒から作る）
- `of〇〇` は「〜から作る」、`to〇〇` は「〜に変換する」。**どちら向きかが名前に出ている**

**`ZoneId` と `ZoneOffset` の違い**

| 型 | 何を表すか | 例 |
|---|---|---|
| `ZoneId` | **地域の名前**。夏時間の切り替え規則まで含む | `Asia/Tokyo`, `Europe/London` |
| `ZoneOffset` | **ズレの数そのもの**。規則は持たない | `+09:00`, `±0` |

`ZoneOffset` は `ZoneId` の一種（継承している）なので、`ZoneId` を受け取る場所にそのまま渡せる。
`ZoneOffset.UTC` は「ズレ 0」を表す定数（全部大文字＝§5-㉓）。

⚠️ ここだけは `ZoneId.systemDefault()` ではなく **`ZoneOffset.UTC`** を使う。
保存のときに端末のタイムゾーンを使う（`toInstant()`）のとは逆なので混乱しやすいが、
**相手（ピッカー）が UTC と決めているから、それに合わせる**というだけのこと。
日本（UTC+9）では `systemDefault()` でもたまたま同じ日付になるが、
UTC より西の国では 1 日ずれる。

**⚠️ `Instant` という名前の型は 2 つある。** 自動 import（Alt+Enter）が別物を選ぶことがある。

| import | 正体 |
|---|---|
| `java.time.Instant` | ✅ このプロジェクトで使う方。`ofEpochMilli` / `atZone` を持つ |
| `kotlin.time.Instant` | ❌ Kotlin 標準ライブラリの別物。`atZone` が無い |

`Unresolved reference: ofEpochMilli`（`ofEpochMilli` という名前が見つかりません）が出たら、
まずファイル先頭の import を見る。候補が複数出たときは **`java.time.` で始まる方**を選ぶ。

### (89) `Instant` を `LocalDate` / `LocalTime` に**バラす**

(61) の「登るはしご」（`LocalDate` + `LocalTime` → `Instant`）の**逆向き**。
保存されている `Instant` を、画面の入力欄（日付の欄・時刻の欄）に戻すときに使う。

```kotlin
val zone = ZoneId.systemDefault()

val date = item.startAt.atZone(zone).toLocalDate()   // 2026-09-12
val time = item.startAt.atZone(zone).toLocalTime()   // 15:00
```

| 書いたところまで | 手に持っているもの | 捨てた情報 |
|---|---|---|
| `item.startAt` | 世界共通の時刻（`Instant`） | — |
| `.atZone(zone)` | 2026-09-12 15:00 +09:00（`ZonedDateTime`） | — |
| `.toLocalDate()` | 2026-09-12（`LocalDate`） | **時刻とタイムゾーン** |
| `.toLocalTime()` | 15:00（`LocalTime`） | **日付とタイムゾーン** |

**同じ `Instant` から 2 回バラす。** 日付だけの箱と時刻だけの箱は別物（(61) の表）なので、
`startDate` と `startTime` を埋めるには `toLocalDate()` と `toLocalTime()` を 1 回ずつ呼ぶ。

⚠️ **`atZone` を飛ばして `Instant` から直接は取れない。** `Instant` は「地球上のこの瞬間」しか
持っておらず、「何日の何時か」は**どこの時計で見るかを決めるまで存在しない**（(61) 冒頭の理由）。

⚠️ **ここで使うのは `ZoneId.systemDefault()`**（端末のタイムゾーン）。
`ZoneOffset.UTC` を使うのはピッカーと数値をやりとりするときだけ（(61) の末尾）。

| 場面 | どのゾーンか | なぜ |
|---|---|---|
| 入力を保存する（`toInstant`） | `systemDefault()` | ユーザーは自分の国の時計で入力している |
| 保存値を入力欄に戻す（ここ） | `systemDefault()` | 入力したときと同じ時計で見ないと値がズレる |
| ピッカーとミリ秒をやりとり | `ZoneOffset.UTC` | **相手が UTC と決めている**から合わせるだけ |

💡 `zone` は 1 回 `val` に受けて使い回す（§1-①）。`atZone(ZoneId.systemDefault())` を
4 回も 6 回も書くと、長いうえに 1 か所だけ直し忘れる事故が起きる。

### (92) 月の升目を組み立てる道具（`lengthOfMonth` / `dayOfWeek`）

カレンダーの升目を描くには「**その月は何日まであるか**」と「**1 日が何曜日か**」の 2 つが要る。
どちらも `java.time`（(61)）が持っている。

| 書き方 | 返ってくるもの | 例（2026-09） |
|---|---|---|
| `month.lengthOfMonth()` | その月の**日数** | `30` |
| `month.atDay(1)` | その月の 1 日（`LocalDate`） | 2026-09-01 |
| `date.dayOfMonth` | その日が**何日か**（`Int`） | `1` |
| `date.dayOfWeek` | **曜日**（`DayOfWeek` 型） | `TUESDAY` |
| `date.dayOfWeek.value` | 曜日の**番号**（月=1 … 日=7） | `2` |
| `date.plusDays(1)` | 翌日 | 2026-09-02 |
| `YearMonth.from(date)` | その日付が属する年月 | 2026-09 |

**`DayOfWeek` は `enum`（§7-(72)）。** `MONDAY` から `SUNDAY` まで 7 つで、`value` は
**月曜が 1、日曜が 7**（ISO の決まり）。

⚠️ **日曜始まりの升目を作るときは番号を変換する。** 日本のカレンダーは日曜が左端だが、
`value` は月曜が 1 なのでそのままでは 1 つずれる。

```kotlin
val shift = date.dayOfWeek.value % 7    // 月1→1, 火2→2, … 土6→6, 日7→0
```

`% 7`（7 で割った余り）で**日曜だけが 7 → 0 になり**、左端に来る。
2026-09-01 は火曜なので `2`。つまり**升目の先頭に 2 個の空白**を置いてから 1 日を並べる。

💡 **升目の総数は 42（6 週 × 7 日）に固定すると楽。** 月によって 5 週で収まることもあるが、
数を固定すると月を送るたびに高さが変わらず、見た目が安定する。
先頭の空白と末尾の余りは「前月・翌月の日」として薄く出すか、空欄にする。

### (84) `isBefore` / `isAfter` — 日時どうしの前後を比べる

`java.time` の型（`Instant` / `LocalDate` / `LocalTime` など）は、大小を
**記号ではなく命令の名前**で比べる。

| 書き方 | 読み方 | 記号でいうと |
|---|---|---|
| `a.isBefore(b)` | a は b **より前か** | `a < b` |
| `a.isAfter(b)` | a は b **より後か** | `a > b` |
| `a == b` | a と b は**同じ瞬間か** | `a == b` |

- どちらも `Boolean`（はい/いいえ）を返すので、`if` の条件（§5-㉑）にそのまま置ける
- **「以前」「以後」（＝ `<=` / `>=`）にあたる命令は無い。**
  `!a.isBefore(b)` で「a は b より前ではない」＝「a ≧ b」を作る（`!` は §5-㊽）

```kotlin
// 「開始が終了より前、ではない」＝ 開始 ≧ 終了 → 不正な期間
if (!startAt.isBefore(endAt)) { /* エラーにして中断する */ }
```

⚠️ Firestore の `.whereLessThan(...)`（§5-(53)）と「名前が述語」という発想は同じ。
ただしあちらはサーバーへの問い合わせ、こちらは**手元にある 2 つの値の比較**で、別物。

### (87) `checkNotNull(x)` と `handle["key"]` — 「あるはず」を取り出す

**`handle["key"]`（角カッコ取り出し）**
`List` の `list[0]` と同じ書き方だが、`SavedStateHandle` のような**名札で引く箱**にも使える。
`savedStateHandle["itemId"]` は「`itemId` という名札の中身をちょうだい」。
中身が無いこともあるので、返ってくる型は `String?`（§4-⑯。null かもしれない）。

**`checkNotNull(x)`**
「`x` は絶対 null じゃないはず。もし null なら、その場で例外を投げて落とす」。

| 書き方 | null だったとき | いつ使うか |
|---|---|---|
| `x ?: 既定値`（§4-⑮） | 代わりの値で**続行する** | null が正常な場合。受け皿がある |
| `checkNotNull(x)` | `IllegalStateException` で**止める** | null なら**プログラムのバグ**。続けても意味がない |

```kotlin
private val itemId: String = checkNotNull(savedStateHandle["itemId"])
```

詳細画面は必ず `"schedule_detail/{itemId}"` の形で開かれる。`itemId` が無いのは
「navigate の書き方を間違えた」ときだけなので、静かに握りつぶさず**すぐ気づけるように落とす**。
戻り値は `String?` から **`String`（null でない）** に変わるので、以降 `?.` を書かずに済む。

💡 似た名前に `requireNotNull`（同じ動作。メッセージ用途が少し違うだけ）、
`check(条件)` / `require(条件)`（null 限定でなく、一般の条件を確かめる）がある。

### (67) `DateTimeFormatter` — 日時を「読める文字」にする型紙

`Instant`（(61)）はコンピュータ用の時刻で、そのまま出すと
`2026-08-13T05:00:00Z` のような人に優しくない文字になる。表示用に整えるのが `DateTimeFormatter`。

```kotlin
private val DISPLAY_FORMATTER = DateTimeFormatter.ofPattern("M/d(E) HH:mm")

private fun Instant.toDisplayText(): String =
    atZone(ZoneId.systemDefault()).format(DISPLAY_FORMATTER)
```

**型紙の記号**（`ofPattern` に渡す文字列）

| 記号 | 意味 | 例 |
|---|---|---|
| `M` / `MM` | 月 | `8` / `08` |
| `d` / `dd` | 日 | `3` / `03` |
| `E` | 曜日 | `木` |
| `HH` | 時（24時間） | `14` |
| `mm` | 分 | `05` |

**同じ文字を重ねると桁が揃う。** `M` は `8`、`MM` は `08`。

⚠️ **記号でない文字を混ぜたいときは `'` で囲む。** `"M月d日"` の「月」「日」は
たまたま記号と衝突しないが、`"HH時"` の `時` は安全でも `"HH'時'"` と書くのが確実。

**2つの手順に分かれている。**

1. `atZone(zone)` … 世界共通の時刻に「**どこの時計で見るか**」を当てて `ZonedDateTime` にする
2. `.format(型紙)` … 型紙どおりの文字列にする

タイムゾーンを当てないと「何日の何時」が決まらない（(61) の通り）。

💡 **型紙は関数の外（ファイル直下）に `private val` で置く。** 作るのに手間がかかるうえ、
中身が変わらないため。関数の中に書くと、一覧の行を描くたびに毎回作り直すことになる。
`DateTimeFormatter` は中身を書き換えないので使い回して安全（§5-㉓ の定数に近い扱い）。

### (63) `UUID.randomUUID().toString()` — 重複しない ID を作る

```kotlin
val id = UUID.randomUUID().toString()   // 例: "3f2b1c8e-...-9a7d"
```

`UUID`（ユーユーアイディー）は「世界中で重複しない」ように作られた識別子。
`randomUUID()` でランダムに1つ作り、`.toString()` で文字列にする。

**なぜアプリ側で作るのか。** `addItem` は `.document(item.id).set(...)` と書いており、
**保存先の場所を `item.id` で決めている**（`ScheduleRepositoryImpl.kt`）。
渡す前に id が決まっていなければならない。

Firestore に自動採番させる方法（`.add()`）もあるが、それだと「保存するまで id が分からない」
ことになり、`ScheduleItem` が `id` を必ず持つ設計（`abstract val id`、§7-㉚）と噛み合わない。

### (65) スマートキャストが効かないとき — ローカルの `val` に受け直す

⑱ の通り、`if (x != null)` で確かめた後は Kotlin が `x` を「中身あり」として扱ってくれる
（スマートキャスト）。**ただし、それが効くのは「途中で変わらないと保証できるもの」だけ。**

```kotlin
val uiState by viewModel.uiState.collectAsStateWithLifecycle()

when {
    uiState.errorMessage != null -> Text(uiState.errorMessage)   // ❌ 効かない
}
```

> `Smart cast to 'String' is impossible, because 'uiState.errorMessage' is a property
> that has open or custom getter`
> （`uiState.errorMessage` は独自の取り出し方を持つプロパティなので、スマートキャストできません）

`uiState` は `by`（§3-⑫）で委譲された箱で、**触るたびに中身を取り直している**。
Kotlin から見ると「確かめた直後に別の値へ変わっているかもしれない」ので、保証できない。

**対処は、いったんローカルの `val` に受けること。**

```kotlin
val message = uiState.errorMessage      // ここで 1 回だけ取り出す

when {
    message != null -> Text(message)    // ✅ message は変わらないので効く
}
```

`val`（§1-①）は一度入れたら変わらない箱なので、Kotlin が安心して確定できる。

💡 同じ対処は `@Composable` の中で何度も同じ値を読むときにも有効
（毎回取り直す無駄が減る）。§3-㉜ の「値を先に取り出しておく」と同じ発想。

**もう 1 つの原因：`var` のプロパティ。**

```kotlin
private var originalItem: ScheduleItem? = null

if (originalItem != null) {
    val x = originalItem.id     // ❌ 効かない
}
```

> `Smart cast to 'ScheduleItem' is impossible, because 'originalItem' is a mutable property`
> （`originalItem` は書き換えられる変数なので、スマートキャストできません）

`var`（§1-①）は**中身が入れ替わる箱**。確かめた次の行で別のコルーチン（§2-⑩）が
書き換えているかもしれないので、Kotlin は「中身あり」を保証しない。

対処は同じで、**ローカルの `val` に 1 回受ける**。

```kotlin
val original = originalItem      // ここで中身を固定する
if (original != null) {
    val x = original.id          // ✅ 効く
}
```

💡 `_uiState.value` を `val state` に受ける（`save()` の冒頭）のも同じ発想。
「**判定に使う値は、判定の前に 1 回だけ取り出して固定する**」と覚える。

### ⑰ `as` — 型を言い換える

```kotlin
val activity = context as Activity
```

「この `context` は、実は `Activity` として扱えるので、そう扱ってくれ」という宣言。
実際に違うものだった場合は実行時にエラーになる。

### ⑱ `is` — 型を確かめる

```kotlin
if (credential is CustomCredential) { ... }
```

「中身が `CustomCredential` という種類なら」という判定。
`is` で確認したブロックの中では、Kotlin が自動的にその型として扱ってくれる（スマートキャスト）。

### ⑲ `::` — 関数そのものを渡す

```kotlin
onEmailChange = viewModel::onEmailChange
```

`viewModel.onEmailChange()` は「実行する」だが、`viewModel::onEmailChange` は「実行せずに関数を渡す」。
`{ text -> viewModel.onEmailChange(text) }` の短縮形。

### ㉞ `TODO()` — 「まだ書いていない」印

```kotlin
override suspend fun getItem(itemId: String): Result<ScheduleItem> = TODO("あとで実装")
```

Kotlin が標準で用意している関数で、**呼ばれたらその場でアプリを止める**。

なぜ便利か：`interface` の約束を全部実装しないとコンパイルが通らないが、
一度に全部書くのはつらい。`TODO()` を置いておけば**形だけ整って先に進める**。

- コメントの `// TODO:` は**ただのメモ**（何も起きない）
- `TODO()` は**実行されると止まる**（カッコがある＝命令、§1-③）

書き忘れたまま動かすと `NotImplementedError`（未実装エラー）で落ちるので、
「あとで書くつもりが忘れていた」を確実に気づける。

### ㉟ `mapOf("キー" to 値)` — 名札付きの箱の集まり

```kotlin
val data = mapOf(
    "title" to "会議",
    "isCompleted" to false,
)
```

`Map`（マップ）＝ **名札と中身の組を集めたもの**。辞書と同じで「`title` を引くと `会議` が出る」。

- `to`（トゥー）は「**組にする**」という意味。`"title" to "会議"` で1組
- `mapOf(...)` はその組をいくつも受け取って Map を作る

Firestore は**この形でしかデータを受け取らない**。だから Kotlin の `ScheduleItem` を
そのまま渡すことはできず、`Map` に詰め替えてから送る。

`List`（リスト＝順番に並んだ列）との違いは、**取り出し方**。
`List` は「3番目」と番号で取り、`Map` は「`title` の」と名札で取る。

### ㊵ `return` — 「この関数の答えはこれ」

関数の書き方には 2 通りあり、`return`（リターン＝返す）が要るかどうかが違う。

| 関数の形 | `return` |
|---|---|
| `fun f(): T { ... }` … `{ }` で書く | **要る**。最後に置いただけでは返らない |
| `fun f(): T = ...` … `=` で書く（§6-㉔-補） | **要らない**。`=` の右がそのまま答え |

```kotlin
private fun ScheduleItem.toMap(): Map<String, Any?> {
    val base = mapOf(...)
    val extra = when (this) { ... }
    return base + extra          // ← これが答え
}
```

⚠️ **`{ }` の関数で `return` を書き忘れても、コンパイルエラーになるとは限らない。**
式を書きっぱなしにすると「作って捨てる」だけの行になり、警告どまりのことがある。

```kotlin
mapOf("id" to id)          // ❌ 作っただけ。誰も受け取らないので消える
val base = mapOf("id" to id)   // ✅ 箱に入れた（§1-①）
return mapOf("id" to id)       // ✅ 答えとして返した
```

作った結果は必ず「**`val` で受ける**」か「**`return` で返す**」かのどちらかにする。

### ㊱ 拡張関数 — 既存の型に、後から命令を生やす

```kotlin
private fun ScheduleItem.toMap(): Map<String, Any?> { ... }
```

`fun` と関数名の間に **`型名.`** が挟まっているのが目印。

| 書き方 | 呼び方 |
|---|---|
| `fun toMap(item: ScheduleItem)` … 普通の関数 | `toMap(item)` |
| `fun ScheduleItem.toMap()` … 拡張関数 | `item.toMap()`（§1-② の「〜の」で読める） |

**なぜわざわざこう書くのか。** `ScheduleItem` は domain 層のもので、Firestore の存在を
知ってはいけない（依存の向きが `domain ← data`）。だから `toMap()` を `ScheduleItem.kt` 本体には
書けない。でも data 層のファイルに拡張関数として書けば、**domain を汚さずに** `item.toMap()` と書ける。

`private` は「このファイルの中だけで使える」という印。

### ㊲ `this` — 拡張関数の中の「本人」

拡張関数の中で `this`（ジス）と書くと、**`.` の左に書かれたもの本人**を指す。
`item.toMap()` と呼べば `this` は `item`。

しかも **`this.` は省略できる**。

```kotlin
"title" to title      // this.title と同じ。item の title が入る
```

### ㊴ `+` で Map どうしを合体できる

```kotlin
mapOf("a" to 1) + mapOf("b" to 2)   // → {"a"=1, "b"=2} という新しい Map
```

数字の足し算と同じ記号だが、Map（§4-㉟）では「**2 つを合わせた新しい Map を作る**」という意味。
元の 2 つは変わらない。同じ名札が両方にあれば**右側が勝つ**。

「共通フィールドの Map」＋「種類ごとの Map」を 1 つにまとめるのに使う。

### (55) `map` / `mapNotNull` — リストを丸ごと作り変える

```kotlin
listOf(1, 2, 3).map { it * 2 }   // → [2, 4, 6]
```

`map`（マップ）は「**1件ずつに同じ加工をして、新しいリストを作る**」命令。
`{ }` の中に「1件をどう加工するか」を書く（§1-㊿。材料1つなので `it` が使える）。

- **元のリストは変わらない。** 新しいリストが作られる
- `mapNotNull` … 同じことをしつつ、**加工結果が `null` のものを入れない**。
  「変換できたものだけ集める」がこれ1つで書ける

```kotlin
snapshot.documents.mapNotNull { doc -> runCatching { doc.toScheduleItem() }.getOrNull() }
```

⚠️ **`Map`（大文字）とは別物。** §1-⑧ のとおり大文字始まりは設計図の名前で、
`Map` は §4-㉟ の「名札付きの箱の集まり」。小文字の `map` は「リストを変換する命令」。
綴りが同じだけで**まったく無関係**。

💡 `emptyList()` は中身が0件のリストを作る命令（§1-③）。`?:`（⑮）の受け皿によく使う。

### (95) `filter { }` — 条件に合うものだけ残す

```kotlin
val dayItems = items.filter { item -> その日のものか }
```

`filter`（フィルター＝濾す）は「**1 件ずつ見て、条件が成り立つものだけを集めた新しいリストを作る**」命令。
`{ }` の中には「はい/いいえ」で答えられる条件を書く（§1-㊿。材料 1 つなので `it` も使える）。

| 命令 | やること | 結果の件数 |
|---|---|---|
| `map`（§4-(55)） | 1 件ずつ**作り変える** | 元と**同じ**（3 件 → 3 件） |
| `filter` | 1 件ずつ**残すか捨てるか決める** | 元**以下**（3 件 → 0〜3 件） |
| `mapNotNull` | 作り変えて、`null` になったものを捨てる | 元以下 |

```kotlin
listOf(1, 2, 3, 4).filter { it > 2 }    // → [3, 4]
```

- **元のリストは変わらない。** 新しいリストが作られる（`map` と同じ）
- 1 件も当てはまらなければ**空のリスト**が返る（`null` にはならない）。
  だから受け取った側は `isEmpty()` で「0 件」を判定できる

💡 **`filter` の後ろに `map` を繋げられる。** `items.filter { … }.map { … }` は
「絞ってから作り変える」。逆順にもできるが、**先に絞った方が加工の回数が減る**。

### (98) 型が同じ名前の取り違えは、コンパイラが素通しする

**いちばん多い間違いはこれ。** 1 行コピーして貼り、**変えるべき語を変え忘れる**と、
型が合っている限りコンパイルは通り、実行しても落ちない。**静かに間違った値が使われる。**

実際にこのプロジェクトで踏んだ例（いずれも型は同じ）。

| どこ | 書いたもの | 正しくは | 型 |
|---|---|---|---|
| Step 19-D | `createdBy = original?.calendarId` | `original?.createdBy` | `String` |
| Step 21-B | `onEditClick(item.title)` | `item.id` | `String` |
| Step 23-C-2 | `datesWithItems = datesWithItems` | `dates` | `Set<LocalDate>` |
| Step 25-B | `Text(user?.displayName ?: …)` | `user?.email` | `String?` |

**なぜ機械に頼れないのか。** コンパイラが見ているのは「**型が合うか**」だけで、
「**意味が合っているか**」は見ていない。`String` を求める場所に `String` を渡せば、
それが `id` でも `title` でも文句を言わない（§4-(51) の `Any?` の話と同じ構図）。

**防ぎ方：縦に並べて、左と右の綴りを目で照合する。**

```kotlin
id         = original?.id         ?: …
calendarId = original?.calendarId ?: …
createdBy  = original?.createdBy  ?: …
```

左の名前と `?.` の後ろが**同じ語で揃っている**かを見る。揃わないものだけが要注意
（`updatedAt = now` のように意図的に違う行もあるので、「全部揃う」ではなく「**違う行には理由がある**」と読む）。

💡 **いつ効くか**：1 行コピーした直後。「文言だけ変えた」と思ったときほど、
`displayName` → `email` のような**中身の差し替え漏れ**が起きる。
コンパイルが通ったことは、正しさの証明にならない。

### (93) `..` / `until` / `in` — 範囲と「入っているか」

```kotlin
if (day in 1..30) { ... }            // 1 以上 30 以下か
(0 until 42).map { index -> ... }    // 0 から 41 まで、42 個ぶん繰り返す
if (date in datesWithItems) { ... }  // その集まりに入っているか
```

| 書き方 | 読み方 | 端を含むか |
|---|---|---|
| `1..30` | 1 **から** 30 **まで** | **両端とも含む**（30 を含む） |
| `0 until 42` | 0 から 42 の**手前**まで | **42 を含まない**（0〜41 の 42 個） |
| `x in 範囲` | x はその中にあるか | `Boolean` を返すので `if` に置ける（§5-㉑） |
| `x !in 範囲` | 入っていないか | `!`（§5-㊽）が付いた形 |

**`..` と `until` の使い分け。**

- **値そのものを言うとき** → `..`。「1 日から 30 日まで」は `1..30`
- **個数を言うとき** → `until`。「42 個ぶん」は `0 until 42`

升目を 42 個作るとき `0..41` と書いても同じだが、`0 until 42` なら**「42 個」がそのまま読める**。
「最後の番号は 41」と頭の中で 1 を引く必要がなく、`lengthOfMonth()` のような
**個数を返す命令**をそのまま書ける（`0 until list.size` など）。

**`in` はコレクションにも使える。** 範囲だけでなく `List` や `Set`（(94)）にも同じ形で書けて、
「その中にあるか」を調べる。`if (date in datesWithItems)` は「その日は予定がある日の集まりに
入っているか」と読み下せる。

### (94) `Set` と `chunked` — 「集まり」と「かたまりに切る」

**`Set`（セット＝集合）は `List` の仲間だが、性格が違う。**

| | 順番 | 同じものの重複 | 「入っているか」の速さ |
|---|---|---|---|
| `List<T>`（§4-㊼） | **ある**（何番目で取れる） | できる | 端から順に探すので遅い |
| `Set<T>` | **ない** | **できない**（1 つにまとめられる） | **速い** |

```kotlin
val datesWithItems: Set<LocalDate> = items.map { ... }.toSet()
```

**予定のある日を `Set` で持つ理由。** 升目 42 個それぞれで「この日は予定があるか」を
聞くので、**42 回 `in` を呼ぶ**。`List` だと毎回端から探すことになる。
また「同じ日に予定が 3 件」でも升目に出す点は 1 つなので、**重複を持つ意味がない**。
`.toSet()` で `List` から作れる。

**`chunked(n)` — 一列を n 個ずつのかたまりに切る。**

```kotlin
listOf(1, 2, 3, 4, 5, 6, 7, 8).chunked(3)   // → [[1,2,3], [4,5,6], [7,8]]
```

`chunk`（チャンク＝かたまり）。返ってくるのは「**リストのリスト**」（`List<List<T>>`、§4-㊼）。

升目作りの肝がこれで、**42 個の一列を `chunked(7)` で切るだけで 7 個 × 6 段の表**になる。
段ごとに `Row`（§3-(75)）を 1 つ作り、その中に 7 個並べればカレンダーの形になる。

⚠️ **割り切れないと最後だけ短くなる**（上の例では最後が 2 個）。42 は 7 で割り切れるので
升目では起きないが、他の場面で使うときは端のかたまりの長さに注意する。

### (56) `runCatching { }` — `try` / `catch` の短縮形

```kotlin
runCatching { doc.toScheduleItem() }.getOrNull()
```

`{ }` の中を**やってみて（run）、例外が飛んだら受け止める（catching）**。
§6-㉔ の `try { } catch { }` と同じことを、式1つで書ける。返ってくるのは `Result`（⑳）。

| 書き方 | 意味 |
|---|---|
| `runCatching { ... }` | やってみた結果を `Result` の封筒で返す |
| `.getOrNull()` | **成功なら中身、失敗なら `null`** |
| `.getOrDefault(x)` | 成功なら中身、失敗なら `x` |

`mapNotNull`（(55)）と繋ぐと「**変換してみて、ダメな1件だけ捨てる**」が書ける。

⚠️ **`try`/`catch` を書くべき場面が消えるわけではない。** 何が起きたか（`e`）を見て
処理を分けたいときは `try`/`catch` の方が読みやすい。`runCatching` は
「**失敗したら無かったことにする**」だけで済むときに使う。

### ⑳ `Result<T>` / `.onSuccess {} .onFailure {}`

成功か失敗かを包んで返す入れ物。
`.onSuccess { }` は成功したときだけ、`.onFailure { }` は失敗したときだけ `{ }` の中が動く。

### ㊶ `Unit` — 「返すものが無い」を表す型

Kotlin では「**何も返さない**」ということ自体を 1 つの型として扱う。それが `Unit`（ユニット）。

`Result<○○>` は「成功したら ○○ が入っている封筒」（⑳）。`○○` はその関数の性格で決まる。

| 関数 | 型 | 成功したとき封筒に入っているもの |
|---|---|---|
| `getItem` | `Result<ScheduleItem>` | 取ってきた予定 1 件 |
| `addItem` | `Result<Unit>` | **何も無い** |

`addItem` は「保存する」だけの命令。呼び出し側が知りたいのは成功/失敗だけで、
受け取りたいデータは無い。だから `Unit`。「中身は空だが、封筒自体は必要」。

💡 `Unit` は大文字始まり（§1-⑧）なので設計図の名前だが、**中身が世の中に 1 個しかない**
特殊な型で、`Unit` と書くとその 1 個そのものを指す。だから値としてそのまま渡せる。

### ㊷ `Result.success()` / `Result.failure()` — 封筒を**作る**側

⑳ は「受け取った `Result` をどう**使う**か」だった。Repository は「**作って渡す**」側になる。

```kotlin
Result.success(Unit)   // 「うまくいった」封筒。中身は無い（㊶）
Result.failure(e)      // 「失敗した」封筒。中にエラー e を入れる
```

- `Result` が大文字始まり（§1-⑧）＝設計図。そこにぶら下がった `success` / `failure` が封筒を作る命令
- `success(...)` の中身が**成功時に渡したいもの**
- `failure(...)` の中身が**起きたエラー**。`catch (e: Exception)`（§6-㉔）で受けた `e` をそのまま渡す

ここで作った封筒が、そのまま ViewModel の `.onSuccess { }` / `.onFailure { }` に届く。

### (51) `Any?` — 「何でもいい」型。**チェックが効かなくなる**

`Any`（エニー＝どれでも）は**すべての型の大元の親分**。`String` も `Int` も `Date` も `Any` の一種。
`Any?` はそれに「中身なしでもよい」（⑯）を足したもの＝**文字どおり何でも入る**。

```kotlin
private fun ScheduleItem.toMap(): Map<String, Any?>
```

Firestore には文字列も日時も真偽値も混ぜて渡すので、中身の型を1つに決められない。だから `Any?` にする。

⚠️ **代償として、間違った型を入れてもコンパイルエラーにならない。**

```kotlin
"sortAt" to Date.from(dueAt)   // ✅ 意図どおり
"sortAt" to dueAt              // ⚠️ Instant のまま。Any? なので通ってしまう
```

型の見張りが効かないぶん、**Map に詰める行は自分で見比べて確認する**必要がある。
`Map<String, Any?>` を扱うときの心構えとして覚えておく。

### (84) `?.let { }` — 「あれば、それを `it` として使う」

```kotlin
state.selectedDateMillis?.let { onDateSelected(it) }
```

`?.`（㊻）は「あれば、その〜」。`let`（レット）は「受け取った値を `it` という名前で
`{ }` の中に配る」だけの命令。合わせて読むと

> `selectedDateMillis` が **null でなければ**、その値を `it` として `{ }` を実行する。null なら何もしない。

`if (x != null) { 使う }` と同じことを 1 行で書ける。`?:`（⑮）との使い分けは以下の通り。

| | 意味 |
|---|---|
| `x ?: 既定値` | null のとき**代わりの値**を出したい |
| `x?.let { }` | null のとき**何もしなくていい** |

⚠️ `let` の `{ }` の中の `it` は、外側の `it`（例えば `update { }` の `it`）を隠す（§1-(73)）。
入れ子になるときは `?.let { millis -> ... }` と名前を付けた方が安全。

---

### (109) `SetOptions.merge()` — 書いた項目だけ差し替える

```kotlin
document.set(map, SetOptions.merge())
```

Firestore の `.set()` は**書類を丸ごと差し替える**のが既定の動き。
Map に入れなかった項目は**消える**。

| 書き方 | 書類に元々あった `fcmTokens` は |
|---|---|
| `.set(map)` | **消える**（Map に無いので） |
| `.set(map, SetOptions.merge())` | **残る**（書いた項目だけ差し替わる） |

`merge`（マージ）＝「混ぜ合わせる」。

**なぜ `users` でこれが要るか。** Phase4 で `fcmTokens`（通知の宛先）を
別の場所から書き込む予定がある。ログインのたびに `.set(map)` で
上書きすると、そのたびに通知の宛先が消えてしまう。

⚠️ **`.update()` との違い。**

| 命令 | 書類が無いとき | 書いていない項目 |
|---|---|---|
| `.set(map)` | 作る | 消える |
| `.set(map, SetOptions.merge())` | **作る** | 残る |
| `.update(map)` | **エラー** | 残る |

「無ければ作る、あれば一部だけ直す」を 1 回で書けるのが `merge` だけ。
`saveUser` は初回ログインなら作る・2 回目以降は直す、なのでこれが要る。

### (110) `firstOrNull()` / `limit(n)` — 「あれば 1 つ目、無ければ null」

```kotlin
snapshot.documents.firstOrNull()?.toUser()
```

| 命令 | 中身が空のとき |
|---|---|
| `first()` | **例外を投げて落ちる** |
| `firstOrNull()` | `null` を返す |

「そのメールアドレスの人は登録していない」は**普通に起きる**ことで、
異常ではない。だから落ちない方（`firstOrNull`）を使い、`?.`（§4-㊻）で
「あれば組み立てる」と繋ぐ。答えは `User?` になる。

💡 `Or` で終わる命令は「無かったらこうする」の宣言。
`getOrNull()`（§4-(56)）、`?:`（§4-⑮）と同じ考え方。

⚠️ `limit(1)` は Firestore 側に付ける「**1 件だけ送って**」という注文。
`firstOrNull()` は手元に届いた後で 1 つ目を取る作業。**場所が違う**
（`limit` が無いと一致する全員ぶん通信してから 1 人だけ使うことになり、無駄）。

💡 **`リスト[n]` — n 番目を取る。** 番号は **0 から**数える（`[0]` が 1 つ目、`[1]` が 2 つ目）。
`first()` は `[0]` と同じ意味。範囲外の番号を渡すと落ちるので、決まった中身のリストにだけ使う。

💡 **`firstOrNull { 条件 }` — 条件に合う最初の 1 つ**（2026-11-17、Step 38-A で追記）。

```kotlin
members.firstOrNull { member -> member.uid == myUid }?.role
```

`( )` の代わりに `{ }` を付けると、「1 つずつ条件を当てはめて、最初に『はい』になったもの」を返す。
誰も当てはまらなければ `null`。`filter { }`（§4-(95)）が「当てはまるもの**全部**」を返すのに対し、こちらは**最初の 1 つだけ**。
答えが `null` かもしれないので、続けて中身を取るときは `?.`（`?.role`）。`any { }`（§4-(125)）は「1 つでもあるか」の `Boolean` を返す仲間。

### (111) enum の `.name` と `valueOf()` — 名前の文字と行き来する

`enum class` は「自分の名前の文字」を最初から持っている。変換表を自分で書く必要はない。

```kotlin
MemberRole.EDITOR.name            // → "EDITOR"（文字）
MemberRole.valueOf("EDITOR")      // → MemberRole.EDITOR（型に戻す）
```

Firestore やセキュリティルールは Kotlin の型を知らないので、保存するときは文字に直す。
このアプリはルール側を小文字（`role == 'editor'`）で書くので、前後に変換を挟む。

```kotlin
"role" to role.name.lowercase()                  // 保存：EDITOR → "editor"
MemberRole.valueOf(text.uppercase())             // 読み込み："editor" → EDITOR
```

⚠️ **`valueOf` は知らない名前を渡すと例外を投げる**（`IllegalArgumentException`）。
Firestore に `"admin"` のような 3 つに無い文字が入っていたら落ちる。data 層の
`try`/`catch`（§6-㉔）で受け止めて `Result.failure` に変えるか、
`runCatching { }.getOrNull()`（§4-(56)）で「読めない 1 件は捨てる」扱いにする。

💡 `toScheduleItem()` で `when (getString("type"))` の `else -> throw` を書いたのと同じ備え。
**外から来た文字は、いつでも想定外でありうる。**

### (112) `runBatch { }` — 2 か所以上を「まとめて 1 回で」書く

```kotlin
firestore.runBatch { batch ->
    batch.set(calendarDoc, ...)   // ① 部屋の書類
    batch.set(ownerDoc, ...)      // ② 名簿の行
}.await()
```

`batch`（バッチ）＝「ひとまとめ」。**全部成功するか、全部書かれないかのどちらか**になる。

**なぜ要るか。** 部屋を作る処理は「部屋の書類」と「名簿の行」の 2 か所に書く。
別々に書くと、1 つ目の直後に通信が切れたとき**誰も入っていない部屋**が残る。
`runBatch` ならそういう中途半端な状態が生まれない。

| 書き方 | 途中で失敗したら |
|---|---|
| `set()` を 2 回続けて呼ぶ | 1 つ目だけ書かれた状態が残る |
| `runBatch { }` | **何も書かれない**（巻き戻る） |

`batch.set` / `batch.update` / `batch.delete` が使える。`batch.` から呼ぶものには
`.await()` を付けない（「予約」しているだけで、実際に送るのは `runBatch` 全体が終わるとき）。

⚠️ 1 回のバッチに入れられるのは 500 件まで。

### (113) 配列のフィールド（`arrayUnion` / `arrayRemove` / `whereArrayContains`）

Firestore は「文字の一覧」を 1 つのフィールドに持てる。このアプリでは
`calendars.memberUids`（入っている人の uid の一覧）がそれ（要件定義書 §4）。

```kotlin
// 足す（既に入っていれば何も起きない）
batch.update(calendarDoc, "memberUids", FieldValue.arrayUnion(uid))

// 外す
batch.update(calendarDoc, "memberUids", FieldValue.arrayRemove(uid))

// 「その uid が入っている書類」を探す
firestore.collection("calendars").whereArrayContains("memberUids", uid)
```

**`FieldValue.arrayUnion` は「配列に足して」という命令そのものを値として渡す書き方。**
自分で配列を読み出して、足して、書き戻す必要がない（その間に他の人が書き込むと
消えてしまう＝競合が起きる。`arrayUnion` ならサーバー側で足すので安全）。

⚠️ `whereArrayContains` は **1 つのクエリに 1 回しか使えない**。また
別のフィールドでの並べ替え（`orderBy`）と組み合わせると複合インデックスが要る。

### (114) `forEach { }` — リストの 1 つずつに同じ作業をする

```kotlin
CALENDAR_COLORS.forEach { hex ->
    // hex には "#4CAF50" → "#2196F3" → … と 1 つずつ入ってくる
}
```

| 命令 | 答え（戻り値） | 使いどころ |
|---|---|---|
| `map { }`（§4） | 変換した**新しいリスト** | 形を変えたいとき |
| `filter { }`（§4-(95)） | 条件に合うものだけの**新しいリスト** | 絞りたいとき |
| `forEach { }` | **何も返さない** | 1 つずつ「何かをする」だけのとき（部品を描く等） |

Compose では `Row { }` / `Column { }` の中で `forEach` すると、**リストの数だけ部品が並ぶ**。
件数が決まっていて少ないときに使う（多いときは `LazyColumn` の `items`。§3-(66)）。

`{ hex -> … }` の `hex ->` は、1 つずつ渡される値に付けた名前（§1-㊿）。
省略すると `it` になるが、入れ子で `it` が隠れる（§1-(73)）ので名前を付ける方が安全。

### (118) Firestore セキュリティルールの読み方（Kotlin ではない、サーバー側の門番の言葉）

```
match /calendars/{calendarId} {
  allow create: if request.auth != null
    && request.resource.data.ownerUid == request.auth.uid;

  match /members/{memberUid} {
    allow create: if getAfter(/databases/$(database)/documents/calendars/$(calendarId)).data.ownerUid
      == request.auth.uid;
  }
}
```

Firebase コンソールの「ルール」タブに書く。アプリの中ではなく **Firestore のサーバー側で動く門番**なので、
Kotlin 側のチェックを迂回されても止められる（Step 18 直後の記述）。2026-10-14、Step 32-E で記録。

| 書き方 | 読み方 | 意味 |
|---|---|---|
| `match /calendars/{calendarId}` | 「この住所の書類について」 | `{ }` の部分は**何でもよい**の印で、来た id が `calendarId` という名前で使える（Kotlin の `{itemId}` ルートと同じ考え方） |
| `match` の中の `match` | 「その下の住所について」 | サブコレクション `calendars/{id}/members/{uid}` を表す。外の `calendarId` も中から使える |
| `allow 動作: if 条件;` | 「条件を満たせば許す」 | 動作は `read` / `create` / `update` / `delete`。**どの `allow` にも当たらなければ拒否** |
| `request.auth.uid` | 「頼んできた人の uid」 | ログインしていなければ `request.auth` 自体が `null` |
| `resource.data.〇〇` | 「**今ある**書類の〇〇」 | 読む・書き換える・消すときに使う。作成時は書類がまだ無いので使えない |
| `request.resource.data.〇〇` | 「**これから書こうとしている**中身の〇〇」 | 作成・書き換えのときに使う |
| `&&` / `==` / `in` | 「かつ」/「同じ」/「〜の中に入っている」 | Kotlin と同じ読み方 |
| `[a]` | 「a だけが入ったリスト」 | Kotlin の `listOf(a)` |
| `get(住所)` | 「別の書類を読みに行く」 | 書き込み**前**の状態を読む |
| `getAfter(住所)` | 「この書き込みが**終わった後**の書類を読む」 | `runBatch`（§4-(112)）で一緒に書く書類はまだ存在しないので、`get` では見つからない。`getAfter` なら「一緒に書かれる予定の中身」が見える |
| `$(変数)` | 「ここに変数の中身を差し込む」 | Kotlin の文字列の `$id` と同じ役目 |

**`resource` と `request.resource` の取り違えが一番起きやすい。** 作成（`create`）では「今ある書類」が無いので、
`resource.data` を使うと必ず拒否される（エラーは `PERMISSION_DENIED` しか出ず、理由は教えてくれない）。

### (122) セキュリティルールの `function` と `||`

```
function isMember(calendarId) {
  return request.auth.uid == calendarId
    || request.auth.uid in get(/databases/$(database)/documents/calendars/$(calendarId)).data.memberUids;
}

allow read: if request.auth != null && isMember(resource.data.calendarId);
```

2026-10-22、Step 33-F で記録。(118) の続き。

| 書き方 | 読み方 | 意味 |
|---|---|---|
| `function 名前(材料) { return 条件; }` | 「この名前で、この判定をまとめておく」 | Kotlin の `fun` と同じ。同じ判定を `read` / `create` / `update` で何度も書かずに済む |
| `return 条件;` | 「この条件の結果（はい／いいえ）を返す」 | ルールの関数は**必ず `return` 1 つ**で書く |
| `||` | 「または」 | `&&`（かつ）の仲間。左か右のどちらかが「はい」なら「はい」 |

**`||` は左から順に見て、左が「はい」なら右を見ない。** これを利用している。
個人カレンダー（id ＝ 自分の uid）は `calendars` の書類が無いので、右の `get(…)` を実行すると
「書類が無い」で失敗する。左の `request.auth.uid == calendarId` が先に「はい」になるので、右は実行されない。
他人の個人カレンダーなら左が「いいえ」→右の `get` が書類を見つけられず失敗→**拒否**になる（それで正しい）。

**関数は `match /databases/{database}/documents { }` の中に書く。** 中の `$(database)` を使うため。
`match /events/…` の外（同じ階層）に置けば、どの `match` からも呼べる。

### (127) セキュリティルールの `diff` ／ `hasOnly` ／ `!=` ／ `in [ ]`

```
allow update: if isCalendarOwner(calendarId)
  && memberUid != request.auth.uid
  && request.resource.data.diff(resource.data).affectedKeys().hasOnly(['role'])
  && request.resource.data.role in ['editor', 'viewer'];
```

2026-11-02、Step 34-E で記録。(118)(122) の続き。

| 書き方 | 読み方 | 意味 |
|---|---|---|
| `!=` | 「同じではない」 | `==` の逆。Kotlin と同じ |
| `A.diff(B)` | 「A と B を見比べる」 | diff（ディフ）は「違い」。ここでは「これから書く中身」と「今ある書類」を比べる |
| `.affectedKeys()` | 「変わった項目の名前の一覧」 | affected（アフェクテッド）は「影響を受けた」、keys は「項目名」。追加・変更・削除された項目がすべて入る |
| `.hasOnly(['role'])` | 「`role` のほかは入っていないか」 | 一覧に**他の項目が 1 つでも**あれば「いいえ」。「変えてよいのは `role` だけ」という意味になる |
| `値 in ['editor', 'viewer']` | 「この 2 つのどちらかか」 | (118) の `in` と同じ。リストをその場で書いている |

**`diff` が要る理由。** `update` は書類の 1 項目だけを許す命令ではなく、「書き換え」全体を許す。
`diff` で絞らないと、肩書きの変更を許したつもりで `uid` や `joinedAt` まで書き換えられてしまう。

### (130) セキュリティルールの `.lower()` — 「小文字にしたものと同じか」で小文字だけを許す

```
&& request.resource.data.invitedEmail == request.resource.data.invitedEmail.lower()
```

2026-11-16、Step 35-F で記録。(118)(122)(127) の続き。

| 書き方 | 読み方 | 意味 |
|---|---|---|
| `文字.lower()` | 「文字を小文字にしたもの」 | lower（ロウワー）は「下の・小さい」。Kotlin の `lowercase()`（§4-(128)）と同じ働き |
| `A == A.lower()` | 「A は、A を小文字にしたものと同じか」 | 大文字が 1 つでも混ざっていると、小文字にした版と食い違うので「いいえ」になる |

**ルールは値を書き換えられない。確かめるだけ。** Kotlin なら `lowercase()` で直してから保存できるが、
ルールにできるのは「この書き込みを通すか、断るか」だけ。だから「小文字に直す」ではなく
「**小文字にしても変わらない（＝最初から小文字だった）ときだけ通す**」と書く。

### (134) セキュリティルールの `allow` を 2 行書く ／ `token.email` ／ 住所を組み立てる ／ `hasAll` と `size()`

```
function myInvitePath(calendarId) {
  return /databases/$(database)/documents/invites/$(calendarId + '_' + myEmail());
}

allow update: if（オーナーの条件）;
allow update: if（招待された人の条件）
  && request.resource.data.memberUids.hasAll(resource.data.memberUids)
  && request.resource.data.memberUids.size() == resource.data.memberUids.size() + 1;
```

2026-11-17、Step 36-G で記録。(118)(122)(127)(130) の続き。

| 書き方 | 読み方 | 意味 |
|---|---|---|
| 同じ `allow update:` を 2 行 | 「どちらか 1 つでも『はい』なら通す」 | 別々の人（オーナー／招待された人）の条件を、`||` で 1 行に詰めずに分けて書ける。読みやすい |
| `request.auth.token.email` | 「ログイン中の人の・身分証の・メール」 | token（トークン）は Firebase Auth が発行する身分証。uid と同じく**本人が書き換えられない** |
| `$(a + '_' + b)` | 「a と `_` と b をつないだ文字を、住所に差し込む」 | Kotlin の `"${a}_$b"`（36-A）と同じことを、ルールの言葉で書いている。`+` は文字をつなぐ |
| 住所を返す `function` | 「住所を作る係」 | 同じ住所を何度も書かずに済む。`get(myInvitePath(id))` のように渡す |
| `リスト.hasAll(別のリスト)` | 「別のリストの中身を、全部持っているか」 | 書き換え後の名簿が、前の名簿の人を**誰も消していない**ことの確認 |
| `リスト.size()` | 「リストの数」 | Kotlin の `list.size` と同じ。ルールでは `()` が付く |

**「全員残っている」＋「1 人だけ増えた」＋「増えたのは自分」** の 3 つを並べると、「自分だけを足した」以外の書き換え
（他人を足す・誰かを消す）を全部断れる。


```kotlin
internal const val COLLECTION_CALENDARS = "calendars"
internal fun CalendarMember.toMap(): Map<String, Any?> = …
```

2026-11-17、Step 36-C で記録。

| 書き方 | 読み方 | 使える範囲 |
|---|---|---|
| `private`（ファイルの一番外に書いたとき） | 「このファイルの中だけ」 | 同じ `.kt` ファイルの中だけ。別のファイルからは見えない（名前を書くと `Unresolved reference` か `Cannot access`） |
| `internal`（インターナル） | 「このアプリの中だけ」 | 同じモジュール（このアプリ `app` の中）なら、どのファイルからでも使える |
| 何も書かない（`public`） | 「どこからでも」 | 外のライブラリからも見える。Kotlin の既定 |

**なぜ変えたか。** 招待の承認（`InviteRepositoryImpl`）では名簿の行を書くので、`calendars` / `members` の名前と
「名簿の行の詰め替え係」（`CalendarMember.toMap`）が要る。`private` のままだと別のファイルから使えない。
同じものをもう 1 つ書き写すと、片方だけ直し忘れたとき**名簿の行の形が 2 種類できてしまう**。
そこで書き方は 1 か所のまま、見える範囲だけを「このアプリの中」まで広げた。

💡 広げすぎない。`public` にしなかったのは、data 層の Firestore 用の部品を外に見せる理由が無いから。
「必要なところまでだけ見せる」が基本。

### (119) `@Singleton` と `MutableStateFlow<型?>(null)` — アプリに 1 枚だけの掲示板

```kotlin
@Singleton
class SelectedCalendarRepositoryImpl @Inject constructor() : SelectedCalendarRepository {
    private val _selected = MutableStateFlow<Calendar?>(null)
    override val selected: StateFlow<Calendar?> = _selected.asStateFlow()

    override fun select(calendar: Calendar?) {
        _selected.value = calendar
    }
}
```

2026-10-14、Step 33-A で記録。

**`@Singleton`（シングルトン＝ただ 1 つ）。** Hilt に「このクラスは**アプリ全体で 1 つだけ**作り、
欲しがる人みんなに**同じもの**を配って」と頼む印。付けないと、頼まれるたびに新しく作って渡す。
掲示板の場合、ホームと作成画面に**別々の**掲示板が配られると、ホームで貼った紙が作成画面から見えない。
`RepositoryModule` の `@Binds` の上にも付いているのは同じ理由（窓口の人を 1 人に決める）。
`@Inject constructor()` の `()` が空なのは、材料（他の Repository など）が何も要らないから。

**`MutableStateFlow<Calendar?>(null)` の `< >`。** 普段は `MutableStateFlow(LoginUiState())` のように
初期値から型を推測してもらえる（§2-(58)）。ところが初期値が `null` だと、Kotlin は
「何の型の空っぽなのか」が分からない。そこで `<Calendar?>` と**型を明示**する。
`< >` は「中に入れるものの型」の指定で、`List<String>` の `< >` と同じ読み方。

**`.value = 新しい値` と `.update { }` の使い分け。**

| 書き方 | 使う場面 |
|---|---|
| `_uiState.update { it.copy(name = …) }` | 今の値の**一部だけ**変える（`copy` で残りを引き継ぐ） |
| `_selected.value = calendar` | 今の値を**丸ごと**取り替える。前の値を見る必要が無い |

掲示板は「貼ってある紙を新しい紙に替える」だけで、前の紙の一部を残す必要が無いので `.value =` で足りる。

### (125) `any { }` ／ `sortedBy { }` ／ `?:` を繋げる

```kotlin
val isOwner = members.any { member -> member.uid == myUid && member.role == MemberRole.OWNER }
val sorted  = items.sortedBy { item -> item.role }
val name    = user?.displayName ?: user?.email ?: "（名前未登録）"
```

2026-10-23、Step 34-C で記録。

| 書き方 | 読み方 | 答え |
|---|---|---|
| `リスト.any { 条件 }` | 「リストの中に、条件に合うものが**1 つでも**あるか」 | `Boolean`。1 件見つかった時点で残りは見ない |
| `リスト.sortedBy { 並べる基準 }` | 「基準の小さい順に並べ替えた**新しい**リスト」 | 元のリストは変わらない（`filter` / `map` と同じ。§4-(55)(95)） |
| `a ?: b ?: c` | 「a、無ければ b、それも無ければ c」 | 左から順に見て、`null` でない最初のもの（§4-⑮ を繋げただけ） |

**`any` の `{ }` の中は「はい／いいえ」の式。** `filter`（§4-(95)）と同じ形の条件を書く。
違いは答えで、`filter` は合うものを集めたリスト、`any` は「あったか」の `Boolean` 1 つ。
💡 仲間に `all { }`（全部が合うか）と `none { }`（1 つも合わないか）がある。

**enum は書いた順に並ぶ。** `MemberRole` は `OWNER, EDITOR, VIEWER` の順に書いてあるので、
`sortedBy { it.role }` でオーナー → 編集者 → 閲覧者になる。enum の並び替えは
**名前の五十音順ではなく、定義に書いた順**。順番を変えたいなら enum の書き順を変える。

💡 **`map { }` の中で `suspend` の関数（`getUser`）を呼べる。** `map` の `{ }` は
呼んだ場所にそのまま貼り付けられる作りなので、外側の `collect { }`（コルーチンの中）の続きとして動く。
ただし 1 人ずつ**順番に**通信するので、メンバーが多いと遅くなる（数人なら問題ない）。

### (128) `trim()` ／ `lowercase()` を繋ぐ、`Result` の `isFailure`

```kotlin
val email = state.inviteEmail.trim().lowercase()

val userResult = userRepository.findUserByEmail(email)
if (userResult.isFailure) { ...; return@launch }
val user = userResult.getOrNull()
if (user == null) { ...; return@launch }
```

2026-11-08、Step 35-D-3 で記録。

| 書き方 | 読み方 | 答え |
|---|---|---|
| `文字.trim()`（トリム） | 「文字の**前後の**空白を切り落としたもの」 | 新しい文字。真ん中の空白は残る |
| `文字.lowercase()` | 「全部小文字にしたもの」（§4-(111) で既出） | 新しい文字 |
| `a.trim().lowercase()` | 「a の空白を取って、**その答えを**小文字に」 | `.` で繋ぐと左から順に作業する |
| `結果.isFailure`（イズ フェイリャー） | 「封筒の中身は失敗か」 | `Boolean`。仲間に `isSuccess` |

**なぜ `trim()` が要るか。** スマホのキーボードは、候補を選ぶと末尾に空白を足すことがある。
`"taro@example.com "` のままだと名刺の `"taro@example.com"` と一致せず、「登録されていません」になる。

**`isFailure` と `getOrNull()` を 2 段に分ける理由。** `findUserByEmail` の答えは `Result<User?>`（Step 28）。
`getOrNull()` だけだと「通信に失敗した」と「通信できたが居なかった」が**どちらも `null`** になり区別できない。
先に `isFailure` で封筒を確かめ、そのあと中身の `null` を見る。
💡 `getCalendar` では区別していない。どちらでも「先へ進めない」で同じ対応になるため。**区別するかは、利用者に違う一言を見せたいかで決める。**

### (135) `val 名前: 型 get() = …` — 読むたびに作り直すプロパティ

2026-11-17、Step 39-A で記録（`AuthRepositoryImpl.currentUser` から使っていたが説明していなかった）。

```kotlin
override val isEmailVerified: Boolean
    get() = firebaseAuth.currentUser?.isEmailVerified ?: false
```

| 書き方 | 読み方 | いつ右側が動くか |
|---|---|---|
| `val a = 式` | 「a は（作った瞬間の）式の答え」 | **1 回だけ**。あとは覚えた値を返す |
| `val a get() = 式` | 「a を読まれたら、そのたびに式を計算して答える」 | **読まれるたびに毎回** |

`get`（ゲット）は「取り出すとき」。`val` でも、中身が外の状況（ログイン中の人）に合わせて変わるものは `get()` にする。
`= 式` のままにすると、**クラスが作られた瞬間（＝アプリ起動直後）の値**を覚え続け、ログインし直しても古い人のままになる。

💡 呼ぶ側は `authRepository.isEmailVerified` と、普通の `val` と同じに書く（`()` は付けない）。
interface 側は `val isEmailVerified: Boolean` と型だけ書き、「どう計算するか」は実装（Impl）が `get()` で決める。

### (140) クラスの中に書く拡張関数 ／ `Map + (名札 to 値)` — 1 項目足した Map を作る

**クラスの中に書いた拡張関数**は、そのクラスの持ち物（コンストラクタの `val` など）をそのまま使える。

```kotlin
class ScheduleRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val firebaseAuth: FirebaseAuth,
) : ScheduleRepository {

    private fun ScheduleItem.toMapWithWriter(): Map<String, Any?> {
        val myUid = firebaseAuth.currentUser?.uid ?: throw IllegalStateException("…")
        return toMap() + (FIELD_UPDATED_BY to myUid)
    }
}
```

| 部分 | 意味 |
|---|---|
| `ScheduleItem.toMapWithWriter()` | 予定に「書いた人つきの Map に変身する」技を足す（§4-㊲ の拡張関数） |
| クラスの**中**に書く | `firebaseAuth`（このクラスの持ち物）が使える。ファイルの外側に書いた `toMap()` からは使えない |
| `toMap()` | 中では `this` が予定なので、`this.toMap()` の `this.` を省略できる（§4-㊲） |
| `Map + (名札 to 値)` | **1 項目増えた新しい Map** を作る。元の Map は変わらない（`+` は「足した物を作る」で、書き換えではない） |
| `( )` で包む理由 | `+` と `to` の組み合わせで、先に `名札 to 値` の組を作らせるため |

💡 同じ名札がすでにあるときは、`+` の右側の値で**上書き**された Map になる。

⚠️ 外から `item.toMapWithWriter()` と呼べるのは、このクラスの**中だけ**（`private` かつクラスの中に書いたため）。
画面の頭脳などから「書いた人」を変えられないのは、この置き場所のおかげでもある。

### (141) `as?` と `filterIsInstance<T>()` — 「何が入っているか分からない物」から、欲しい型だけ取り出す

Firestore の `snapshot.get("名札")` は、中身の型が分からないので `Any?`（何でもあり）で返してくる。
配列なら `List` のはずだが、コンパイラはそれを知らない。

```kotlin
val ids = (snapshot?.get("mutedCalendarIds") as? List<*>)
    ?.filterIsInstance<String>()
    ?.toSet()
    ?: emptySet()
```

| 部分 | 意味 |
|---|---|
| `x as? List<*>` | 「`x` を List として扱ってみて。List でなければ `null`」。`as?`（アズ・クエスチョン）＝**安全な型の言い換え** |
| `List<*>` | 「中身の型は分からない List」。`*`（スター）＝何でも |
| `?.filterIsInstance<String>()` | 中から**文字（`String`）だけ**を拾った `List<String>` を作る。`< >` に欲しい型（§4-㊼） |
| `?.toSet()` | `Set` に変える（§4-(94)） |
| `?: emptySet()` | 途中で `null` になったら（項目が無い・List でない）空の `Set` |

⚠️ **`as`（`?` なし）は使わない。** `as` は「絶対にこの型」と言い切る書き方で、違ったら**アプリが落ちる**（`ClassCastException`）。
Firestore の中身は人の手（コンソール）でも書き換えられるので、`as?` で「違ったら null」と受けるのが安全。

💡 `getString("name")`（Step 30）は、この「`as? String`」を Firebase が代わりにやってくれている版。配列には専用の取り出し口が無いので、自分で書く。

### (142) サーバーの関数を呼ぶ（`getHttpsCallable(名前).call(Map)`）— 渡すのも受け取るのも Map

Cloud Functions の `onCall` で作った関数は、アプリから**名前を指定して**呼べる。電話をかけて用件を伝え、返事をもらうイメージ。

```kotlin
val data = mapOf("calendarId" to calendarId, "email" to email, "role" to "editor")

val response = functions.getHttpsCallable("sendInvite").call(data).await()
val result = (response.getData() as? Map<*, *>)?.get("result") as? String
```

| 部分 | 意味 |
|---|---|
| `functions` | サーバーの関数の呼び出し口（`FirebaseFunctions`）。**関数を置いた地域**（`asia-northeast1`）を指定して作る |
| `getHttpsCallable("sendInvite")` | 呼ぶ関数を**名前で**選ぶ。TypeScript の `export const sendInvite` と同じ綴り |
| `.call(data)` | 用件（Map）を渡して呼ぶ。Map は JSON（`{ "calendarId": "...", ... }`）になって届く |
| `.await()` | 返事が来るまで待つ（Firestore と同じ `Task`。§2） |
| `response.getData()` | 返事の中身。型が分からないので `Any?` |
| `as? Map<*, *>` → `?.get("result") as? String` | 中身を Map として読み、`result` の項目を文字として取り出す（§4-(141) の `as?`） |

⚠️ **地域を指定し忘れると見つからない。** `FirebaseFunctions.getInstance()`（地域なし）は既定の `us-central1` に電話する。
関数は東京に置いたので「そんな関数は無い」（`NOT_FOUND`）になる。

⚠️ **名札の綴りはコンパイラが確かめない。** `"calendarId"` を `"calenderId"` と書いても、ビルドは通り、関数側で「無い」と断られる。
アプリと関数の**両方を見比べる**。

💡 関数が `HttpsError` を投げると、アプリ側では `FirebaseFunctionsException`（例外）として届く。`try { } catch` で `Result.failure` にしておけば、今までの窓口と同じ扱いになる。

### (144) 時刻（`Instant`）を `<` `>=` で比べる ／ `sortedByDescending` — 大きい順に並べる

**時刻は数と同じように比べられる。** 「前」が小さく、「後」が大きい。

```kotlin
val now = Instant.now()
row.task.dueAt < now     // 期限が今より前 ＝ 期限切れ
row.task.dueAt >= now    // 期限が今か、今より後 ＝ これから
```

`Instant` は「比べられる型」（`Comparable`）なので、`<` `>` `<=` `>=` がそのまま使える。
`LocalDate` / `LocalTime` も同じ（Step 17-I の「開始 < 終了」の確かめもこれ）。

**`sortedByDescending { }` は `sortedBy { }`（§4-(125)）の逆向き。** 大きい順（新しい順）に並べる。

```kotlin
rows.sortedBy { row -> row.task.dueAt }            // 期限の古い順（近い順）
rows.sortedByDescending { row -> row.task.dueAt }  // 期限の新しい順
```

Descending（ディセンディング）＝「下っていく」。`{ }` の中は「何で比べるか」で、`sortedBy` と同じ。

💡 どちらも**新しい並びを作る**だけで、元の並びは変わらない（`filter` と同じ）。

### (147) チャットの発言を保存・読む道具 — `orderBy` / `add` / `FieldValue.serverTimestamp()` / `ServerTimestampBehavior.ESTIMATE`

```kotlin
messagesOf(calendarId).orderBy(FIELD_CREATED_AT)            // 時刻の古い順に並べてもらう
messagesOf(calendarId).add(data).await()                    // 住所（id）は Firestore に決めてもらう
FIELD_CREATED_AT to FieldValue.serverTimestamp()            // 時刻はサーバーが受け取った時刻を入れてもらう
getTimestamp(FIELD_CREATED_AT, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)   // まだ無ければ見込みの時刻
```

2026-11-23、Step 49-B で記録。

| 書き方 | 意味 | これまでとの違い |
|---|---|---|
| `.orderBy(項目名)` | その項目の小さい順（古い順）に並べて返してもらう | `whereEqualTo` は「絞る」、`orderBy` は「並べる」。絞り込み無しで並べ替え 1 つだけなら複合インデックスは要らない（Step 16-F で要ったのは「絞る＋別の項目で並べる」だったから） |
| `.add(Map)` | 新しい書類を作り、**住所（id）は Firestore が決める** | 予定は `.document(id).set(…)` で自分で id を作った（編集で同じ住所に上書きするため）。発言は書き直さないので id を自分で持たなくてよい |
| `FieldValue.serverTimestamp()` | 「時刻はサーバーが受け取ったときの時刻にして」という**予約の印** | 端末の時計（`Instant.now()`）はずれていることがある。チャットは全員の発言を 1 列に並べるので、全員に共通の時計（サーバー）を使う |
| `ServerTimestampBehavior.ESTIMATE` | 読むときに、サーバーの時刻がまだ付いていなければ**見込みの時刻**を入れる | 送った直後、自分の端末には書類が先に届く（Firestore の「待たずに見せる」仕組み）。その瞬間は時刻が `null` なので、そのままだと組み立てに失敗して自分の発言が一瞬消える |
| `doc.id` | 書類の住所そのもの | `getString("id")` は中身に書いた `id` を読む。`add` で作った書類は中身に `id` を書いていないので、住所の方を読む |

### (180) 並びを「見出しごと」に束ねる `groupBy` ／ 表の中身だけ作り直す `mapValues` ／ 先頭から n 個 `take(n)`（2026-12-18、Step 65-C で追記）

升目に「その日の印を早い順に 3 つ」出すために、予定の並びを**日付ごとの表**にする。

```kotlin
val marks = list                                   // 月の予定・タスク（早い順）
    .groupBy { item -> 日付 }                       // ① 日付 → その日の予定たち
    .mapValues { (_, dayItems) ->                   // ② 表の「中身」だけ作り直す
        dayItems.take(3).map { item -> 印の文字 }   // ③ 先頭 3 件 → 印の文字
    }
// できあがり：{ 12/16 → ["🏥", "●"], 12/18 → ["🏥"] }   型は Map<LocalDate, List<String>>
```

| 書き方 | 読み方 | 意味 |
|---|---|---|
| `並び.groupBy { 1 つ分 -> 見出し }` | 「見出しごとに束ねる」 | 同じ見出しになったもの同士を 1 つの並びにまとめた**表**を作る。並びの中の順番はもとのまま |
| `表.mapValues { (見出し, 中身) -> 新しい中身 }` | 「中身だけ作り直す」 | 見出しはそのままで、中身を `{ }` の答えに替えた表を作る。見出しを使わないときは `_`（§4-(155) の `{ (key, value) -> }`） |
| `並び.take(n)` | 「先頭から n 個」 | n 個より少なければ全部。並びは減らさず新しい並びを作る |

- **`associate`（§4-(173)）との違い：** `associate` は 1 つ分 → 1 組で、見出しが重なると**後のもので上書き**される。`groupBy` は重なったものを**並びにまとめて**全部残す。「同じ日に何件もある」ので `groupBy`
- 表を引くのは `表[見出し]`（§4-(156)）。載っていない見出しなら `null` が返るので `?: emptyList()` で「空の並び」にする
- 並びを 1 つの文字にするのは `joinToString("挟む文字")`（§4-(151)）。`""` なら何も挟まずつなげる

### (181) 条件に合うものを数える `並び.count { 1 つ分 -> 条件 }` ／ 角の丸い棒 `Modifier.background(色, RoundedCornerShape(50))`（2026-12-19、Step 66 で追記）

**① 数える**

```kotlin
val openCount = dayTasks.count { task -> !task.isCompleted }   // 未完了の数
```

| 書き方 | 読み方 | 意味 |
|---|---|---|
| `並び.count { 1 つ分 -> 条件 }` | 「条件が『はい』のものを数える」 | 答えは `Int`。並びは変えない |
| `並び.size` | 「全部の数」 | 条件なしで全部数えるならこちら |

- `filter { 条件 }.size` と同じ答えになるが、`count` は**途中の並びを作らない**ので短く書けて無駄もない（§4-(95) `filter`）

**② 角の丸い棒を描く**

```kotlin
Box(
    modifier = Modifier
        .width(24.dp)
        .height(thickness)
        .background(color, RoundedCornerShape(50)),
)
```

| 書き方 | 意味 |
|---|---|
| `Modifier.background(色, 形)` | その形で色を塗る。`Surface` を使うほどでもない、中身の無い飾りに向く |
| `RoundedCornerShape(50)` | 角の丸みを「短い辺の 50%」にする。棒なら両端がちょうど半円になる。`CircleShape` は正方形を丸にする形（§3-(97)） |

- 中身の無い `Box` は、`width` と `height` を決めないと大きさが 0 で何も見えない

### (151) 2 人から決まる住所 `sorted().joinToString("_")` ／ 表（Map）を保存する・読む（2026-11-24、Step 51-C で追記）

**① DM の部屋の id を作る。**

```kotlin
val chatId = listOf(me.uid, otherUid).sorted().joinToString("_")
// 自分 "bbb"・相手 "aaa" → ["bbb", "aaa"] → ["aaa", "bbb"] → "aaa_bbb"
```

| 部分 | 意味 |
|---|---|
| `listOf(a, b)` | 2 つを並べたリストを作る |
| `.sorted()` | 小さい順（文字なら辞書の順）に並べ替えた**新しい**リスト（`sortedBy { }` の、基準が中身そのもの版。§4 の `sortedBy` と同じく元は変わらない） |
| `.joinToString("_")` | 中身を `"_"` を挟んでつなげ、1 つの文字にする |

**なぜ並べ替えるのか。** A さんが開くと `[A, B]`、B さんが開くと `[B, A]` になる。そのままつなぐと
`A_B` と `B_A` の 2 部屋ができてしまう。**先に順番を決めてしまえば、誰が開いても同じ住所**になる
（招待状の id を `「カレンダーid」_「メール」` に決めたのと同じ考え方。Step 36-A）。

**② 表（Map）を書類の 1 項目として保存する。**

```kotlin
FIELD_MEMBER_NAMES to mapOf(me.uid to myName, otherUid to otherName)
// Firestore では memberNames: { "aaa": "たろう", "bbb": "はなこ" } という「項目の中の表」になる
```

`mapOf` の中の `to` は「名札 to 値」（§4 の `mapOf` と同じ）。ここでは名札が uid、値が名前。

**③ 表を読む。** `getString` のような専用の取り出し口が無いので、配列（§4-(141)）と同じく `as?` で受ける。

```kotlin
val memberNames = get(FIELD_MEMBER_NAMES) as? Map<*, *>        // 表でなければ null
val name = memberNames?.get(otherUid) as? String ?: "（名前未登録）"
```

| 部分 | 意味 |
|---|---|
| `Map<*, *>` | 「名札も値も型が分からない表」。`*` は何でも |
| `表?.get(名札)` | その名札の値を引く。無ければ `null`（表そのものが `null` なら `?.` で止まる） |
| `as? String` | 値を文字として扱ってみる。文字でなければ `null` |
| `?: "（名前未登録）"` | どこかで `null` になったら、この文字 |

### (152) `run { }` で箱の中身を作る ／ `error("…")` でわざと落とす（2026-11-25、Step 51-F で追記）

```kotlin
private val roomId: ChatRoomId = run {
    val calendarId: String? = savedStateHandle["calendarId"]
    val chatId: String? = savedStateHandle["chatId"]
    when {
        calendarId != null -> ChatRoomId.Group(calendarId)
        chatId != null -> ChatRoomId.Direct(chatId)
        else -> error("calendarId も chatId もありません")
    }
}
```

**`run { }`（ラン）** … `{ }` の中を上から実行し、**最後の行の答え**を外へ渡す。
箱（`roomId`）の中身を 1 行で書けず、途中で使う下ごしらえの箱（`calendarId` / `chatId`）が要るときに使う。
下ごしらえの箱は `{ }` の外からは見えないので、クラスの中に余計な箱が増えない。
「値を返す `if` / `when`」（§5-(68)）と同じで、**最後の行が答え**になる。

**`error("…")`（エラー）** … その場でアプリを止める（`IllegalStateException` を投げる）。
`checkNotNull`（§4-(87)）と同じ考え方で、「ここに来たら書き間違い＝バグ」の場所に置く。
黙って空の画面を出すより、すぐ止まる方が原因に気づける。

💡 `when` の `else` の枝が `error(…)` だと、その枝は「答えを返さない（止まる）」ので、
残りの枝の答え（`ChatRoomId`）だけで型が決まる。だから `roomId` は `?` の付かない `ChatRoomId` にできる。

### (153) 並びをつなげる `並び + 並び` ／ 無い時刻を「いちばん古い時刻」として扱う `?: Instant.EPOCH`（2026-11-30、Step 51-H で追記）

```kotlin
(groupRows + directRows)                                   // 2 つの並びを 1 つにつなげる
    .sortedByDescending { row -> row.lastMessageAt ?: Instant.EPOCH }   // 新しい順。時刻が無い行は下へ
```

| 書き方 | 札 | 意味 |
|---|---|---|
| `並びA + 並びB` | 〔係〕（`+` も中身は係） | A の後ろに B をつないだ**新しい並び**を作る。A も B も書き換わらない（`val` のまま）。中身の〔型〕がそろっている（どちらも `List<ChatListRow>`）ときだけ使える |
| `( … ).sortedByDescending { }` | 〔係〕 | `( )` で先に「つなげた並び」を作ってから、その並びの〔係〕を呼ぶ。`( )` が無いと `directRows.sortedByDescending` だけが先に動いてしまう（掛け算が足し算より先なのと同じ） |
| `Instant.EPOCH` | 〔箱〕（`Instant` という〔型〕の中に用意された箱） | 「1970 年 1 月 1 日 0 時」。コンピューターの時計の**数え始め**で、ふつうに出てくる時刻の中でいちばん古い |
| `row.lastMessageAt ?: Instant.EPOCH` | | 時刻が無ければ（まだ誰も話していなければ）、いちばん古い時刻とみなす。新しい順に並べると**いちばん下**に集まる |

💡 `sortedByDescending { }` の `{ }` の答えに `null` が混ざっていても並べられるが、`null` は「いちばん小さい」として扱われ、意味が読み取りにくい。
`?: Instant.EPOCH` と書いておくと「無い行は下へ」という意図がコードに残る。

💡 マップ同士の `+`（Step 44-A の `toMap() + (FIELD_UPDATED_BY to myUid)`）も同じ「つなげた新しいものを作る」係。並びでもマップでも `+` は元を書き換えない。

### (155) 型の外から足す「計算する val」（拡張プロパティ）／ 表を 1 組ずつ受け取る `{ (key, value) -> }`（2026-12-01、Step 52-A で追記）

**① 拡張プロパティ `val 型.名前: 型 get() = …`**

```kotlin
val ChatRoomId.readKey: String
    get() = when (this) {
        is ChatRoomId.Group -> "group_$calendarId"
        is ChatRoomId.Direct -> "dm_$chatId"
    }
```

- §4-㊱ の拡張関数（`fun Instant.toListTime()`）の、**`( )` の要らない版**。`roomId.readKey` と、〔箱〕のように読める
- 中身は箱にしまってあるのではなく、**読むたびに `get()` の右が計算される**（§4-(135) の `isEmailVerified` と同じ）
- `this` は「`.readKey` の左に来た札」。`is ChatRoomId.Group` の枝の中では、その札の `calendarId` をそのまま書ける（スマートキャスト）
- ⚠️ `sealed interface` の `{ }` の**外**に書くので、子の名前は `ChatRoomId.Group` と親の名前から書く（中なら `Group` だけでよかった）

**② `表.mapNotNull { (key, value) -> … }.toMap()`**

```kotlin
raw.mapNotNull { (key, value) ->                       // 表（Map）を 1 組ずつ：見出しを key、中身を value に受け取る
    val time = (value as? Timestamp)?.toDate()?.toInstant()
    if (key is String && time != null) key to time else null   // 使える組だけ「key to time」の組にする
}.toMap()                                              // 組の並びを、表に戻す
```

| 書き方 | 意味 |
|---|---|
| `{ (key, value) -> }` | `( )` で包むと、1 組を**2 つの〔箱〕に分けて**受け取れる（分解。`for ((k, v) in 表)` と同じ考え方） |
| `key to time` | 見出しと中身の**組**を作る（§4-(151) の `mapOf(a to b)` の `to` と同じ） |
| `.toMap()` | 「組の並び」を表（`Map`）に作り直す |

Firestore から届く表は「中身の分からない `Map<*, *>`」なので、見出しが文字・中身が時刻の組だけを拾って、`Map<String, Instant>` に作り直している。

### (156) 表から 1 つ引く `表[見出し]` ／ 3 本の管を束ねる `combine(A, B, C) { a, b, c -> }`（2026-12-07、Step 52-C で追記）

**① `表[見出し]` — 表（`Map`）から、その見出しの中身を 1 つ引く**

```kotlin
lastReadAt[roomId.readKey]     // 「最後に読んだ時刻」の表から、このトークの見出しの時刻を引く
```

| 書き方 | 札 | 意味 |
|---|---|---|
| `lastReadAt` | 〔箱〕 | 表（`Map<String, Instant>`）。見出し → 時刻 |
| `[ … ]` | — | 「〜の欄の中身」。§4-(151) の `表.get(見出し)` の**短い書き方**で、中身は同じ |
| `roomId.readKey` | 〔箱〕（計算する val。§4-(155)） | 引きたい見出し（`"group_abc"` など） |
| 答えの〔型〕 | — | `Instant?`。表にその見出しが**無ければ `null`**（一度も開いていないトーク） |

辞書で言葉を引くのと同じ。見出しが載っていれば説明が、載っていなければ「無し」が返る。
`?` が付くのは「載っていないかもしれない」から。だから `isUnread` の引数も `readAt: Instant?` にしてある。

💡 §4-(151) で `memberNames?.get(otherUid)` と `.get` を使ったのは、表そのものが `null` かもしれず `?.` が要ったため。表が必ずある（`Map` に `?` が無い）ときは `[ ]` で書ける。

**② `combine` は 3 本でも束ねられる**

```kotlin
combine(
    chatRepository.observeMyGroupChats(uid),       // 1 本目 → groups
    chatRepository.observeMyDirectChats(uid),      // 2 本目 → directs
    chatReadRepository.observeLastReadAt(uid),     // 3 本目 → lastReadAt
) { groups, directs, lastReadAt -> … }
```

§2-(143) の②と同じ。**管を並べた順に、`{ }` の左の名前に入る**（1 本目が `groups`、3 本目が `lastReadAt`）。
3 本のどれか 1 本が流れてきたら、残りの「最後の値」と組にして `{ }` が動く。トーク画面で読む（名刺が書き換わる）と 3 本目が流れ、行が作り直されて赤い点が消える。

### (157) 約束（interface）の引数に既定値を書く — 実装（override）には書かない（2026-12-08、Step 53-A で追記）

```kotlin
// 約束（domain/repository/ChatRepository.kt）
suspend fun sendMessage(roomId: ChatRoomId, text: String, attachment: ChatAttachment? = null): Result<Unit>

// 実装（data/repository/ChatRepositoryImpl.kt）
override suspend fun sendMessage(roomId: ChatRoomId, text: String, attachment: ChatAttachment?): Result<Unit> = …
```

| 書き方 | 意味 |
|---|---|
| 約束の側の `= null` | 呼ぶ人が 3 つ目を書かなければ `null` を渡したことにする（§4-(57) の既定値と同じ）。今までの `sendMessage(roomId, text)` が直さずにそのまま動く |
| 実装の側に `= null` が無い | 既定値は**約束の側にしか書けない**（`override` に書くと「書けません」とビルドが止まる）。約束に書いた既定値が、実装を呼ぶときにも使われる |

お品書き（約束）に「ご飯の量：指定が無ければ普通盛り」と書いておけば、厨房（実装）は毎回それに従う、というたとえ。
厨房が勝手に「指定が無ければ大盛り」と別の決まりを持てると、注文した人が混乱するので、決まりはお品書きの 1 か所にしか書けない。

### (160) 並びの 1 つずつから並びを作って 1 本につなぐ `flatMap { }` ／ 条件に合うものを除く `filterNot { }`（2026-12-08、Step 53-F で追記）

```kotlin
val candidates = sources.flatMap { (calendarId, calendarName) ->
    scheduleRepository.observeItems(calendarId, from, to).first()   // カレンダー 1 つ → 予定の並び
        .filterNot { item -> item is ScheduleItem.Task && item.isCompleted }
        .map { item -> AttachCandidate(item.toChatAttachment(), calendarName) }
}
```

| 道具 | 1 つから何ができる | 結果 |
|---|---|---|
| `map { }`（§4-(143)） | 1 つ | 元と同じ数の並び |
| `flatMap { }` | **並び**（0 個でも 5 個でも） | それを全部つなげた 1 本の並び（`[[a, b], [], [c]]` → `[a, b, c]`） |
| `filter { }`（§4-(95)） | — | 条件に**合う**ものだけ残す |
| `filterNot { }` | — | 条件に**合う**ものを除く（`filter { !(…) }` と同じ） |

`{ (calendarId, calendarName) -> }` は、組（`id to 名前`）を 2 つの名前に分けて受け取る書き方（§4-(155) の `{ (key, value) -> }` と同じ）。

### (162) 設定の紙を `{ }` で組み立てる `firestoreSettings { … }`（2026-12-08、Step 54 で追記）

```kotlin
val settings = firestoreSettings {
    setLocalCacheSettings(
        memoryCacheSettings {
            setGcSettings(memoryEagerGcSettings { })
        }
    )
}
```

| 部分 | 読み方 | 意味 |
|---|---|---|
| `firestoreSettings { }` | 〔係〕 | 「Firestore の設定の紙」を作る。`{ }` の中で項目を書き込み、閉じたところで紙ができあがる |
| `setLocalCacheSettings(…)` | 〔係〕 | 写し（キャッシュ）をどこに置くか |
| `memoryCacheSettings { }` | 〔係〕 | 「メモリに置く」という紙（ほかに `persistentCacheSettings { }` ＝ 端末のファイルに置く、がある） |
| `setGcSettings(memoryEagerGcSettings { })` | 〔係〕 | いらなくなった写しの捨て方。Eager（イーガー）＝「待たずにすぐ」。見張りが外れた書類の写しはすぐ捨てる |

- `係 { }` の形は、`{ }` の中で「作りかけの紙」に書き込む書き方（**ビルダー**＝組み立て係）。`mapOf(a to b)` のように 1 行に並べるより、入れ子の設定を読みやすく書ける
- `{ }` の中に何も書かない `memoryEagerGcSettings { }` は「既定のままで作る」という意味
- できた紙は `窓口.firestoreSettings = 紙` で窓口に渡す。⚠️ 窓口を**初めて使う前**にしか渡せない（あとから渡すと落ちる）。だから Hilt が窓口を初めて作る `FirebaseModule` で渡す

### (163) 集まり（Set）に 1 つ足す・1 つ除く `集まり + 1 つ` ／ `集まり - 1 つ`（2026-12-13、Step 55-D で追記）

```kotlin
state.copy(
    checkedLinkIds = if (calendarId in state.checkedLinkIds) state.checkedLinkIds - calendarId
                     else state.checkedLinkIds + calendarId
)
```

| 書き方 | 結果 |
|---|---|
| `集まり + 1 つ` | 1 つ増えた**新しい**集まり（もう入っていれば、そのまま。Set は同じものを 2 つ持たない） |
| `集まり - 1 つ` | 1 つ減った**新しい**集まり（入っていなければ、そのまま） |
| `1 つ in 集まり` | 入っているか（§4-(93)） |

- 元の集まりは書き換わらない（`List` の `+`（§4-(153)）と同じ）。だから `copy(… = 新しい集まり)` で状態の箱に入れ直す
- チェックの付け外し（反転）は「入っていれば除く、無ければ足す」の `if` 式（§5-㊳）1 つで書ける

### (167) 日付を文字にする・文字から戻す `"…$date"` ／ `LocalDate.parse(文字)`（2026-12-14、Step 57 で追記）

```kotlin
fun scheduleEdit(date: LocalDate) = "schedule_edit?date=$date"        // → "schedule_edit?date=2026-12-14"

val initialDate: LocalDate? = savedStateHandle.get<String>("date")?.let { LocalDate.parse(it) }
```

| 書き方 | 意味 |
|---|---|
| `"…$date"` | `LocalDate` を文字に入れると、`toString()` が呼ばれて `年-月-日`（ISO の形。例 `2026-12-14`）になる |
| `LocalDate.parse("2026-12-14")` | その形の文字を `LocalDate` に戻す。形が違う文字だとエラーで落ちる |
| `savedStateHandle.get<String>("date")` | 住所の欄から文字として受け取る。欄が無ければ `null` |
| `?.let { LocalDate.parse(it) }` | `null` でなければ日付に戻す。`null` ならそのまま `null`（§1 の `?.let`） |

**住所に載せられるのは文字だけ**なので、渡すときに文字にして、受け取った側で日付に戻す。
`toString()` と `parse()` は同じ形（ISO）を使うので、行って戻ってくると同じ日付になる。

### (173) 並びを「見出し → 中身」の表にする `並び.associate { 1 つ分 -> 見出し to 中身 }`（2026-12-18、Step 60 で追記）

```kotlin
val profiles: Map<String, ChatProfile> = members.associate { member ->
    member.uid to ChatProfile(name = …, photoUrl = …, …)
}
profiles[message.senderUid]   // 見出し（uid）で引く。無ければ null（§4-(156)）
```

| 部品 | 意味 |
|---|---|
| `associate { … }` | 並びの 1 つずつから「見出し to 中身」の組を作り、全部を 1 つの表（`Map`）にまとめる |
| `見出し to 中身` | 組の作り方（§4-㉟ の `mapOf` と同じ） |

**なぜ表にするのか。** 発言は何十個もあり、それぞれ「送った人の今の名前」が要る。並びのままだと発言ごとに `firstOrNull { }` で探し直すことになるが、
表にしておけば `表[uid]` の 1 回で引ける（Step 52 の `lastReadAt[readKey]` と同じ）。

### (186) 小数の型 `Double` ／ 書類の中の表を自前の型に組み立てる（2026-12-22、Step 81-B で追記）

**① `Double`（ダブル）— 点の付いた数（小数）の〔型〕**

| 〔型〕 | 入るもの | このアプリの例 |
|---|---|---|
| `Int` | 点の無い数（整数） | リマインダーの「何分前」`reminderMinutesBefore` |
| `Long` | 点の無い、もっと大きな数 | Firestore の `getLong(…)` が返す数 |
| `Double` | **点の付いた数** | 緯度 `35.658`・経度 `139.701`（Step 81） |

緯度・経度は小数なので `Int` には入らない（入れると `35` で切れて、地図の点が数十 km ずれる）。
`Double?` のように `?` を付けると「小数、または無し」（§1 の `?` と同じ）。Firestore は小数をそのまま保存・読み込みできるので、`Date` のような変換は要らない。

**② 書類の中の表 → 自前の型（`toPlace()`）**

§4-(151) の③「表を読む」に、`Place(…)` を組み立てるところまで足した形。

```kotlin
val map = get(FIELD_PLACE) as? Map<*, *> ?: return null      // 表でなければ「場所なし」
val name = map[FIELD_PLACE_NAME] as? String ?: return null   // 必ず要るもの：無ければ全体を null
latitude = map[FIELD_PLACE_LAT] as? Double                   // 無くてもよいもの：null のまま入れる
```

| 部分 | 読み方 |
|---|---|
| `as? Map<*, *> ?: return null` | 「表として読めなければ、この係の答えは null（場所なし）」。`?:` の右に `return` を置ける（§4-㊵） |
| `map[名札]` | 表から 1 つ引く（§4-(156)） |
| `as? Double` | 小数として読めればそれ、読めなければ `null`（§4-(141)） |

**必ず要る項目には `?: return null`、無くてもよい項目には付けない。** `toScheduleItem()` で必須の項目に `?: throw` を付けたのと同じ考え方だが、
場所は「予定そのもの」ではないので、壊れていても予定ごと捨てず、**場所だけ無かったことにする**（`throw` ではなく `return null`）。

### (191) 検索の「土台」に絞り込みを足す `base.whereEqualTo(…)` ／ 同じものを 1 つにまとめる `distinctBy { }`（2026-12-31、Step 82-B で追記）

**① 土台に足すと、新しい検索ができる（土台は変わらない）**

```kotlin
val base = firestore.collection("events").whereEqualTo("calendarId", calendarId)
val publicItems = base.whereEqualTo("isPrivate", false)   // base ＋ 絞り込み 1 つ
val mineItems   = base.whereEqualTo("createdBy", myUid)   // base ＋ 別の絞り込み 1 つ
```

- Firestore の検索（`Query`）は、`.whereEqualTo(…)` を付けるたびに**新しい検索を作って返す**。元の `base` は書き換わらない
- だから同じ土台から、絞り込みの違う 2 本を作れる。コピー機で原本をコピーして、コピーにだけ書き足すイメージ
- `.whereEqualTo(名札, 値)` は何個でも重ねられる。ぜんぶ「かつ」（両方に当てはまるものだけ）

**② `distinctBy { }`（ディスティンクト・バイ）— 同じものが 2 回出てきたら 1 つにする**

```kotlin
(public + mine).distinctBy { item -> item.id }
```

- 読み方：「並びを先頭から見ていき、`{ }` の答え（ここでは id）が**前に出てきたものと同じなら捨てる**」
- 自分が作った公開の予定は、「公開」の並びにも「自分が作った」の並びにも入る。つなげると 2 回出るので、id で 1 つにまとめる
- `distinct()`（`{ }` なし）は中身が丸ごと同じものだけをまとめる。`distinctBy` は「何で同じとみなすか」を `{ }` で決められる

## §5 判定（条件分岐）

### ㉑ `if (条件) { }` — 条件が成り立つときだけ実行

```kotlin
if (uiState.isLoginSuccess) onLoginSuccess()
```

`()` の中が「はい/いいえ」で答えられる問い。「はい」のときだけ `{ }`（§1-⑥）の中が動く。
やることが1行だけなら `{ }` を省略できる（上の例がそれ）。

### ㉒ `==` と `&&`

| 記号 | 読み方 | 意味 |
|---|---|---|
| `==` | 「〜と同じ」 | 左右の中身が等しいか |
| `!=` | 「〜と違う」 | 等しくないか |
| `&&` | 「かつ」 | 左も右も成り立つか |
| `\|\|` | 「または」 | どちらか一方でも成り立つか |

⚠️ `=`（1個）は「箱に入れる」（§1-①）、`==`（2個）は「同じか確かめる」。**まったく別物。**

### (81) `==` と `&&` の順番 — カッコが無くても読み違えない

㉒ の記号を 1 行に混ぜると、どちらが先に計算されるか迷う。

```kotlin
it.allDay && value == ScheduleItemType.EVENT
```

**先に計算されるのは `==`。** `&&` は最後。カッコを補うとこう読める。

```kotlin
it.allDay && (value == ScheduleItemType.EVENT)
```

算数で `1 + 2 × 3` の `×` が先に計算されるのと同じ**優先順位**の決まりがある。

| 強さ | 記号 | 種類 |
|---|---|---|
| 強い（先） | `==` `!=` `<` `>` | 比べる |
| 弱い（後） | `&&` | かつ |
| もっと弱い | `\|\|` | または |

「まず**それぞれを比べて** はい/いいえにし、**そのあと繋ぐ**」と覚える。
`(it.allDay) && (value == …)` のように、`&&` の左右がそれぞれ
はい/いいえになっていれば正しく読めている。

💡 **迷ったらカッコを書いてよい。** 意味は変わらず、読み手には親切。
`&&` と `||` を混ぜるときは特に、カッコで意図を示した方が安全。

**左が `false` なら右は計算されない**（ショートサーキット＝短絡）。

```kotlin
user != null && user.name == "太郎"   // 左が false なら user.name に触らない
```

この性質のおかげで、`null` チェックと中身の判定を 1 行に書いても落ちない。

### ㊽ `!` — 「〜でない」（はい/いいえをひっくり返す）

名前の**前**に付く `!`（エクスクラメーション）は、はい/いいえを反転する記号。

| 書き方 | 読み方 |
|---|---|
| `snapshot.exists()` | 存在する？ |
| `!snapshot.exists()` | 存在**しない**？ |

`exists()` のように `Boolean`（はい/いいえ）を返すものに付けて、`if` の条件を反転させる。

```kotlin
if (!snapshot.exists()) { ... }   // 存在しないなら、中を実行
```

⚠️ **㉒ の `!=` とは別物。**

| 記号 | 相手の数 | 意味 |
|---|---|---|
| `!` | **1 つ** | そのはい/いいえを反転する |
| `!=` | **2 つ** | 左右が等しくないか調べる |

💡 `if (snapshot.exists() == false)` と書いても同じ意味だが、`!` の方が短いのでこちらが普通。

### ㊳ `when` は「値を返す式」としても使える

㉙ では「分岐＝やることを選ぶ」として出てきたが、`when` は**答えを返す**使い方もできる。

```kotlin
val extra = when (this) {
    is ScheduleItem.Event -> mapOf("type" to "event", ...)   // Event ならこれが答え
    is ScheduleItem.Task  -> mapOf("type" to "task",  ...)   // Task ならこれが答え
}
```

`->` の**右側が、その場合の答え**。左の `val extra`（§1-①）にその答えが入る。

`sealed`（§7-㉘）な型に対しては全部の枝を書けば `else` は要らない。
逆に書き漏らすとコンパイルエラーになる（値を返す `when` は「答えが決まらない場合」を許さないため）。

### (68) `if` も値を返す式 — ただし `else` が必須になる

㊳ の `when` と同じことが `if`（㉑）でもできる。**2択のときは `if` の方が短い。**

```kotlin
val subText = if (item.allDay) "終日" else "時間あり"
```

`if` の後ろが「はい」のときの答え、`else` の後ろが「いいえ」のときの答え。
それが左の `val subText`（§1-①）に入る。

⚠️ **値として使うときは `else` を省略できない。**

```kotlin
val x = if (a) "はい"              // ❌ a が false のとき箱に何を入れるか決まらない
if (a) doSomething()               // ✅ こちらは「やるだけ」なので else は要らない
```

㉑ の「条件が成り立つときだけ実行する」使い方と、この「答えを選ぶ」使い方の違いは
**左辺に `val 名前 =` があるかどうか**で見分けられる。理由は㊳の `when` とまったく同じで、
**箱には必ず何かが入らないといけない**から。

💡 3択以上になったら `if` / `else if` を並べるより、主語なしの `when { }`（(64)）の方が読みやすい。

### (53) `where〇〇("A", B)` の読み方 — 名前が述語になっている

Firestore の絞り込みでは、`==` や `>=` といった**記号を書かない**。
記号の意味は**命令の名前そのものに入っている**。

> **`.where〇〇("A", B)` ＝ 「A が B 〇〇」**

- 1つ目（`"..."` の名札）が**主語**（§1-(52)）
- 2つ目が**比べる相手**
- **命令の名前が述語**

| 命令 | 名前の意味 | 記号でいうと | 読み方 |
|---|---|---|---|
| `whereEqualTo` | equal to | `==` | A が B **と等しい** |
| `whereGreaterThanOrEqualTo` | greater than or equal to | `>=` | A が B **以上** |
| `whereGreaterThan` | greater than | `>` | A が B **より大きい（後）** |
| `whereLessThan` | less than | `<` | A が B **より小さい（前）** |
| `whereLessThanOrEqualTo` | less than or equal to | `<=` | A が B **以下（以前）** |

⚠️ 順番は入れ替わらない。`whereLessThan("sortAt", x)` は必ず「`sortAt` が `x` より小さい」。

💡 `LessThan` の本来の意味は「より小さい」。**入れた値の種類で日本語訳だけ変わる。**
日時なら「より前」、数値なら「より小さい」、文字列なら「辞書順で手前」。

⚠️ カッコの中に記号を書くと壊れる。`whereEqualTo("calendarId" == calendarId)` は
「判定の答え（`false`）を材料1つだけ渡した」ことになり、`No value passed for parameter 'value'`
（パラメータ `value` に値が渡されていません）というエラーになる。

### (64) 主語なしの `when { }` — 条件を上から順に試す

㉙ の `when (item) { ... }` は「**この値**が何か」で分岐する形だった。
`( )` を書かずに `when { }` とすると、**条件を上から順に試す**形になる。

```kotlin
when {
    uiState.isLoading -> ぐるぐるを出す
    uiState.errorMessage != null -> エラー文言を出す
    uiState.items.isEmpty() -> 「予定はありません」を出す
    else -> 一覧を出す
}
```

- `->` の**左が条件**（はい/いいえで答えられる問い。§5-㉑）
- **上から順に試し、最初に当てはまった 1 つだけ**が実行される（§6-㉕ の `catch` と同じ）
- `if / else if / else` を何個も並べるのと同じ意味だが、**縦に揃って読みやすい**

⚠️ **順番が意味を持つ。** 上の例で `items.isEmpty()` を先頭に置くと、
読み込み中（まだ 0 件）のときに「予定はありません」と出てしまう。
**「まだ分からない」→「異常」→「空」→「正常」**の順に並べるのが定石。

⚠️ 値を返す `when`（㊳）として使うときは `else` が必須。条件の羅列では
「全部の場合を書いた」と Kotlin が保証できないため。

### ㉓ 全部大文字の名前 — 定数

```kotlin
GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
```

`ABC_DEF` のように**全部大文字＋アンダースコア**の名前は、**中身が絶対に変わらない値**（定数）という印。
中身は決まった文字列や数値で、ライブラリ側が「この合言葉を使ってね」と用意している。
自分で文字列を手打ちすると打ち間違えるので、この名前を使う。

---

## §6 例外（エラーの受け止め）

### ㉔ `try { } catch (e: 型) { }` — エラーを受け止める

```kotlin
try {
    // 失敗するかもしれない処理
} catch (e: NoCredentialException) {
    // 失敗したときにやること
}
```

- `try`（トライ）＝「やってみる」。`{ }` の中で問題が起きたら、**その場で中断**して `catch` に飛ぶ
- `catch`（キャッチ）＝「受け止める」。`(e: 型)` は「飛んできたエラーを `e` という名前の箱で受け取る」（§1-①⑤に近い書き方）
- **受け止め手がいないエラーはアプリを終了させる。** ログの `FATAL EXCEPTION` がそれ

`try` の中で中断が起きると、**そこから下の行は実行されない**。だから
「失敗するかもしれない処理」と「成功した後にやること」は、まとめて `try` の中に入れる。

### ㉔-補 `= try { } catch { }` — `try` も値を返す

㊳ の `when` と同じで、`try` も**答えを返す式**として使える。

```kotlin
override suspend fun sendPasswordResetEmail(email: String): Result<Unit> = try {
    firebaseAuth.sendPasswordResetEmail(email).await()
    Result.success(Unit)                   // ← 無事に終わったときの答え（try の最後の行）
} catch (e: Exception) {
    Result.failure(e.toAuthException())    // ← コケたときの答え（catch の最後の行）
}
```

関数名のうしろの `=`（§1-①）が「この関数の答えは右側」という意味。
**try が最後まで行けば try の最後の値、途中でコケたら catch の最後の値**が関数の答えになる。

`return` を書かずに済むので、Repository の「やってみて、成功か失敗を `Result` で返す」形と相性がいい。

### ㊺ `throw` — 例外を**投げる**側

```kotlin
throw IllegalStateException("title が入っていません")
```

`throw`（スロー＝投げる）は「**ここで異常が起きた**」と宣言して処理をその場で中断する命令。
㉔ の `try` / `catch` が「受け止める」側なら、これが「飛ばす」側。

投げられた例外は、誰かが `catch` するまで**呼び出し元へ順に遡っていく**。

```
toScheduleItem() の中で throw
  ↓ 呼び出し元へ遡る
getItem() の try の中だったので catch が受け止める
  ↓
Result.failure(e) になって画面まで届く（㊷）
```

つまり **`throw` してもアプリは落ちない**（受け皿がある限り）。
「壊れたデータで無理やりモデルを作る」より「失敗として正直に返す」方が安全、という判断。

`IllegalStateException`（イリーガル・ステート＝ありえない状態）は標準で用意されている例外の型。
「起きるはずのないことが起きた」ときに使う。

**`?:` と組み合わせると型が変わる。**

```kotlin
val title = getString("title") ?: throw IllegalStateException("title が無い")
```

`getString()` の戻り値は `String?` だが、この 1 行を通ると `title` は **`String`（`?` なし）**になる。
`null` の場合は先に進まないと Kotlin が理解するため。
**`?:` + `throw` は「null を潰して確実な値にする」定石**（⑯⑮㊻と合わせて使う）。

### ㉕ `catch` は複数並べられる — 上から順に照合される

```kotlin
try {
    ...
} catch (e: NoCredentialException) {      // 具体的
    ...
} catch (e: GetCredentialException) {     // おおまか（上の親分）
    ...
}
```

飛んできたエラーが**上から順に**「この型に当てはまるか」照合され、
**最初に当てはまった1つだけ**が実行される。

⚠️ **具体的なものを上、おおまかなものを下に書く。**
順番を逆にすると、おおまかな方が先に全部受け止めてしまい、下の具体的な `catch` に永久に来ない。

### ㉖ `${ }` — 文字列の中に値を差し込む

```kotlin
"ログインに失敗しました（${e.type}）"
```

`"..."` の中で `${ }` と書くと、その中身が計算されて文字列に埋め込まれる（文字列テンプレート）。
`"..." + e.type + "..."` と繋ぐより読みやすい。

⚠️ **`$名前` の直後に `_` や英数字が続くときは `{ }` を省けない**（2026-11-16、Step 36-A で追記）。

| 書き方 | Kotlin の読み方 | 結果 |
|---|---|---|
| `"$calendarId_$email"` | 「`calendarId_` という名前の変数」＋「`email`」 | `_` は名前に使える文字なので、名前の続きだと思われる。`calendarId_` は無いので**エラー**（`Unresolved reference`） |
| `"${calendarId}_$email"` | 「`calendarId`」＋「`_`」＋「`email`」 | `{ }` で名前の終わりを示しているので正しく区切れる |

`/` や `（` のように**名前に使えない文字**が続くなら省いてよい（§4-(124) の `"calendar_members/$calendarId"` は `$` が最後なので問題ない）。
迷ったら `{ }` を付けておけば必ず正しく読まれる。

---

### (164) 自分専用のエラーの種類を作る `class 〇〇Exception(…) : Exception(…)` ／ 種類で見分ける `e is 〇〇Exception`（2026-12-13、Step 56-B で追記）

```kotlin
class ScheduleNotFoundException(itemId: String) : Exception("予定が見つかりません(id=$itemId)")

throw ScheduleNotFoundException(itemId)              // 作って投げる

val error = result.exceptionOrNull()                 // Result の中のエラー（成功なら null）
if (error is ScheduleNotFoundException) { … }        // 「消された」のときだけ
```

| 書き方 | 読み方 | 意味 |
|---|---|---|
| `class A(x: String) : Exception("…")` | A は Exception の一種 | `:` の右が親（§7）。親に「何が起きたか」の一言を渡す |
| `(itemId: String)` | `val` が無い | 作るときに受け取るだけで、箱として持ち続けない（§7-(88)）。一言に使えば十分 |
| `throw A(…)` | A を作って投げる | `IllegalStateException(…)` と同じ形。`throw` の右は「作ったエラー」 |
| `result.exceptionOrNull()` | 封筒の中のエラー、無ければ null | `getOrNull()` の逆側 |
| `e is A` | e は A の一種か | `Boolean`。`when` の `is ScheduleItem.Task ->` と同じ見分け方 |

**なぜ専用の種類を作るのか。** `IllegalStateException` は「どこかがおかしい」全般に使う汎用の種類で、
受け取った側は「消されたのか、ほかの理由か」を見分けられない。名前の付いた種類にすると、`is` で**理由ごとに扱いを変えられる**
（Step 56：消された → 鳴らさない／電波が無い → 予約時の題名で鳴らす）。
`AuthException`（ログインの失敗）も同じ考え方で作ってある。

## §7 クラスの種類

### ㉗ `data class` — データを入れる箱

```kotlin
data class User(val uid: String, val email: String?)
```

「値を持ち運ぶだけ」のクラス。`data` を付けると、Kotlin が以下を自動で用意してくれる。

- `toString()` … 中身を読める文字列にする（ログに出すときに便利）
- `equals()` … **中身が同じなら同じ**とみなす比較（付けないと「同じ箱かどうか」の比較になる）
- `copy()` … 一部だけ変えた複製を作る（`it.copy(email = "...")` はこれ）

`_uiState.update { it.copy(...) }` が書けるのは `UiState` が `data class` だから。

⚠️ **プロパティ（引数）が最低1つ必要。** カッコの中が空だと
`Data class must have at least one primary constructor parameter`
（data class には少なくとも1つのコンストラクタ引数が必要です）というエラーになる。

中身が1つも無ければ、比較すべきものも複製すべきものも無く、`data` を付ける意味が消えるため。

### (57) `val x: T = 既定値` — 省略できる引数（デフォルト値）

```kotlin
data class CalendarUiState(
    val items: List<ScheduleItem> = emptyList(),
    val isLoading: Boolean = true,
)
```

`=` の右は「**書かなかったときに使われる値**」。渡さずに済ませられる。

| 呼び方 | 結果 |
|---|---|
| `CalendarUiState()` | 全部デフォルト値 |
| `CalendarUiState(isLoading = false)` | 指定したものだけ差し替え（§1-⑤ の名前付き引数と併用） |

⚠️ **これで `=` は3種類目。** 見分けは「どこに書いてあるか」。

| 場所 | 意味 | 参照 |
|---|---|---|
| 文の途中 `val a = b` | 箱に入れる | §1-① |
| `()` の中・**呼ぶ側** | 荷札（名前付き引数） | §1-⑤ |
| `()` の中・**宣言側** | **既定値** | (57) |

💡 これがあるので `MutableStateFlow(LoginUiState())` のように**空のカッコ**で初期状態を作れる。
`data class` の `copy()`（㉗）が「一部だけ変えた複製」を作れるのも、この仕組みのおかげ。

### (79) 既定値は「前の引数」を参照できる

(57) の既定値（`=` の右）には、**その引数より上に書いた引数の名前**をそのまま使える。

```kotlin
data class ScheduleEditUiState(
    val startDate: LocalDate = LocalDate.now(),
    val endDate: LocalDate = startDate,              // ← 上の startDate を使える
    val startTime: LocalTime = LocalTime.now(),
    val endTime: LocalTime = startTime.plusHours(1), // ← 同上
)
```

上から順に決まっていくので、**下は上を見られるが、上は下を見られない**。
順番を入れ替えると `Variable 'startDate' must be initialized`
（変数 `startDate` が初期化されていません）というエラーになる。

💡 「終了は開始と同じ日」「終了は開始の1時間後」といった**関係**を既定値として書けるので、
同じ計算を ViewModel 側に書かずに済む。

⚠️ **既定値が効くのは「作られるとき」の 1 回だけ。** あとから
`copy(startTime = …)`（㉗）で開始を変えても、**終了は自動でついてこない**。
連動させたいなら ViewModel の変更用の関数の中で明示的に書く。

### (72) `enum class` — 選択肢を数え上げる型

「取りうる値がこれだけ」と決まっているものを表す型。

```kotlin
enum class ScheduleItemType {
    EVENT,
    TASK,
}
```

使うときは `ScheduleItemType.EVENT` のように**型の名前を頭に付ける**。

**なぜ `Boolean` や `String` で済ませないのか。**

| 書き方 | 困ること |
|---|---|
| `val isTask: Boolean` | 3 種類目（例：メモ）が増えたとき破綻する。`false` が何を指すか名前から分からない |
| `val type: String` | `"event"` を `"Event"` と書き間違えてもコンパイルが通る（§4-(52) と同じ罠） |
| `val type: ScheduleItemType` | **打ち間違いはコンパイルエラー。**候補も補完で出る |

⚠️ **`sealed class`（㉘）との違い。**

| | 使い分け |
|---|---|
| `enum class` | 選択肢それぞれが**追加のデータを持たない**。ただの名札 |
| `sealed class` | 選択肢ごとに**持つデータが違う**（`Event` は開始/終了、`Task` は期限） |

`ScheduleItem` が `sealed class` なのは中身が違うから。
`ScheduleItemType` が `enum class` なのは「どっちを選んだか」だけを表すから。

💡 `when` で分岐すると `sealed class` と同じく**全部の枝を書けば `else` が要らない**（§5-㊳）。

### ㉘ `sealed class` — 仲間を数え上げられる型

```kotlin
sealed class ScheduleItem {
    data class Event(...) : ScheduleItem()
    data class Task(...) : ScheduleItem()
}
```

`sealed`（シールド）＝「封をした」。**仲間はここに書いた分だけで、外から増やせない**と宣言する。

嬉しいことが2つある。

1. **`when` で分岐すると、その中では型が確定する。** `Event` の枝では `startAt` が必ず存在する（`?` が要らない）
2. **分岐の書き忘れがコンパイルエラーになる。** 仲間の数が決まっているので Kotlin が数え上げられる

`: ScheduleItem()` は「ScheduleItem の仲間です」という宣言（継承）。

補足：`sealed interface` もある。中身（プロパティ）を持たせる必要がなく、
複数の親を持たせたいときはこちら。`SplashUiState` がその例。

### (60) `init { }` — 作られた瞬間に 1 回だけ走る場所

```kotlin
class CalendarViewModel(...) : ViewModel() {
    private val _uiState = MutableStateFlow(CalendarUiState())

    init {
        observeThisMonth()   // ← この ViewModel が作られた瞬間に実行される
    }
}
```

`init`（イニット＝ initialize＝初期化）は**クラスが作られるときに走る `{ }`**。
「箱を用意するだけでは足りず、**最初に一度やっておきたいこと**がある」ときに使う。

- 上から順に、`val` の初期化と混ざって**書いた順に**実行される
- だから `init { }` は、そこで使う `val` より**下**に書く（上に書くとまだ空）

**なぜカレンダー画面で必要か。** ログイン画面は「ユーザーがボタンを押すまで何もしない」ので
`init` が要らなかった。カレンダーは**開いた瞬間に読み込みを始めたい**ので、
誰かがボタンを押すのを待たず、`init` で自分から動き出す。

💡 `CalendarUiState.isLoading` の既定値を `true` にしたのはこのため（§7-(57)）。

### ㉚ `abstract val` — 「持っていることだけ決める」宣言

```kotlin
sealed class ScheduleItem {
    abstract val id: String   // 中身は書かない
}
```

`abstract`（アブストラクト＝抽象）は「**約束だけして、中身は子に書かせる**」という印。

- `val id: String` だけなら「id という箱があり、中身はこれ」まで決めることになる
- `abstract` を付けると「**id という箱を必ず持つこと**。何を入れるかは子が決める」になる

親（`ScheduleItem`）は「予定もタスクも id を持つ」というルールだけ決めたい。
実際の値は `Event` と `Task` がそれぞれ持つ。だから `abstract`。

嬉しいのは、**親の型のまま共通部分を触れる**こと。

```kotlin
fun show(item: ScheduleItem) {
    println(item.title)   // Event か Task か分からなくても title は必ずある
}
```

`abstract` を付けた箱を子が用意し忘れると**コンパイルエラー**になる（書き忘れ防止）。

### ㉛ `override` — 「親の約束に応える」印

```kotlin
data class Event(
    override val id: String,
    ...
) : ScheduleItem()
```

`override`（オーバーライド＝上書き）は「これは**親が `abstract` で約束した箱**の中身です」という宣言。

- Kotlin では**付け忘れるとコンパイルエラー**になる。「たまたま同じ名前の別の箱を作った」のか
  「親の約束に応えている」のかを、書き手にはっきりさせるため
- 逆に、親が約束していない名前に `override` を付けてもエラーになる

⚠️ `override val id: String` の `val`（§1-①）は省略できない。
省略すると「ただの引数」になり、箱として保持されなくなる。

### ㉙ `when` — 場合分け

```kotlin
when (item) {
    is Event -> ...
    is Task  -> ...
}
```

`if` を何個も並べる代わりの書き方。`is`（§4-⑱）と組み合わせると、
枝の中で自動的にその型として扱える（スマートキャスト）。

`sealed` な型に対して使うと**網羅チェック**が効く。値を返す `when` では、
全部の枝を書かないとコンパイルが通らない。

**型ではなく「値そのもの」でも分岐できる。**

```kotlin
when (getString("type")) {
    "event" -> ...        // 中身が "event" と等しければ
    "task"  -> ...
    else    -> ...        // どれにも当てはまらなければ
}
```

`is` を書かずに値を並べると「`==`（§5-㉒）で比べる」という意味になる。

⚠️ この形では **`else` が必須**。`String` は `sealed`（㉘）ではないので、Kotlin は
「候補がこれで全部」と保証できない。`"banana"` が入っている可能性を潰せないため。
その `else` が、想定外のデータを `throw`（§6-㊺）で止める受け皿になる。

### (85) `when` の枝をまとめる `,` と、`null` の枝

`enum`（(72)）を `when` で分けるとき、**同じ扱いでよい枝は `,` で並べて 1 本にできる**。

```kotlin
when (uiState.pickerTarget) {
    PickerTarget.START_DATE -> DateSelectDialog(...)
    PickerTarget.END_DATE   -> DateSelectDialog(...)
    PickerTarget.START_TIME,
    PickerTarget.END_TIME   -> {}     // どちらも「まだ何もしない」
    null                    -> {}     // 開いていない
}
```

- `A, B -> ...` は「A のとき**または** B のとき」。`else` と違い、**候補を名指ししている**ので
  あとで枝が増えたときにコンパイラが気づいてくれる
- `-> {}` は「**この場合は何もしない**」。空の `{ }`（§1-⑥）を書く。省略はできない
- 分けている値の型が `PickerTarget?`（`?` 付き＝§4-⑯）なら、**`null` も 1 つの枝**として書く。
  「どれも開いていない」という状態を、うっかり忘れないようにするため

⚠️ ここで `else -> {}` と書きたくなるが、**書かない方がいい**。`else` は「残り全部」なので、
あとで `PickerTarget` に `DUE_DATE` を足したとき、**黙って `else` に吸い込まれて動かない**。
名指しで並べておけば「`DUE_DATE` の枝がない」とコンパイルエラーになる。
Step 16-D-3-d で `RowStyle` にまとめたのと同じ、**直し忘れを機械に見つけさせる**という考え方。

### (86) `@OptIn(...)` — 「まだ固まっていない API を、承知の上で使う」宣言

```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeSelectDialog(...) { ... }
```

ライブラリの作者は、**まだ形が変わるかもしれない機能**に「実験中」の札を付けておくことがある。
Material3 では `@ExperimentalMaterial3Api` がその札。`TimePicker` と
`rememberTimePickerState` には付いていて、`DatePicker` にはもう付いていない
（先に固まったため）。

札が付いた機能をそのまま使うと、コンパイラが

> This declaration is experimental and its usage should be marked with '@OptIn'
> （この機能は実験中です。使うなら '@OptIn' を付けてください）

と警告する。`@OptIn` は「**将来この API の書き方が変わっても文句を言いません**」という
こちらからの返事。付ければ警告が消える。

- `OptIn`（オプトイン）＝「自分から選んで参加する」
- `::class`（§4-⑲ の `::` の仲間）＝「その型そのもの」を渡す書き方。
  `ExperimentalMaterial3Api::class` で「この札のことです」と名指ししている
- 付ける場所は、その API を使う**関数の上**が基本。ファイル全体に効かせることもできるが、
  範囲は狭いほどよい（どこで実験的機能を使っているかが見える）

⚠️ 消えるのは**警告だけ**で、リスクは消えない。ライブラリを上げたときに
この関数がコンパイルエラーになる可能性がある、と知っておく。

### (88) コンストラクタの `val` あり / なし — 「持ち続ける」か「その場で使い捨てる」か

`class 〇〇(...)` のカッコの中に書く引数は、**`val` を付けるかどうかで寿命が変わる**。

```kotlin
class ScheduleEditViewModel @Inject constructor(
    private val scheduleRepository: ScheduleRepository, // ずっと持っておく
    savedStateHandle: SavedStateHandle,                 // 作られる瞬間だけ使う
) : ViewModel() {

    private val itemId: String? = savedStateHandle["itemId"]   // ← ここでは使える
}
```

| 書き方 | 正体 | いつまで使えるか |
|---|---|---|
| `val x: T` / `private val x: T` | **プロパティ**（クラスが持つ箱。§1-①） | クラスが生きている間ずっと |
| `x: T`（`val` なし） | **ただの材料** | **作られる瞬間だけ**（プロパティの `=` の右と `init { }` の中） |

`val` なしの引数をあとから関数の中で使おうとすると、こうなる。

> `Unresolved reference: savedStateHandle`
> （`savedStateHandle` という名前が見つかりません）

**なぜ使い分けるのか。** `scheduleRepository` は保存や削除のたびに使うので持ち続ける必要がある。
`savedStateHandle` は**開かれたときに `itemId` を 1 回取り出すだけ**で、それ以降は用がない。
持ち続けると「あとから中身が変わるのでは」と読む人に思わせるうえ、
本来 1 か所で済むはずの取り出しがあちこちに散らばる元になる。**使い終わった材料は残さない。**

💡 `private` は「このクラスの中だけで使う」という印（§4-㊱ のファイル限定の `private` と同じ発想）。
画面から `viewModel.scheduleRepository` と触られては困るので付けている。

---

### (108) 1 つのファイルに複数の型を書いてよい

Kotlin は Java と違い、**ファイル名と型名を一致させなくてよい**。
1 つのファイルに型をいくつ書いても構わない。

```kotlin
// Calendar.kt
data class Calendar(...)

enum class CalendarType { PERSONAL, SHARED }   // 同じファイルに 2 つ目
```

**どう使い分けるか。**

| 置き方 | そうする場面 |
|---|---|
| 同じファイルに並べる | **片方だけでは意味をなさない**とき（`CalendarType` は `Calendar` の一部を説明する名札） |
| ファイルを分ける | **単独で意味があり、あちこちから使う**とき（`MemberRole` は名簿・画面・ルール判定で単独で出てくる） |

⚠️ `import` は**型の名前で**書く（`com.example.kotonowa.domain.model.CalendarType`）。
ファイル名は関係ないので、`Calendar.kt` に入っていても `CalendarType` として直接 import できる。

💡 `ScheduleItem.kt` の `Event` / `Task` は「同じファイルに並べる」ではなく
**`sealed class` の中に入れ子**（§7-㉘）。入れ子なので `ScheduleItem.Event` と
頭に親の名前が付く点が違う。`CalendarType` は入れ子ではないので `Calendar.` は付かない。

## §8 Android の仕組み（通知）

### (99) 通知チャンネル — 「郵便受け」を先に設置する

Android 8.0（API 26）以降、**通知は必ず「チャンネル」に属していないと表示されない**。
チャンネルは「通知の種類」ごとの受け皿で、音を鳴らすか・どれくらい目立たせるかといった設定は
**ユーザーがチャンネル単位で変更できる**（アプリ側からは上書きできない）。

```kotlin
val channel = NotificationChannel(
    "reminder",                                  // ① id（コードから指す名前）
    "リマインダー",                               // ② 設定画面に出る表示名
    NotificationManager.IMPORTANCE_DEFAULT,      // ③ 重要度
)
val manager = getSystemService(NotificationManager::class.java)
manager.createNotificationChannel(channel)
```

| 引数 | 何を渡すか |
|---|---|
| ① id | **コードから指すための文字列**。通知を作るときも同じ id を渡す（§4-(52) の「名札は文字列」と同じ話） |
| ② 表示名 | 端末の「設定 → アプリ → 通知」に出る名前。**ユーザーが読む日本語** |
| ③ 重要度 | `IMPORTANCE_HIGH`（音＋画面上部に出る）／`DEFAULT`（音あり）／`LOW`（音なし）など |

**作る場所は `Application`。** どの画面より先に 1 回だけ走る場所（`KotonowaApplication`）で作る。
**同じ id で何度呼んでも増えない**（2 回目以降は無視される）ので、毎回起動時に呼んで構わない。

⚠️ **チャンネルを作らずに通知を出すと、エラーも出ないまま何も表示されない。**
「通知が鳴らない」ときに最初に疑う場所。

⚠️ **後から重要度を変えても、すでに作られたチャンネルには反映されない**（ユーザーの設定を
アプリが勝手に上書きしないため）。変えたいときは id を変えるか、アプリを入れ直す。

💡 `minSdk 26` を選んだ理由がこれ（要件定義書 §2）。API 26 未満に対応すると
「チャンネルがある世界」と「ない世界」の分岐を書く必要がある。

### (100) `POST_NOTIFICATIONS` — Android 13 以降は「許可」が要る

通知チャンネルがあっても、**Android 13（API 33）以降はユーザーの許可が無いと通知が出ない**。

- `AndroidManifest.xml` に `<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />` を書く
- **さらに実行時にダイアログで尋ねる**（書いただけでは許可されない）
- API 32 以下では**許可は不要**（宣言だけあっても無視される）

⚠️ **「マニフェストに書いたのに通知が出ない」**はこの 2 段構えを忘れたときの典型。
`INTERNET` のような昔からの権限は宣言だけで足りるが、**ユーザーに関わる権限は実行時に尋ねる**。

### (101) 権限を実行時に尋ねる（`rememberLauncherForActivityResult`）

**OS の画面（許可ダイアログなど）を呼び出して、結果を受け取る窓口**を作る仕組み。

```kotlin
val launcher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
) { granted ->
    // 許可されたら true、拒否されたら false が届く
}

launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
```

| 部分 | 意味 |
|---|---|
| `rememberLauncherForActivityResult` | **呼び出し口を作って覚えておく**（`remember` 系＝§3-⑪。作り直さない） |
| `contract = …RequestPermission()` | 「**何をしに行くか**」の種類。ここでは「権限を 1 つ尋ねる」 |
| `{ granted -> }` | **結果が返ってきたときにやること**（§1-㊿）。`Boolean` が届く |
| `launcher.launch(…)` | **実際に行かせる**命令。これを呼んだ瞬間にダイアログが出る |

**なぜ 2 段構えなのか。** ダイアログの表示は**別のアプリ（OS）に行って帰ってくる**動作で、
その間にこちらの画面は一度止まる。だから「行く前に受け取り口を用意しておく」必要がある。
`launcher` を作った時点では**まだ何も起きない**（`Flow` のコールド（§2-(62)）に似た関係）。

⚠️ **`launch()` を呼ぶ場所に注意。** 画面を描く途中（`@Composable` の本体）で直接呼ぶと、
**再描画のたびに何度も実行される**。1 回だけ動かしたいときは `LaunchedEffect(Unit) { }`（§3-⑬）で包む。

### (102) `Build.VERSION.SDK_INT` — 動いている Android の世代で分ける

```kotlin
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
}
```

| 部分 | 意味 |
|---|---|
| `Build.VERSION.SDK_INT` | **いま動いている端末**の API レベル（数値） |
| `Build.VERSION_CODES.TIRAMISU` | API 33（Android 13）を表す定数。**お菓子の名前**が付いている |

`minSdk 26` は「**26 以上の端末で動く**」という意味なので、26〜最新までが混在する。
**新しい世代にしか無い機能**を使うときは、この分岐で囲って古い端末では呼ばないようにする。

⚠️ **囲わずに呼ぶと、古い端末では存在しない権限を要求して例外になる。**
Android Studio も `Call requires API level 33` と警告する。

💡 Android の世代名はアルファベット順のお菓子（`O`reo=26、`P`ie=28、`Q`…、`TIRAMISU`=33、
`UPSIDE_DOWN_CAKE`=34）。数字を覚えるより定数名を使う方が安全。

### (103) `CoroutineWorker` と `doWork()` — 「あとで OS に動かしてもらう処理」

WorkManager に予約した時刻が来たとき、**OS が呼び出す処理**を書くクラス。

```kotlin
class ReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        // ここが予約の時刻に呼ばれる
        return Result.success()
    }
}
```

| 部分 | 意味 |
|---|---|
| `CoroutineWorker` | **`suspend` が使える Worker**。中で通信や待ち時間のある処理を書ける（§2-⑨） |
| `doWork()` | **実際にやること**。OS がこれを呼ぶ |
| `Result.success()` | 終わり方。`success()` / `failure()`（やり直さない）／`retry()`（あとでもう一度） |

⚠️ **`Result` の名前が 2 つある。** ここで返すのは `androidx.work.ListenableWorker.Result` で、
Repository が返す `kotlin.Result`（§4-⑳）とは**別物**。import を間違えると
`Type mismatch` になる。同じ綴りで別物、という §4-(61) の `Instant` と同じ罠。

**材料は `inputData` で受け取る。** Worker は OS が作るので、コンストラクタに自由な引数を足せない。
予約するときに渡した値を、`doWork()` の中で名札（文字列）を指定して取り出す。

```kotlin
val title = inputData.getString("title") ?: return Result.failure()
```

💡 名札は `"title"` のような**ただの文字列**なので、打ち間違えてもコンパイルは通る。
`CHANNEL_ID_REMINDER` と同じく**定数にまとめる**のが安全（§4-(52)）。

### (104) `@HiltWorker` と `Configuration.Provider` — OS が作るクラスに材料を配る

**`Worker` は OS が作る**ので、普通の `@Inject`（Hilt が作るものに効く仕組み）は使えない。
そこで「OS が作るときに Hilt が割り込む」仕掛けを入れる。

```kotlin
@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val scheduleRepository: ScheduleRepository,   // ← Hilt が配る
) : CoroutineWorker(appContext, params)
```

| 印 | 意味 |
|---|---|
| `@HiltWorker` | 「この Worker は Hilt 経由で作ります」の宣言 |
| `@AssistedInject` | **一部は OS から、一部は Hilt から**材料を受け取る、という混合の形 |
| `@Assisted` | その引数は**OS が渡すもの**（Hilt は触らない） |
| 印の無い引数 | **Hilt が配るもの**（Repository など） |

`assisted`（アシステッド＝手助けされた）＝「全部は自分で用意できないので、**足りない分だけ手伝って**もらう」。

**アプリ側の準備も要る。**

```kotlin
class KotonowaApplication : Application(), Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()
}
```

- `HiltWorkerFactory` … **Worker の作り方を知っている工場**。Hilt が用意してくれる
- `Configuration.Provider` … 「WorkManager の設定はこちらで用意します」という宣言

⚠️ **WorkManager の既定の自動初期化を止める必要がある**（`AndroidManifest.xml` で
`androidx.work.WorkManagerInitializer` を `tools:node="remove"`）。止めないと、
**この工場を知らないまま先に初期化され**、Worker を作る瞬間に失敗する。

⚠️ **失敗の出方が分かりにくい。** アプリ起動時ではなく、**予約の時刻が来て Worker が
動こうとした瞬間**に落ちる。「通知が来ない」の原因がここにあることがある。

💡 `lateinit var`（レイトイニット＝あとで初期化する）は「今は入れられないが、使う前に必ず入る」
という宣言。Hilt が後から差し込むため `val` では書けない。

### (105) `NotificationCompat` — 通知を 1 つ組み立てて出す

チャンネル（(99)）は「郵便受け」、こちらは「**投函する手紙そのもの**」。

```kotlin
val notification = NotificationCompat.Builder(context, CHANNEL_ID_REMINDER)
    .setSmallIcon(android.R.drawable.ic_dialog_info)   // 必須
    .setContentTitle("会議")
    .setContentText("15:00 から")
    .setAutoCancel(true)
    .build()

NotificationManagerCompat.from(context).notify(通知id, notification)
```

| 部分 | 意味 |
|---|---|
| `Builder(context, チャンネルid)` | **どの郵便受けに入れるか**を最初に決める（§1-⑦ のメソッドチェーン） |
| `setSmallIcon` | **必須**。省略すると**エラーも出ないまま通知が表示されない** |
| `setContentTitle` / `setContentText` | 太字の見出しと本文 |
| `setAutoCancel(true)` | タップしたら通知を消す |
| `.build()` | 完成品を作る（ここでチェーンは終わり） |
| `notify(通知id, 通知)` | **実際に出す**命令 |

⚠️ **`notify` の第 1 引数「通知 id」は、チャンネル id とは別物。**
こちらは `Int` で、**同じ id で 2 回出すと後の 1 つが前を上書きする**（増えない）。
予定ごとに別々に出したいなら、予定の id から作った数値など**重複しない値**を渡す。

⚠️ **`Compat` が付く理由。** 通知の作法は Android の世代ごとに変わってきた。
`NotificationCompat`（コンパット＝互換）は**古い端末でも同じ書き方で動く**ようにした版。
`android.app.Notification` を直接使うより安全なので、常にこちらを使う。

💡 **通知が出ない 3 大原因**は、(99) のチャンネル未作成・(100) の権限未許可・
この `setSmallIcon` の忘れ。エラーが出ないので、順に潰していくしかない。

### (106) WorkManager に予約する（`OneTimeWorkRequest` / `enqueueUniqueWork`）

「**この処理を、これくらい後にやって**」と OS に預ける仕組み。アプリが閉じていても実行される。

```kotlin
val data = workDataOf(
    KEY_TITLE to "会議",              // 名札と値の組（§4-㉟ の mapOf と同じ形）
    KEY_NOTIFICATION_ID to 123,
)

val request = OneTimeWorkRequestBuilder<ReminderWorker>()
    .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)   // 何ミリ秒後か
    .setInputData(data)
    .build()

WorkManager.getInstance(context).enqueueUniqueWork(
    "reminder_abc123",                 // この予約の名前
    ExistingWorkPolicy.REPLACE,        // 同じ名前が既にあったらどうするか
    request,
)
```

| 部分 | 意味 |
|---|---|
| `OneTimeWorkRequestBuilder<T>()` | **1 回だけ**動かす予約。`< >`（§4-㊼）に動かす Worker の型を入れる |
| `setInitialDelay(数, 単位)` | **今から何後か**。時刻ではなく「**あとどれくらい**」で指定する |
| `setInputData(data)` | Worker に渡す材料（`inputData` で受け取る。§8-(103)） |
| `workDataOf("名札" to 値)` | 渡せるのは文字列・数値・真偽値など**単純な値だけ**。オブジェクトは渡せない |
| `enqueueUniqueWork(名前, 方針, 予約)` | **名前を付けて**積む。同じ名前の予約は 1 つしか存在できない |
| `ExistingWorkPolicy.REPLACE` | 同名があれば**古い方を捨てて置き換える**（`KEEP` なら古い方を残す） |
| `cancelUniqueWork(名前)` | その名前の予約を**取り消す** |

**名前を付けて積む理由。** 予定を編集したら、**古い予約を消して新しい予約に差し替える**必要がある。
名前を `"reminder_" + 予定のid` のように決めておけば、`REPLACE` で自動的に入れ替わり、
削除時は `cancelUniqueWork` で消せる。名前が無いと**古い通知が鳴り続ける**。

⚠️ **時刻ぴったりには鳴らない。** WorkManager は端末の省電力の都合で**数分遅れることがある**。
「だいたいこの頃」で困らない用途向け。分単位の正確さが要るなら `AlarmManager` の
`setExactAndAllowWhileIdle` を使う（要件定義書 §2 が両方を挙げているのはこのため）。

⚠️ **`setInitialDelay` は「時刻」ではなく「あとどれくらい」。**
`Instant` から `Duration.between(now, 通知時刻).toMillis()` のように**差を計算して**渡す。
過去の時刻になっていたら（計算結果がマイナス）予約しない、という判断も要る。

💡 `@ApplicationContext`（Hilt）… `Context` を材料として受け取りたいときに付ける印。
**アプリ全体の Context**（画面より長生き）が配られる。画面の Context を持ち続けると
画面が閉じた後も参照が残るので、こちらを使う。

### (136) `FirebaseMessagingService` — プッシュ通知を受け取る係

Firebase が「**通知が来たよ**」「**住所が変わったよ**」と呼びに来る係。自分では呼ばない。

```kotlin
class KotonowaMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) { … }              // 住所（FCM トークン）が変わった
    override fun onMessageReceived(message: RemoteMessage) { … } // 通知が届いた
}
```

| 部分 | 意味 |
|---|---|
| `: FirebaseMessagingService()` | Firebase が用意した親を受け継ぐ（§7-㉛ の `override` で入口を埋める） |
| `onNewToken(token)` | 住所が**新しくなったとき**に呼ばれる。名刺の住所を更新する場所 |
| `onMessageReceived(message)` | 通知が**届いたとき**に呼ばれる。中身を取り出して自分で通知を出す |
| `message.data` | 送る側が決めた**名札つきの中身**（`Map<String, String>`。§4-㉟）。`data["title"]` で取り出し、無ければ `null` |
| `message.notification` | Firebase コンソールのテスト送信などが使う形。`?.title` / `?.body` |

⚠️ **アプリが裏にいるときの動きが、中身の形で変わる。**

| 送られた形 | アプリが前にいる | アプリが裏にいる／閉じている |
|---|---|---|
| `data` だけ | `onMessageReceived` が呼ばれる | `onMessageReceived` が呼ばれる |
| `notification` つき | `onMessageReceived` が呼ばれる | **呼ばれない**。Firebase が代わりに通知を出す（郵便受けはマニフェストの `default_notification_channel_id`） |

だから Kotonowa の Functions（Step 43 / 44）は **`data` だけで送る**。いつでも自分の係を通るので、見た目を 1 か所で決められる。

⚠️ **マニフェストに `<service>` を書かないと呼ばれない**（エラーも出ない）。`intent-filter` の
`com.google.firebase.MESSAGING_EVENT` が「Firebase のメッセージはここへ」という宛名。

### (137) `@AndroidEntryPoint` ＋ `@Inject lateinit var` — OS が作るクラスに後から材料を配る

`FirebaseMessagingService` は Firebase（OS）が作るので、ViewModel のように**コンストラクタで材料を受け取れない**。

```kotlin
@AndroidEntryPoint
class KotonowaMessagingService : FirebaseMessagingService() {
    @Inject lateinit var authRepository: AuthRepository
}
```

| 部分 | 意味 |
|---|---|
| `@AndroidEntryPoint` | 「このクラスにも Hilt が材料を配って」の印（`MainActivity` と同じ） |
| `@Inject` | 「ここに材料を入れて」の印 |
| `lateinit var` | **作られた瞬間は空で、あとから入れる**箱。`lateinit`（レイトイニット）＝「初期値はあとで」 |

**コンストラクタ注入（§8-(104) の Worker・ViewModel）との違い。** あちらは「作るときに材料を手渡す」、
こちらは「**作られたあとで**材料を差し込む」。OS が引数なしで作るクラスでは、後者しか使えない。
Worker は `@AssistedInject` という専用の仕掛けがあったが、Service にはそれが無いのでこの形になる。

⚠️ `lateinit var` を、入れる前に読むと `UninitializedPropertyAccessException`（まだ入っていない）で落ちる。
Hilt は `onCreate` の時点で入れ終わるので、`onNewToken` / `onMessageReceived` の中で使う分には安全。

### (138) `CoroutineScope(SupervisorJob() + Dispatchers.IO)` — 自分で作る「裏で走らせる場所」

ViewModel には `viewModelScope`（画面の頭脳が消えると止まる場所）があったが、Service には無い。自分で作る。

```kotlin
private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

scope.launch { pushTokenRepository.registerToken(myUid) }

override fun onDestroy() {
    scope.cancel()       // 係が片付けられるとき、走っている作業も止める
    super.onDestroy()
}
```

| 部分 | 意味 |
|---|---|
| `CoroutineScope(…)` | 「裏で走らせる場所」を 1 つ作る。`launch` はこの場所の上で動く（§2 の `launch` と同じ） |
| `SupervisorJob()` | 中の作業が 1 つ失敗しても、**他の作業や場所そのものは止めない**。ふつうの `Job` だと 1 つの失敗で場所ごと止まる |
| `Dispatchers.IO` | 通信やファイル読み書き向けの作業員たちに任せる |
| `+` | 2 つの設定を**組み合わせる**（足し算ではなく「両方つける」） |
| `scope.cancel()` | この場所で走っている作業を**全部止める**（§2-(91) の `cancel` と同じ） |

💡 `viewModelScope` は、これを Android が**自動で作り・自動で止めて**くれている版。
自分で作ったときは、**止める（`cancel`）のも自分の仕事**になる。止めないと、係が片付けられたあとも作業が残る。

### (139) `PendingIntent` — 「あとで、これを開いて」を通知に預ける

通知をタップしたときにアプリを開くには、**「どの画面を開くか」を通知に持たせておく**。

```kotlin
val intent = Intent(this, MainActivity::class.java).apply {
    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
}
val pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)

NotificationCompat.Builder(…)
    .setContentIntent(pendingIntent)
```

| 部分 | 意味 |
|---|---|
| `Intent(this, MainActivity::class.java)` | 「`MainActivity` を開いて」という**依頼書**。`::class.java` は「このクラスそのもの」を指す |
| `.apply { flags = … }` | 依頼書を作ったその場で設定を書き込む（`apply` ＝「作ったものに対して、続けてこれをして」） |
| `FLAG_ACTIVITY_NEW_TASK` | アプリが閉じていても開けるようにする |
| `FLAG_ACTIVITY_CLEAR_TOP` | すでに開いていたら、新しく重ねずにそれを前に出す |
| `or` | 2 つの印を**両方**つける（Kotlin の数値の「ビットの または」。`||` とは別物） |
| `PendingIntent.getActivity(…)` | 依頼書を**あとで**（タップされたときに）実行できる形に包む。`Pending`（ペンディング）＝保留中 |
| `FLAG_IMMUTABLE` | 包んだ依頼書を**他のアプリが書き換えられない**ようにする。Android 12 以降は指定が必須 |
| `setContentIntent(…)` | 通知に「タップされたらこれ」を持たせる |

⚠️ `setContentIntent` を付けないと、タップしても**何も起きずに通知が消えるだけ**（`setAutoCancel(true)` のため）。


### (150) 依頼書に一言添える — `putExtra` / `getStringExtra` / `savedInstanceState` / `rememberSaveable`

```kotlin
// 送る側（通知を出す係）
val intent = Intent(this, MainActivity::class.java).apply {
    putExtra(EXTRA_CHAT_CALENDAR_ID, chatCalendarId)        // 依頼書に「名札：値」を書き添える
}
PendingIntent.getActivity(this, notificationId, intent, FLAG_IMMUTABLE or FLAG_UPDATE_CURRENT)

// 受け取る側（MainActivity の onCreate）
val id: String? = if (savedInstanceState == null) intent.getStringExtra(EXTRA_CHAT_CALENDAR_ID) else null
var chatToOpen by rememberSaveable { mutableStateOf(id) }
```

2026-11-24、Step 50-F で記録。

| 書き方 | 意味 |
|---|---|
| `putExtra(名札, 値)` | 依頼書（`Intent`。§8-(139)）に、おまけの情報を「名札：値」で書き添える。Map（§4-㉟）に似た形 |
| `intent.getStringExtra(名札)` | 開かれた Activity が、自分を開いた依頼書（`intent`）から文字を読む。**無ければ `null`**（型は `String?`） |
| `EXTRA_〜` の名札 | 他のアプリの名札とぶつからないよう、アプリの名前（`com.example.kotonowa.`）から始める習慣がある |
| `PendingIntent.getActivity` の 2 つ目（番号） | 包んだ依頼書を見分ける番号。**同じ番号・同じ行き先だと「同じもの」と見なされ**、書き添えた中身が古いままになる。通知ごとに違う番号にする |
| `FLAG_UPDATE_CURRENT` | 同じものと見なされたときは、書き添えた中身を新しい方に書き換える |
| `savedInstanceState` | Activity が**作り直されたとき**（画面を回したなど）だけ中身がある。`null` ＝ 初めて作られた |
| `rememberSaveable { … }` | 画面を回して作り直されても値を覚えている `remember`。ふつうの `remember` は作り直しで最初の値に戻る |

⚠️ 依頼書は Activity が作り直されても**同じものが残る**。`savedInstanceState == null` で「初めてのときだけ」読まないと、
画面を回すたびに同じトークへ飛んでしまう。

---

### (165) WorkManager の予約が残っているか調べる `getWorkInfosForUniqueWorkFlow(名前)` ／ `state.isFinished`（2026-12-13、Step 56-B で追記）

```kotlin
val infos = WorkManager.getInstance(context)
    .getWorkInfosForUniqueWorkFlow(workName(itemId))   // その名前の予約の様子の一覧を流す管
    .first()                                           // 見張らず 1 回だけもらう（§2-(158)）
return infos.any { info -> !info.state.isFinished }    // まだ終わっていない予約が 1 つでもあるか
```

| 部品 | 意味 |
|---|---|
| `getWorkInfosForUniqueWorkFlow(名前)` | `enqueueUniqueWork`（§8-(106)）で付けた名前の予約の様子（`WorkInfo`）の一覧を流す管。同じ名前の予約が無ければ空の一覧 |
| `info.state` | 予約の今の状態。`ENQUEUED`（待っている）・`RUNNING`（動いている）・`SUCCEEDED`・`FAILED`・`CANCELLED` など |
| `state.isFinished` | 終わった状態（成功・失敗・取り消し）なら `true`。`!` を付けると「まだ待っている／動いている」 |

**Step 56 で使う理由。** 関数からの「付け直して」の合図は、予定を作った人・書いた人の**全端末**に届く。
その予定の予約を持っていない端末まで予約を作ると、鳴るはずのない端末で鳴ってしまうので、
「この端末に予約が残っているときだけ」付け直す。

### (168) プロフィールと写真の倉庫 — `userProfileChangeRequest { }` ／ `getIdToken(true)` ／ Storage の `putBytes` ・ `downloadUrl` ・ `delete`（2026-12-14、Step 58-B で追記）

```kotlin
me.updateProfile(userProfileChangeRequest { displayName = name }).await()   // 通行証の名前を書き換える依頼
me.getIdToken(true).await()                                                 // 通行証を作り直してもらう

val ref = storage.reference.child("users/${me.uid}/avatar.jpg")            // 倉庫の中の住所
ref.putBytes(jpeg, storageMetadata { contentType = "image/jpeg" }).await()  // 置く（種類は画像と名乗る）
val url = ref.downloadUrl.await()                                           // 置いた写真の URL（Uri）
ref.delete().await()                                                        // 消す
```

| 部品 | 意味 |
|---|---|
| `userProfileChangeRequest { … }` | 「名前（`displayName`）・写真（`photoUri`）をこう変えて」という**依頼書**を `{ }` の中で組み立てる（§4-(162) の `firestoreSettings { }` と同じ形） |
| `me.updateProfile(依頼書)` | ログインの通行証（Firebase Auth）に依頼書を出す。書かなかった項目は変わらない |
| `getIdToken(true)` | 通行証（ID トークン）を**作り直して**もらう。ルールの `request.auth.token.name` は通行証に焼き込まれた名前なので、作り直さないと古い名前のまま（Step 39 の `email_verified` と同じ理由） |
| `storage.reference.child("…")` | 倉庫（Firebase Storage）の中の住所。Firestore の `collection(…).document(…)` にあたる |
| `putBytes(中身, 名札)` | ファイルの中身（`ByteArray`）を置く。`storageMetadata { contentType = … }` で「画像です」と名乗る |
| `downloadUrl` | 置いたファイルを取ってくるための URL。画面（Coil）はこの URL から写真を読む |
| `delete()` | 置いたファイルを消す。無いファイルを消そうとすると失敗する |

**なぜ 3 か所に書くのか。** 写真本体は倉庫に、写真の場所（URL）は名刺（Firestore）と通行証（Auth）に書く。
名刺は画面と Cloud Functions が読む元、通行証はルールが照合する元。ずれると「名簿の行の名前がルールに断られる」などが起きる。

### (171) 写真を 1 枚選んでもらう `ActivityResultContracts.PickVisualMedia()`（2026-12-18、Step 58-C で追記）

```kotlin
val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) { … }               // 選ばれた写真の住所（Uri）。やめたら null
}
pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
```

呼び出し口の作り方は §8-(101)（通知の許可を尋ねる）と同じで、頼む中身（契約）が「写真を選ぶ」に変わっただけ。
Android の**写真ピッカー**が開くので、アプリは「写真を読む許可」を求めなくてよい（選ばれた 1 枚だけ読める）。
`ImageOnly` で動画を候補から外す。

### (185) 端末の中の小さなメモ帳 `SharedPreferences`（2026-12-21、Step 70 で追記）

テーマの色のように「この端末でだけ覚えておけばよい、小さな設定」を保存する仕組み。アプリを閉じても消えない（アプリを消すと消える）。

```kotlin
val prefs = context.getSharedPreferences("kotonowa_settings", Context.MODE_PRIVATE)   // メモ帳を開く（無ければ作る）
prefs.getString("theme_color", null)          // 読む：見出し "theme_color" の文字。無ければ null
prefs.edit { putString("theme_color", "SORA") }   // 書く：{ } の中でまとめて書き、最後に保存される
```

| 書き方 | 意味 |
|---|---|
| `getSharedPreferences(名前, MODE_PRIVATE)` | メモ帳を開く。`MODE_PRIVATE` ＝このアプリだけが読める |
| `getString(見出し, 無いときの値)` | 文字を読む。`getInt` / `getBoolean` もある |
| `edit { putString(見出し, 値) }` | 書く（`androidx.core` の便利な書き方。`{ }` を抜けると保存される） |

- Firestore と違い**通信しない**ので、読むのが一瞬で終わる。アプリを開いた瞬間から選んだ色で描ける
- enum は `color.name`（`"SORA"`）で文字にして保存し、読むときは `ThemeColor.entries.firstOrNull { it.name == 文字 }` で戻す（§4-(111) の「境界で文字に変換する」と同じ考え方）。知らない文字なら `?: ThemeColor.SAKURA`
- 大きなデータや、ほかの端末と共有したいものは Firestore（今回は「その端末だけ」を選んだのでこちら）

### (187) ほかのアプリに「これを見せて」と頼む `Intent(Intent.ACTION_VIEW, URL.toUri())` ／ `Toast` ／ テスト `@Test`（2026-12-30、Step 81-C で追記）

**① 見せてほしい住所を渡す依頼書**

```kotlin
val intent = Intent(Intent.ACTION_VIEW, place.googleMapsUrl().toUri())
startActivity(intent)
```

| 部分 | 読み方 |
|---|---|
| `Intent(…)` | 依頼書（§8-(139)）。通知のときは「`MainActivity` を開いて」と**開く画面**を書いたが、今回は**見せてほしい住所**を書く |
| `Intent.ACTION_VIEW` | 依頼の種類 ＝「見せて」。`Intent` の中の定数なので大文字（§1-⑧） |
| `place.googleMapsUrl()` | 〔箱〕`place` に〔係〕`googleMapsUrl()` を頼む → URL の**文字**が返る |
| `.toUri()` | 文字を Android の**住所の形（`Uri`、ユーアールアイ）**に変える〔係〕。`androidx.core.net.toUri` を `import` する |
| `startActivity(intent)` | 依頼書を Android に出す。Android が「この URL を開けるアプリ」（Google マップ・ブラウザ）を探して開く |

`.` が 2 つ続く `a.b().c()` は、**左から順に**「a の b の答えの c」と読む。`googleMapsUrl()` の答え（文字）に `toUri()` を頼んでいる。

開けるアプリが 1 つも無いと `startActivity` が `ActivityNotFoundException`（「開けるアクティビティが見つかりません」）を投げるので、`try` / `catch`（§6-㉔）で受ける。

**② `fun Context.openInGoogleMaps(…)` — `Context` の拡張関数（§1-㊱）**

`Context`（コンテキスト）は「今動いているアプリの窓口」。`startActivity` や `Toast` は窓口に頼む仕事なので、窓口の拡張関数にしておくと、中で `startActivity(…)` と左を省いて書ける（§4-㊲）。
画面（`@Composable`）では `val context = LocalContext.current` で受け取り、`context.openInGoogleMaps(place)` と呼ぶ。

**③ `Toast.makeText(窓口, "文", Toast.LENGTH_SHORT).show()`** — 画面の下に数秒だけ出る小さな一言（トースト）。`.show()` を忘れると作っただけで出ない。

**④ テスト `@Test`** — `app/src/test/` に置いた `@Test` の付いた関数は、`./gradlew test` で**パソコンの上だけで**動く（エミュレータ不要）。
`assertEquals(期待する答え, 実際の答え)` が食い違うと、テストが失敗して両方を並べて見せてくれる。
画面に出ない「文字を作るだけの係」（`googleMapsUrl()`）は、テストで確かめるのがいちばん早い。
💡 テストの関数名は `点がある場所は緯度と経度で開く` のように日本語でもよい（Kotlin は日本語の名前を使える）。失敗したとき、どの確認が落ちたかが名前で分かる。

## 追記のしかた（Claude 向け）

新しい文法が出たら、適切な §（節）に**次の丸数字**で追記する。
番号は振り直さない（ユーザーが番号で参照するため）。

丸数字は ㊿（50）で打ち止めなので、**51 以降は `(51)` のように半角カッコで書く**。
