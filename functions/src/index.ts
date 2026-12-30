/**
 * Kotonowa の Cloud Functions（Phase 4：プッシュ通知）。
 *
 * Firestore に何かが書き込まれたのをきっかけに、Firebase のサーバーで動く関数をここに並べる。
 * Android アプリからは呼ばない（アプリは今までどおり Firestore に書くだけ）。
 *
 * Step 43：招待が届いたら通知
 * Step 44：他のメンバーが予定・タスクを追加・編集したら通知
 * Step 46：招待を送る（アプリから呼び出す。users をアプリから読めなくするため、相手探しをサーバーへ移した）
 * Step 50：チャットに新しい発言があったら通知（タップでそのトーク画面を開けるよう、カレンダーの id も載せる）
 * Step 51：DM の新着通知／グループ・DM の部屋に「最後の発言」を書く（トーク一覧の並び順と一言に使う）
 * Step 55：つながった予定（ほかのカレンダーに入れた写し）に、元の変更・削除を書き写す
 * Step 56：つながった予定の既知の制限を直す（外された人の写しはつながりを切る・二重の通知を減らす・リマインダーの付け直しを端末へ知らせる）
 * Step 58：名前・アイコンを変えたら、入っている全部の名簿の行と DM の部屋へ書き写す（トーク画面が「今の」名前・アイコンを出すため）
 */
import { initializeApp } from "firebase-admin/app";
import { DocumentReference, DocumentSnapshot, FieldValue, getFirestore } from "firebase-admin/firestore";
import { getMessaging } from "firebase-admin/messaging";
import { logger } from "firebase-functions";
import { onDocumentCreated, onDocumentDeleted, onDocumentUpdated, onDocumentWritten } from "firebase-functions/firestore";
import { HttpsError, onCall } from "firebase-functions/https";
import { setGlobalOptions } from "firebase-functions/options";

// サーバー側の Firebase を使えるようにする（1 回だけ）。
// ここで使うのは管理者の権限で、セキュリティルールに縛られない（だから宛先の名刺を自由に読める）
initializeApp();

// すべての関数を東京（asia-northeast1）で動かす。Firestore と同じ場所にすると、きっかけが届くのが速い。
// maxInstances は「同時に何台まで立ち上げてよいか」。暴走して料金が膨らむのを防ぐ上限
setGlobalOptions({ region: "asia-northeast1", maxInstances: 10 });

/**
 * Android の KotonowaMessagingService（Step 42）と同じ名札。
 * どちらかだけ変えると、通知は届くのに見出しが空で表示されない（Android 側の `?: return`）。
 */
const KEY_PUSH_TITLE = "title";
const KEY_PUSH_BODY = "body";

/**
 * Step 50：通知を押したときにどの画面を開くか、の名札。Android の KotonowaMessagingService と同じ文字列にする。
 * KEY_PUSH_CHAT_CALENDAR_ID が入っている通知は「このカレンダーのトーク画面を開く」。入っていなければアプリを開くだけ（今までどおり）
 */
const KEY_PUSH_CHAT_CALENDAR_ID = "chatCalendarId";

/**
 * Step 51：DM の通知に載せる「どの DM の部屋か」の名札。Android の受け取り係（51-I）と同じ文字列にする。
 * グループの chatCalendarId と名札を分けておくと、Android 側は「どちらの名札が入っているか」で開く画面を選べる
 */
const KEY_PUSH_DM_CHAT_ID = "dmChatId";

/**
 * Step 56：「この予定のリマインダーを確かめ直して」という見えない合図の名札。
 * Android の KotonowaMessagingService の KEY_PUSH_REMINDER_ITEM_ID / KEY_PUSH_REMINDER_DELETED と同じ綴りにする。
 * 見出し（title）を載せないので、古いアプリに届いても通知は出ない（見出しが無ければ何もしない作りのため）
 */
const KEY_PUSH_REMINDER_ITEM_ID = "reminderItemId";
const KEY_PUSH_REMINDER_DELETED = "reminderDeleted";

/**
 * Step 51：部屋の書類（calendars/{id} か directChats/{id}）に「最後の発言」を書き直す。
 *
 * 書き足された発言をそのまま写すのではなく、毎回「いちばん新しい発言」を探し直して写す。こうすると
 *   ・発言が消されたとき（Step 50）も、1 つ前の発言に戻せる（跡を残さない）
 *   ・2 つの発言がほぼ同時に届いて関数の順番が入れ替わっても、最後は正しい発言になる
 * 発言が 1 つも無くなったら、2 つの項目を消す（作ったばかりの DM の部屋と同じ状態に戻る）。
 *
 * この 2 項目はアプリからは書けない（ルール 51-D）。ここは管理者の権限なのでルールに縛られない。
 */
