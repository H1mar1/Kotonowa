package com.example.kotonowa.data.repository

import com.example.kotonowa.domain.repository.ChatReadRepository
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

private const val COLLECTION_USERS = "users"

/** 名刺の中の「トークの見出し → 最後に読んだ時刻」の表の名札 */
private const val FIELD_LAST_READ_AT = "lastReadAt"

/**
 * [ChatReadRepository] の Firebase 実装（Step 52）。お手本は NotificationSettingRepositoryImpl（名刺 1 枚を見張る・merge で書く）。
 */
@Singleton
class ChatReadRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
) : ChatReadRepository {

    // 名刺 1 枚を見張る（Claude が書いた。observeMutedCalendarIds と同じ形で、中身が配列ではなく表になっただけ）
    override fun observeLastReadAt(myUid: String): Flow<Map<String, Instant>> = callbackFlow {
        val registration = firestore.collection(COLLECTION_USERS)
            .document(myUid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.toLastReadAt() ?: emptyMap())
            }
        awaitClose { registration.remove() }
    }

    override suspend fun markRead(myUid: String, readKey: String): Result<Unit> = try {
        // 名刺に「lastReadAt の表の、この見出しの欄 ＝ サーバーの今の時刻」を書く。
        // set ＋ merge なので、表のほかの見出し（ほかのトークの時刻）や、名刺のほかの項目（fcmTokens など）は消えない。
        // 表の中まで「書いた欄だけ」混ぜてくれる（grammar §4-(109)。Step 45 の setCalendarMuted と同じ書き方）
        // TODO(52-A-4) 内側の mapOf：見出しの〔箱〕readKey と、サーバーの時刻の印 FieldValue.serverTimestamp() の組
        //   外側の mapOf(FIELD_LAST_READ_AT to …) と同じ「名札 to 値」の形（grammar §4-(151)。DM の部屋の memberNames と同じ表の作り方）
        firestore.collection(COLLECTION_USERS).document(myUid)
            .set(mapOf(FIELD_LAST_READ_AT to mapOf(readKey to  FieldValue.serverTimestamp())), SetOptions.merge())
            .await()

        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}

/**
 * 名刺から「見出し → 時刻」の表を取り出す（Claude が書いた。grammar §4-(155)）。
 * 表は「中身の分からない Map」として届くので、見出しが文字・値が時刻の組だけを拾う。
 * 書いた直後（サーバーの時刻がまだ決まっていない間）は、見込みの時刻（ESTIMATE）で読む（§4-(147)）。
 */
private fun DocumentSnapshot.toLastReadAt(): Map<String, Instant> {
    val raw = get(FIELD_LAST_READ_AT, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) as? Map<*, *>
        ?: return emptyMap()
    return raw.mapNotNull { (key, value) ->
        val time = (value as? Timestamp)?.toDate()?.toInstant()
        if (key is String && time != null) key to time else null
    }.toMap()
}
