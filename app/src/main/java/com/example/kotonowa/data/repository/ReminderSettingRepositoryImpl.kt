package com.example.kotonowa.data.repository

import com.example.kotonowa.domain.repository.ReminderSettingRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

private const val COLLECTION_EVENTS = "events"

/** 予定の下の「人ごとのリマインダー」の棚。Firestore のルール・Cloud Functions も同じ綴りで読む */
private const val SUBCOLLECTION_REMINDERS = "reminders"

private const val FIELD_UID = "uid"

/** 何分前に鳴らすか（数）。ScheduleItem にあった reminderMinutesBefore の引っ越し先 */
private const val FIELD_MINUTES_BEFORE = "minutesBefore"

/**
 * [ReminderSettingRepository] の Firebase 実装（Step 83）。
 *
 * 置き場所は events/{予定 id}/reminders/{自分の uid}。名簿（calendars/{id}/members/{uid}）と同じく
 * 「親の書類の下に、人ごとに 1 枚」の形（Step 27）。
 */
@Singleton
class ReminderSettingRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val firebaseAuth: FirebaseAuth,
) : ReminderSettingRepository {

    /**
     * 自分のリマインダーの書類の住所。ログインしていなければ null（Claude）。
     * 予定の書類から 1 段降りる形（Step 36-C の memberDoc と同じ道順）。
     */
    private fun myReminderDoc(itemId: String): DocumentReference? {
        val uid = firebaseAuth.currentUser?.uid ?: return null
        return firestore.collection(COLLECTION_EVENTS).document(itemId)
            .collection(SUBCOLLECTION_REMINDERS).document(uid)
    }

    override suspend fun getMyReminder(itemId: String): Result<Int?> = try {
        val doc = myReminderDoc(itemId) ?: throw IllegalStateException("ログインしていません")
        val snapshot = doc.get().await()
        // TODO(83-A-2) 何分前を読む。書類が無ければ null のまま（getLong は無い項目なら null を返す）
        //   誰の：〔箱〕snapshot の ／ 何をする：名札 FIELD_MINUTES_BEFORE の数を読む（getLong）→ Long を Int に（?.toInt()）
        //   お手本（ScheduleRepositoryImpl.toScheduleItem）：getLong("reminderMinutesBefore")?.toInt()
        Result.success(snapshot.getLong(FIELD_MINUTES_BEFORE)?.toInt())
    } catch (e: Exception) {
        Result.failure(e)
    }

    // 書類 1 枚を見張る。形は NotificationSettingRepositoryImpl.observeMutedCalendarIds（Step 45）と同じ（Claude）
    override fun observeMyReminder(itemId: String): Flow<Int?> = callbackFlow {
        val doc = myReminderDoc(itemId)
        if (doc == null) {
            close(IllegalStateException("ログインしていません"))
            return@callbackFlow
        }
        val registration = doc.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            // 書類が無い（通知なし）ときも snapshot は届き、getLong が null を返す
            trySend(snapshot?.getLong(FIELD_MINUTES_BEFORE)?.toInt())
        }
        awaitClose { registration.remove() }
    }

    override suspend fun setMyReminder(itemId: String, minutesBefore: Int?): Result<Unit> = try {
        val doc = myReminderDoc(itemId) ?: throw IllegalStateException("ログインしていません")
        // TODO(83-A-3) 通知なし（minutesBefore が null）なら書類を消す、そうでなければ書く
        //   if (条件) { A } else { B } の形（§5-(68)）。条件：〔箱〕minutesBefore が null か
        //   A（消す）：doc.delete().await()
        //   B（書く）：doc.set(mapOf(FIELD_UID to doc.id, FIELD_MINUTES_BEFORE to minutesBefore)).await()
        //     doc.id は住所の最後の部分＝自分の uid。ルールが「住所の uid と中身の uid が同じか」を確かめる
        if (minutesBefore == null) {
            doc.delete().await()
        } else {
            doc.set(mapOf(FIELD_UID to doc.id, FIELD_MINUTES_BEFORE to minutesBefore)).await()
        }
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}