/**
 * Step 53：発言を一言で表す文字（トーク一覧の最後の発言・通知の本文に使う）。
 * 本文があれば本文。本文が空で予定を貼っていれば「予定「題名」」（タスクなら「タスク「題名」」）。
 * 予定を貼るときは一言を添えなくてもよい（要件定義書 §3.6）ので、本文だけを見ると空の行・空の通知になってしまう。
 */
function messageSummary(message: DocumentSnapshot): string {
  const text: string = message.get("text") ?? "";
  if (text !== "") return text;

  const title: string | undefined = message.get("attachment.title");
  if (title === undefined) return "";
  const kind = message.get("attachment.isTask") === true ? "タスク" : "予定";
  return `${kind}「${title}」`;
}

async function refreshLastMessage(roomRef: DocumentReference): Promise<void> {
  // 部屋が無い（消された直後など）なら何もしない。update は書類が無いと失敗するため
  const roomSnap = await roomRef.get();
  if (!roomSnap.exists) return;

  // 送った時刻の新しい順に並べて、先頭の 1 つだけ取る（desc ＝ 大きい順）
  const latest = await roomRef.collection("messages").orderBy("createdAt", "desc").limit(1).get();

  if (latest.empty) {
    await roomRef.update({
      lastMessageText: FieldValue.delete(),
      lastMessageAt: FieldValue.delete(),
    });
    return;
  }

  const message = latest.docs[0];
  await roomRef.update({
    lastMessageText: messageSummary(message),   // Step 53：本文が空で予定を貼っていれば「予定「題名」」
    lastMessageAt: message.get("createdAt"),
  });
}

/** 肩書きの日本語。Firestore には小文字の英語で入っている（Step 30） */
const ROLE_LABELS: Record<string, string> = {
  editor: "編集者",
  viewer: "閲覧者",
};

/**
 * 1 人の名刺（users/{uid}）に登録されている全端末へ、通知を送る。
 * Step 44 の「他のメンバーへの通知」からも使う。
 *
 * @param calendarId どのカレンダーについての通知か（Step 45）。渡したときは、その人が通知を止めていれば送らない。
 *                   招待の通知は渡さない（止められない）
 * @param extraData 見出し・本文のほかに載せる名札と値（Step 50。チャットの通知でトーク画面の id を載せる）。省略したら何も足さない
 */
async function sendToUser(
  uid: string,
  title: string,
  body: string,
  calendarId?: string,
  extraData: Record<string, string> = {},
): Promise<void> {
  const userRef = getFirestore().collection("users").doc(uid);
  const userSnap = await userRef.get();

  // Step 45：このカレンダーの通知を止めている人には送らない。
  // 名刺の mutedCalendarIds（Android の NotificationSettingRepositoryImpl と同じ名札）に入っていれば飛ばす
  if (calendarId !== undefined) {
    const muted: string[] = userSnap.get("mutedCalendarIds") ?? [];
    if (muted.includes(calendarId)) {
      logger.info("このカレンダーの通知を止めているので送らない", { uid, calendarId });
      return;
    }
  }

  await deliver(uid, userSnap, {
    [KEY_PUSH_TITLE]: title,
    [KEY_PUSH_BODY]: body,
    // ... は「中身を広げてここに並べる」（extraData が空なら何も足されない）
    ...extraData,
  });
}

/**
 * 名刺に登録されている全端末へ、data を送る（Step 56 で sendToUser から切り出した）。
 * 通知の見出し・本文も、リマインダーの見えない合図も、ここを通る。
 */
async function deliver(uid: string, userSnap: DocumentSnapshot, data: Record<string, string>): Promise<void> {
  const userRef = userSnap.ref;

  // 名刺の fcmTokens を読む。無い・配列でない場合は空として扱う
  const tokens: string[] = userSnap.get("fcmTokens") ?? [];
  if (tokens.length === 0) {
    logger.info("宛先の端末が無いので送らない", { uid });
    return;
  }

  // 全端末へまとめて送る。data だけで送る（アプリが裏にいても KotonowaMessagingService を通るように。grammar §8-(136)）
  const response = await getMessaging().sendEachForMulticast({
    tokens,
    data,
    // high にすると、端末が省電力で眠っていてもすぐ届く
    android: { priority: "high" },
  });

  // 「もう存在しない住所」（アプリを消した端末など）を名刺から掃除する
  const deadTokens = response.responses
    .map((result, index) => ({ result, token: tokens[index] }))
    .filter(({ result }) => {
      const code = result.error?.code;
      return (
        code === "messaging/registration-token-not-registered" ||
        code === "messaging/invalid-registration-token"
      );
    })
    .map(({ token }) => token);

  if (deadTokens.length > 0) {
    await userRef.update({ fcmTokens: FieldValue.arrayRemove(...deadTokens) });
  }

  logger.info("通知を送った", {
    uid,
    success: response.successCount,
    failure: response.failureCount,
    removed: deadTokens.length,
  });
}

