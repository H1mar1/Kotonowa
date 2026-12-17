package com.example.kotonowa.data.repository

import com.example.kotonowa.domain.model.User
import com.example.kotonowa.domain.repository.ProfileRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.storageMetadata
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

private const val COLLECTION_USERS = "users"

/** 名刺の項目の名札。Cloud Functions（functions/src/index.ts）も同じ綴りで読む */
private const val FIELD_DISPLAY_NAME = "displayName"
private const val FIELD_EMAIL = "email"
private const val FIELD_PHOTO_URL = "photoUrl"
private const val FIELD_ICON_EMOJI = "iconEmoji"
private const val FIELD_ICON_COLOR = "iconColor"

/**
 * [ProfileRepository] の Firebase 実装（Step 58）。
 *
 * 新しく出てくる道具（grammar §8-(168)）
 * - userProfileChangeRequest { } … 通行証の名前・写真を書き換える依頼書
 * - getIdToken(true) … 通行証を作り直してもらう（ルールが新しい名前を見られるように。Step 39 の確認メールと同じ）
 * - storage.reference.child("…") … 倉庫の中の住所
 * - putBytes / downloadUrl / delete … 置く／置いたものの URL をもらう／消す
 */
@Singleton
class ProfileRepositoryImpl @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage,
) : ProfileRepository {

    // 名刺 1 枚を見張る。形は NotificationSettingRepositoryImpl.observeMutedCalendarIds と同じ
    override fun observeMyProfile(uid: String): Flow<User?> = callbackFlow {
        val registration = firestore.collection(COLLECTION_USERS)
            .document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot == null || !snapshot.exists()) {
                    trySend(null)
                    return@addSnapshotListener
                }
                // TODO(58-B-2) 名刺の項目を名札で読んで User を組み立てる。uid は引数の uid、ほかは snapshot.getString(名札)
                //   名札は上の定数 FIELD_〇〇（email・displayName・photoUrl・iconEmoji・iconColor の 5 つ）
                //   お手本（ChatRepositoryImpl などの読み方）：getString(FIELD_SENDER_NAME)
                val user = User(
                    uid = uid,
                    email = snapshot.getString(FIELD_EMAIL),
                    displayName = snapshot.getString(FIELD_DISPLAY_NAME),
                    photoUrl = snapshot.getString(FIELD_PHOTO_URL),
                    iconEmoji = snapshot.getString(FIELD_ICON_EMOJI),
                    iconColor = snapshot.getString(FIELD_ICON_COLOR),
                )
                trySend(user)
            }
        awaitClose { registration.remove() }
    }

    override suspend fun updateProfile(name: String, iconEmoji: String?, iconColor: String?): Result<Unit> = try {
        val me = firebaseAuth.currentUser ?: throw IllegalStateException("ログインしていません")

        // ① 通行証の名前を書き換えて、通行証を作り直してもらう（Claude が書いた。grammar §8-(168)）
        me.updateProfile(userProfileChangeRequest { displayName = name }).await()
        me.getIdToken(true).await()

        // ② 名刺に書く。merge なのは、ほかの項目（fcmTokens・mutedCalendarIds など）を消さないため
        // TODO(58-B-3) mapOf の中：名前・絵文字・背景色の 3 組（名札 to 値）。名札は FIELD_〇〇、値は引数の name / iconEmoji / iconColor
        //   お手本：NotificationSettingRepositoryImpl の mapOf(FIELD_MUTED_CALENDAR_IDS to change)（組が 3 つになるだけ。組と組は , で区切る）
        firestore.collection(COLLECTION_USERS).document(me.uid)
            .set(mapOf(FIELD_DISPLAY_NAME to name, FIELD_ICON_EMOJI to iconEmoji, FIELD_ICON_COLOR to iconColor), SetOptions.merge())
            .await()

        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun uploadPhoto(jpeg: ByteArray): Result<Unit> = try {
        val me = firebaseAuth.currentUser ?: throw IllegalStateException("ログインしていません")

        // 倉庫の中の住所。Storage のルール（storage.rules）の match /users/{uid}/avatar.jpg と同じ形にする
        // TODO(58-B-4) "users/{自分の uid}/avatar.jpg" の文字を作る。自分の uid は me.uid（文字列テンプレート ${ } を使う。§1）
        val ref = storage.reference.child("users/${me.uid}/avatar.jpg")

        // ① 置く。種類（contentType）を画像と名乗らないと、ルールの isSmallImage() に断られる（Claude が書いた）
        ref.putBytes(jpeg, storageMetadata { contentType = "image/jpeg" }).await()
        // ② 置いた写真の URL をもらう。Coil はこの URL から写真を取ってくる
        val url = ref.downloadUrl.await()

        // ③ 通行証と名刺に URL を書く。名刺の photoUrl は文字で持つので toString()
        me.updateProfile(userProfileChangeRequest { photoUri = url }).await()
        firestore.collection(COLLECTION_USERS).document(me.uid)
            .set(mapOf(FIELD_PHOTO_URL to url.toString()), SetOptions.merge())
            .await()

        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun removePhoto(): Result<Unit> = try {
        val me = firebaseAuth.currentUser ?: throw IllegalStateException("ログインしていません")

        // 倉庫から消す。もともと無いとき（一度も置いていない）の失敗は気にしない（runCatching で握りつぶす）
        runCatching { storage.reference.child("users/${me.uid}/avatar.jpg").delete().await() }

        // TODO(58-B-5) 通行証の写真を外す。すぐ上の uploadPhoto の ③ の 1 行目と同じ形で、photoUri に入れるのは null
        me.updateProfile(userProfileChangeRequest { photoUri = null }).await()
        // TODO(58-B-6) 名刺の photoUrl を null にする。uploadPhoto の ③ の 2 つ目（firestore … .await() の 3 行）と同じ形で、値は null
        firestore.collection(COLLECTION_USERS).document(me.uid)
            .set(mapOf(FIELD_PHOTO_URL to null), SetOptions.merge())
            .await()

        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}