/**
 * Step 43：招待状が「返事待ち（pending）」になったら、招待された人へ通知する。
 *
 * onDocumentWritten は、作成・上書き・削除のどれでも呼ばれる。
 * 「作成」だけ（onDocumentCreated）にしないのは、断られた招待を同じ住所へ送り直したとき（Step 36 の上書き）にも知らせたいため。
 */
export const notifyInvite = onDocumentWritten("invites/{inviteId}", async (event) => {
  logger.info("招待状の書き込みを受け取った", { inviteId: event.params.inviteId });

  const before = event.data?.before;
  const after = event.data?.after;

  // 消された場合は何もしない
  if (!after?.exists) return;

  // 今が返事待ちでなければ何もしない（承認・拒否の書き込みでも呼ばれるため）
  if (after.get("status") !== "pending") return;

  // 前から返事待ちだった（＝返事待ちのまま書き直されただけ）なら、二重に知らせない
  if (before?.exists && before.get("status") === "pending") return;

  const invitedEmail: string = after.get("invitedEmail");
  const calendarName: string = after.get("calendarName");
  const roleLabel = ROLE_LABELS[after.get("role")] ?? "メンバー";

  // メールアドレスから名刺を探す（保存時に小文字にしてある。Step 28）
  const found = await getFirestore()
    .collection("users")
    .where("email", "==", invitedEmail)
    .limit(1)
    .get();

  if (found.empty) {
    logger.warn("招待された人の名刺が見つからない", { invitedEmail });
    return;
  }

  await sendToUser(
    found.docs[0].id,
    "カレンダーへの招待",
    `「${calendarName}」に${roleLabel}として招待されました`,
  );
});

/**
 * Step 44：共有カレンダーで予定・タスクが追加・編集されたら、書いた本人以外のメンバーへ通知する。
 *
 * 削除では送らない（設計。要件定義書 §3.5）。マイカレンダー（calendars に書類が無い）では送らない。
 */
export const notifyScheduleChange = onDocumentWritten("events/{eventId}", async (event) => {
  // 呼ばれたことを記録に残す（関数が動いていないのか、動いたが送らなかったのかを見分けるため。Step 45-E で追加）
  logger.info("予定の書き込みを受け取った", { eventId: event.params.eventId });

  const before = event.data?.before;
  const after = event.data?.after;

  // 消された場合は送らない
  if (!after?.exists) return;

  // Step 82：非公開の予定は、作った本人しか見られないので誰にも送らない
  if (after.get("isPrivate") === true) return;

  const calendarId: string = after.get("calendarId");
  const writerUid: string | undefined = after.get("updatedBy");
  const title: string = after.get("title");
  const isTask = after.get("type") === "task";

  // 書いた人が分からない（Step 44 より前のアプリで書かれた）なら、誰に送らないべきか決められないので送らない
  if (!writerUid) return;

  // マイカレンダーは calendars に書類が無い（Step 33）。書類が無ければ共有ではないので送らない
  const calendarSnap = await getFirestore().collection("calendars").doc(calendarId).get();
  if (!calendarSnap.exists) return;

  const calendarName: string = calendarSnap.get("name");
  const memberUids: string[] = calendarSnap.get("memberUids") ?? [];

  // 書いた人の表示名。名刺の displayName → 無ければメールアドレス → それも無ければ「メンバー」
  const writerSnap = await getFirestore().collection("users").doc(writerUid).get();
  const writerName: string = writerSnap.get("displayName") || writerSnap.get("email") || "メンバー";

  // Step 56：中身が何も変わっていない書き込み（関数がつながりを切っただけ等）では送らない
  if (before?.exists && LINKED_CONTENT_FIELDS.every((field) => sameValue(before.get(field), after.get(field)))) return;

  // 何をしたかの一言を決める
  const kind = isTask ? "タスク" : "予定";
  let action: string;
  if (!before?.exists || before.get("isPrivate") === true) {
    // Step 82：非公開から公開に戻した予定は、ほかのメンバーにとっては「新しく現れた」ので追加と同じ言い方にする
    action = "追加しました";
  } else if (isTask && before.get("isCompleted") !== after.get("isCompleted")) {
    // タスクの完了チェック（Step 21）だけ、言い方を変える
    action = after.get("isCompleted") ? "完了にしました" : "未完了に戻しました";
  } else {
    action = "編集しました";
  }

  // Step 56：つながった写しの書き換え（前も後も写し）なら、元のカレンダーのメンバーは飛ばす。
  // その人たちには元の書き換えの通知がもう届いている（二重の通知を防ぐ）。元がマイカレンダーなら元の通知は無いので誰も飛ばさない
  let alreadyNotified: string[] = [];
  const originalCalendarId: string | undefined = after.get("linkedCalendarId");
  if (before?.exists && before.get("linkedFrom") && after.get("linkedFrom") && originalCalendarId) {
    const originalCalendarSnap = await getFirestore().collection("calendars").doc(originalCalendarId).get();
    alreadyNotified = originalCalendarSnap.get("memberUids") ?? [];
  }

  // 書いた本人と、元の通知を受け取った人を除いた全員へ、同時に送る
  const receivers = memberUids.filter((uid) => uid !== writerUid && !alreadyNotified.includes(uid));
  await Promise.all(
    receivers.map((uid) =>
      sendToUser(uid, calendarName, `${writerName}さんが${kind}「${title}」を${action}`, calendarId),
    ),
  );
});

/**
 * Step 50：グループのトークに発言が作られたら、送った本人以外のメンバーへ通知する。
 *
 * 見出し＝カレンダー名、本文＝「○○さん：本文」。通知設定でそのカレンダーを止めている人には送らない（sendToUser の calendarId）。
 * 「作成」だけで動かす（onDocumentCreated）。発言は書き換えられず（ルールで禁止）、消したときに通知は要らないため。
 */
export const notifyChatMessage = onDocumentCreated(
  "calendars/{calendarId}/messages/{messageId}",
  async (event) => {
    const calendarId = event.params.calendarId;
    logger.info("発言の作成を受け取った", { calendarId, messageId: event.params.messageId });

    const message = event.data;
    if (!message) return;

    const senderUid: string = message.get("senderUid");
    const senderName: string = message.get("senderName") || "メンバー";
    const text = messageSummary(message);   // Step 53：本文が空で予定を貼っていれば「予定「題名」」

    // 部屋の書類から名前とメンバーを読む。部屋が無い（消された直後など）なら送らない
    const calendarSnap = await getFirestore().collection("calendars").doc(calendarId).get();
    if (!calendarSnap.exists) return;

    const calendarName: string = calendarSnap.get("name");
    const memberUids: string[] = calendarSnap.get("memberUids") ?? [];

    // Step 51：トーク一覧のために、部屋に「最後の発言」を書く
    await refreshLastMessage(calendarSnap.ref);

    // 送った本人を除いた全員へ、同時に送る。押したらこのカレンダーのトーク画面を開けるよう、id も載せる
    const receivers = memberUids.filter((uid) => uid !== senderUid);
    await Promise.all(
      receivers.map((uid) =>
        sendToUser(uid, calendarName, `${senderName}さん：${text}`, calendarId, {
          [KEY_PUSH_CHAT_CALENDAR_ID]: calendarId,
        }),
      ),
    );
  },
);

/**
 * Step 51：DM に発言が作られたら、部屋に「最後の発言」を書き、相手へ通知する。
 *
 * 見出し＝送った人の名前、本文＝本文そのもの（LINE の 1 対 1 と同じ形。DM なので「○○さん：」は付けない）。
 * DM の通知は通知設定の対象外で、いつも届く（要件定義書 §3.6。sendToUser に calendarId を渡さない）。
 */
export const notifyDirectMessage = onDocumentCreated(
  "directChats/{chatId}/messages/{messageId}",
  async (event) => {
    const chatId = event.params.chatId;
    logger.info("DM の発言の作成を受け取った", { chatId, messageId: event.params.messageId });

    const message = event.data;
    if (!message) return;

    const senderUid: string = message.get("senderUid");
    const senderName: string = message.get("senderName") || "メンバー";
    const text = messageSummary(message);   // Step 53：本文が空で予定を貼っていれば「予定「題名」」

    const chatRef = getFirestore().collection("directChats").doc(chatId);
    const chatSnap = await chatRef.get();
    if (!chatSnap.exists) return;

    await refreshLastMessage(chatRef);

    // 相手 ＝ 部屋の 2 人のうち、送った本人ではない方
    const memberUids: string[] = chatSnap.get("memberUids") ?? [];
    const receivers = memberUids.filter((uid) => uid !== senderUid);
    await Promise.all(
      receivers.map((uid) =>
        sendToUser(uid, senderName, text, undefined, { [KEY_PUSH_DM_CHAT_ID]: chatId }),
      ),
    );
  },
);

/**
 * Step 51：グループの発言が消されたら（Step 50）、部屋の「最後の発言」を 1 つ前に戻す。
 * 消した発言がトーク一覧に残り続けないようにするため。通知は送らない。
 */
export const onGroupMessageDeleted = onDocumentDeleted(
  "calendars/{calendarId}/messages/{messageId}",
  async (event) => {
    logger.info("発言の削除を受け取った", { calendarId: event.params.calendarId });
    await refreshLastMessage(getFirestore().collection("calendars").doc(event.params.calendarId));
  },
);

/** Step 51：DM の発言が消されたら、部屋の「最後の発言」を 1 つ前に戻す（上の DM 版） */
export const onDirectMessageDeleted = onDocumentDeleted(
  "directChats/{chatId}/messages/{messageId}",
  async (event) => {
    logger.info("DM の発言の削除を受け取った", { chatId: event.params.chatId });
    await refreshLastMessage(getFirestore().collection("directChats").doc(event.params.chatId));
  },
);

/** sendInvite がアプリへ返す結果。Android の InviteSendResult と同じ 3 つ */
type SendInviteResult = "sent" | "not_registered" | "already_member";

/**
 * Step 46：招待を送る（アプリから呼び出す関数）。
 *
 * これまでアプリが自分でやっていた「相手を users から探す → すでにメンバーか確かめる → 招待状を書く」を、
 * まとめてサーバーで行う。こうすると users をアプリから読めなくしても招待できる（他人のメールや uid がアプリに渡らない）。
 *
 * onCall は「アプリから名前を指定して呼べる関数」。呼んだ人のログイン情報（request.auth）が自動で付いてくる。
 * 失敗は HttpsError で返す（アプリ側では例外として届く）。
 */
export const sendInvite = onCall(async (request): Promise<{ result: SendInviteResult }> => {
  // 呼んだ人。ログインしていなければ断る
  const myUid = request.auth?.uid;
  if (!myUid) {
    throw new HttpsError("unauthenticated", "ログインしてください");
  }

  // アプリから届いた 3 つ。形が違えば断る（アプリを通さずに呼ばれることもあるので、必ず確かめる）
  const calendarId = request.data?.calendarId;
  const role = request.data?.role;
  const email = String(request.data?.email ?? "").trim().toLowerCase();
  if (typeof calendarId !== "string" || calendarId === "" || email === "") {
    throw new HttpsError("invalid-argument", "カレンダーとメールアドレスが必要です");
  }
  if (role !== "editor" && role !== "viewer") {
    throw new HttpsError("invalid-argument", "肩書きは編集者か閲覧者です");
  }

  const db = getFirestore();

  // 招待できるのはそのカレンダーのオーナーだけ（35-F のルールと同じ条件）
  const calendarSnap = await db.collection("calendars").doc(calendarId).get();
  if (!calendarSnap.exists || calendarSnap.get("ownerUid") !== myUid) {
    throw new HttpsError("permission-denied", "招待できるのはオーナーだけです");
  }

  // 相手を名刺から探す（メールは保存時に小文字。Step 28）
  const found = await db.collection("users").where("email", "==", email).limit(1).get();
  if (found.empty) {
    return { result: "not_registered" };
  }

  // すでにメンバーなら招待状を作らない
  const memberUids: string[] = calendarSnap.get("memberUids") ?? [];
  if (memberUids.includes(found.docs[0].id)) {
    return { result: "already_member" };
  }

  // 招待状を書く。住所は「カレンダーid_メール」（Step 36-A。送り直しは同じ住所への上書き）
  // 書くとすぐ notifyInvite（Step 43）が動いて、相手に通知が届く
  const inviteId = `${calendarId}_${email}`;
  await db.collection("invites").doc(inviteId).set({
    id: inviteId,
    calendarId,
    calendarName: calendarSnap.get("name"),
    invitedEmail: email,
    role,
    status: "pending",
    invitedBy: myUid,
    createdAt: FieldValue.serverTimestamp(),
  });

  logger.info("招待状を書いた", { inviteId });
  return { result: "sent" };
});

/**
 * Step 55：写しに書き写す中身の項目。リマインダー（写しごとに選ぶ）・置き場所・作った人・印は書き写さない。
 * updatedBy も写すので、入れ先の共有カレンダーのメンバーには「（元を直した人）さんが編集しました」が届く（notifyScheduleChange）
 */
const LINKED_CONTENT_FIELDS = [
  "type", "title", "description", "startAt", "endAt", "allDay", "dueAt", "isCompleted", "sortAt", "updatedAt", "updatedBy",
  "mark", // Step 65：升目の印。元の印を変えたら写しにも書き写す（印だけ変えても「編集しました」の通知が届く）
  "place", // Step 81：予定の場所（{ name, latitude, longitude } の表）。元の場所を変えたら写しにも書き写す
  "isPrivate", // Step 82：元を非公開にしたら、写しも非公開にする（入れ先のメンバーから見えなくするため）
];

/** 2 つの値が同じか。時刻（Timestamp）は === では比べられないので isEqual を使う */
function sameValue(a: unknown, b: unknown): boolean {
  if (a && typeof a === "object" && "isEqual" in a && typeof (a as { isEqual: unknown }).isEqual === "function") {
    return (a as { isEqual: (o: unknown) => boolean }).isEqual(b);
  }
  // Step 81：表（場所の { name, latitude, longitude } など）は、=== だと「同じ中身の別の表」を違うと判定してしまう。
  // そのままだと、場所の付いた予定はリマインダーを直しただけでも「編集しました」の通知と書き写しが走る。
  // 名札がそろっていて、名札ごとの中身も同じなら「同じ」とする（中身にまた表があっても、同じ考え方でたどる）
  if (isPlainObject(a) && isPlainObject(b)) {
    const keysA = Object.keys(a);
    const keysB = Object.keys(b);
    return keysA.length === keysB.length && keysA.every((key) => key in b && sameValue(a[key], b[key]));
  }
  return a === b;
}

/** Step 81：ふつうの表（{ … }）か。Timestamp などの Firestore の型や、並び（配列）は含めない */
function isPlainObject(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value) && Object.getPrototypeOf(value) === Object.prototype;
}

/**
 * Step 55：元の予定が直されたら、全部の写しに中身を書き写す。元が消されたら、写しも消す。
 *
 * 写し自身の書き込み（印 linkedFrom がある）では何もしない。そうしないと、
 * 写しへの書き写し → また関数が動く → … と終わらなくなる。
 * 中身が何も変わっていない（元を作った人がリマインダーだけ直した等）ときも書かない（入れ先に「編集しました」の通知が無駄に飛ぶため）。
 * 管理者の権限で書くので、ルールには縛られない。
 * そこで Step 56 から、写しを作った人が今も元を読めるか（元のカレンダーのメンバーか）を 1 枚ずつ確かめ、
 * 読めなくなっていれば書き写さずに「つながりを切る」（写しは最後の中身のまま、ふつうの予定として残る）。
 */
export const syncLinkedCopies = onDocumentWritten("events/{eventId}", async (event) => {
  const eventId = event.params.eventId;
  const before = event.data?.before;
  const after = event.data?.after;

  // 今の（消えたなら直前の）書類が写しなら何もしない
  const current = after?.exists ? after : before;
  if (!current?.exists || current.get("linkedFrom")) return;

  // 作ったばかりの元には、まだ写しが無い
  if (!before?.exists) return;

  // 中身が変わっていなければ何もしない（消された場合は下へ進む）
  if (after?.exists && LINKED_CONTENT_FIELDS.every((field) => sameValue(before.get(field), after.get(field)))) return;

  const copies = await getFirestore().collection("events").where("linkedFrom", "==", eventId).get();
  if (copies.empty) return;

  // Step 56：元を読める人の一覧。マイカレンダー（id ＝ 持ち主の uid）なら本人だけ、共有ならカレンダーの memberUids
  const originalCalendarId: string = current.get("calendarId");
  const originalCalendarSnap = await getFirestore().collection("calendars").doc(originalCalendarId).get();
  const readers: string[] = originalCalendarSnap.exists
    ? originalCalendarSnap.get("memberUids") ?? []
    : [originalCalendarId];

  // 写しを 2 つに分ける：作った人が今も元を読める写し（今までどおり）／読めなくなった写し（つながりを切る）
  const stillLinked = copies.docs.filter((copy) => readers.includes(copy.get("createdBy")));
  const cutOff = copies.docs.filter((copy) => !readers.includes(copy.get("createdBy")));

  const batch = getFirestore().batch();
  cutOff.forEach((copy) =>
    batch.update(copy.ref, { linkedFrom: FieldValue.delete(), linkedCalendarId: FieldValue.delete() }),
  );
  if (!after?.exists) {
    // 元が消えた → 写しも消す
    stillLinked.forEach((copy) => batch.delete(copy.ref));
    logger.info("元が消えたので写しも消した", { eventId, count: stillLinked.length, cutOff: cutOff.length });
  } else {
    // 元の中身を写しへ。元に無い項目（予定 ⇄ タスクを切り替えたときの古い項目）は写しからも消す
    const patch: Record<string, unknown> = {};
    for (const field of LINKED_CONTENT_FIELDS) {
      const value = after.get(field);
      patch[field] = value === undefined ? FieldValue.delete() : value;
    }
    stillLinked.forEach((copy) => batch.update(copy.ref, patch));
    logger.info("元の変更を写しへ書き写した", { eventId, count: stillLinked.length, cutOff: cutOff.length });
  }
  await batch.commit();
});

/**
 * Step 56：リマインダーの時刻に関わる項目。どれかが変わったら、予約を付け直す必要がある。
 * Step 83：「何分前か」は予定ではなく人ごとの reminders/{uid} に引っ越したので、ここからは外した（その変更は onReminderWritten が扱う）
 */
const REMINDER_TIME_FIELDS = ["type", "startAt", "dueAt"];

/** Step 83：予定の下の「人ごとのリマインダー」の棚（Android の ReminderSettingRepositoryImpl と同じ綴り） */
const SUBCOLLECTION_REMINDERS = "reminders";

/**
 * リマインダーを付け直す見えない合図を、1 人の全端末へ送る（Step 56 の refreshReminders から切り出した。Step 83）。
 * 受けた端末は、予定と「自分の何分前」を読み直して予約し直す（読めなければ・消えていれば取り消す）。
 */
async function sendReminderRefresh(uid: string, eventId: string, deleted: boolean): Promise<void> {
  const userSnap = await getFirestore().collection("users").doc(uid).get();
  await deliver(uid, userSnap, {
    [KEY_PUSH_REMINDER_ITEM_ID]: eventId,
    [KEY_PUSH_REMINDER_DELETED]: deleted ? "true" : "false",
  });
}

/**
 * Step 56 → Step 83：予定・タスクの日時が変わったり消えたりしたら、その予定にリマインダーを付けている人全員の端末へ合図を送る。
 *
 * リマインダーは、各自の端末の中（WorkManager）に予約されている（Step 26）。
 * 予定が書き換わっても端末はそれを知らないので、古い時刻のまま鳴ってしまう。
 * Step 83 からは「誰がリマインダーを付けているか」が reminders の棚で分かるので、送り先はその全員
 * （Step 56 では分からず、作った人と直前に書いた人へ送っていた）。
 * 予定が消えたときは、合図のあとで reminders の棚も片付ける（親の書類を消しても、下の棚は自動では消えないため）。
 * 通知設定（mutedCalendarIds）には従わない（画面に出る通知ではないので）。
 */
export const refreshReminders = onDocumentWritten("events/{eventId}", async (event) => {
  const eventId = event.params.eventId;
  const before = event.data?.before;
  const after = event.data?.after;

  // 新しく作られた予定には、まだ誰もリマインダーを付けていない（付箋は予定ができたあとで貼られる）
  if (!before?.exists) return;

  const deleted = !after?.exists;
  // 消えていない、かつ時刻に関わる項目が何も変わっていなければ、付け直す必要はない
  if (!deleted && REMINDER_TIME_FIELDS.every((field) => sameValue(before.get(field), after.get(field)))) return;

  const reminders = await getFirestore().collection("events").doc(eventId).collection(SUBCOLLECTION_REMINDERS).get();
  if (reminders.empty) return;

  await Promise.all(reminders.docs.map((doc) => sendReminderRefresh(doc.id, eventId, deleted)));

  if (deleted) {
    const batch = getFirestore().batch();
    reminders.docs.forEach((doc) => batch.delete(doc.ref));
    await batch.commit();
  }
  logger.info("リマインダーの付け直しを端末へ知らせた", { eventId, deleted, count: reminders.size });
});

/**
 * Step 83：だれかが自分のリマインダーを貼る・貼り替える・剥がしたら、その人の**全端末**へ合図を送る。
 * 付箋を書き換えた端末は自分で予約し直しているが、同じ人がほかの端末（タブレットなど）でもログインしていれば、
 * そちらはこの合図で予約し直す（予約が端末ごとにしか無いため）。
 * 予定が消えて関数が付箋を片付けたとき（上の refreshReminders）は、もう合図を送ってあるので送らない。
 */
export const onReminderWritten = onDocumentWritten("events/{eventId}/reminders/{uid}", async (event) => {
  const { eventId, uid } = event.params;
  const eventSnap = await getFirestore().collection("events").doc(eventId).get();
  if (!eventSnap.exists) return;
  await sendReminderRefresh(uid, eventId, false);
  logger.info("リマインダーの変更をその人の端末へ知らせた", { eventId });
});

/** Step 58：名刺の中で、名簿の行と DM の部屋へ書き写すプロフィールの項目（Android の ProfileRepositoryImpl と同じ綴り） */
const PROFILE_FIELDS = ["displayName", "photoUrl", "iconEmoji", "iconColor"];

/** 名刺から、書き写すプロフィールを取り出す。項目が無ければ null（Firestore には undefined を書けないため） */
function profileOf(user: DocumentSnapshot): Record<string, string | null> {
  const profile: Record<string, string | null> = {};
  for (const field of PROFILE_FIELDS) profile[field] = user.get(field) ?? null;
  return profile;
}

/** DM の部屋の memberIcons に入れる 1 人分（名前は memberNames の方に入れるので、ここはアイコンの 3 つだけ） */
function iconOf(user: DocumentSnapshot): Record<string, string | null> {
  return {
    photoUrl: user.get("photoUrl") ?? null,
    iconEmoji: user.get("iconEmoji") ?? null,
    iconColor: user.get("iconColor") ?? null,
  };
}

/** DM の部屋の memberNames に入れる名前。名前が無ければメール（Step 51 で部屋を作るときと同じ決め方） */
function chatNameOf(user: DocumentSnapshot): string {
  return user.get("displayName") || user.get("email") || "メンバー";
}

/**
 * Step 58：名刺の名前・アイコンが変わったら、その人が入っている全部の共有カレンダーの名簿の行と、全部の DM の部屋へ書き写す。
 *
 * トーク画面は発言に写した名前ではなく、名簿の行（グループ）・部屋（DM）の「今の」名前とアイコンを出す（要件定義書）。
 * 書き写さないと、名前を変えても他の人の画面は古いまま。管理者の権限で書くので、名簿の行のルール（本人の行しか書けない等）には縛られない。
 * ログインのたびの名刺の上書き（saveUser）は中身が同じなので、項目が何も変わっていなければ何もしない。
 */
export const syncProfileToRooms = onDocumentUpdated("users/{uid}", async (event) => {
  const uid = event.params.uid;
  const before = event.data?.before;
  const after = event.data?.after;
  if (!before?.exists || !after?.exists) return;
  if (PROFILE_FIELDS.every((field) => sameValue(before.get(field), after.get(field)))) return;

  const db = getFirestore();
  // その人が入っている共有カレンダーと DM の部屋（どちらも memberUids に uid が入っている。Step 30・51 の写し）
  const [calendars, chats] = await Promise.all([
    db.collection("calendars").where("memberUids", "array-contains", uid).get(),
    db.collection("directChats").where("memberUids", "array-contains", uid).get(),
  ]);

  const batch = db.batch();
  const profile = profileOf(after);
  calendars.docs.forEach((calendar) => batch.update(calendar.ref.collection("members").doc(uid), profile));
  chats.docs.forEach((chat) =>
    // "memberNames.uid" のように . でつなぐと、表の中の 1 人分だけを書き換えられる（ほかの人の分は消えない）
    batch.update(chat.ref, {
      [`memberNames.${uid}`]: chatNameOf(after),
      [`memberIcons.${uid}`]: iconOf(after),
    }),
  );
  await batch.commit();
  logger.info("プロフィールを名簿の行と DM の部屋へ書き写した", { uid, calendars: calendars.size, chats: chats.size });
});

/**
 * Step 58：名簿に新しい行ができたら（カレンダーを作った・招待を承認した）、その人の名刺からアイコンを写す。
 * アプリは名前とメールしか書かない（ルールが通行証と照合できるのはその 2 つだけ）ので、アイコンはここで足す。
 */
export const fillMemberProfile = onDocumentCreated("calendars/{calendarId}/members/{uid}", async (event) => {
  const user = await getFirestore().collection("users").doc(event.params.uid).get();
  if (!user.exists || !event.data) return;
  await event.data.ref.update(iconOf(user));
});

/**
 * Step 58：DM の部屋ができたら、2 人の名刺からアイコンを写す（アプリは名前だけ書く。Step 51-C）。
 */
export const fillDirectChatIcons = onDocumentCreated("directChats/{chatId}", async (event) => {
  const memberUids: string[] = event.data?.get("memberUids") ?? [];
  if (!event.data || memberUids.length === 0) return;
  const users = await Promise.all(memberUids.map((uid) => getFirestore().collection("users").doc(uid).get()));
  const icons: Record<string, Record<string, string | null>> = {};
  users.forEach((user) => {
    if (user.exists) icons[user.id] = iconOf(user);
  });
  await event.data.ref.update({ memberIcons: icons });
});
