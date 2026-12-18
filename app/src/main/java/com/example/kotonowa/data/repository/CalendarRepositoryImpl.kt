package com.example.kotonowa.data.repository

import com.google.firebase.storage.storageMetadata
import com.google.firebase.storage.FirebaseStorage
import com.example.kotonowa.domain.model.Calendar
import com.example.kotonowa.domain.model.CalendarMember
import com.example.kotonowa.domain.model.CalendarType
import com.example.kotonowa.domain.model.MemberRole
import com.example.kotonowa.domain.repository.CalendarRepository
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton
import java.time.Instant

/**
 * Firestore 上の名前。打ち間違い防止のため定数にする（§5-㉓）。
 * 36-C で招待の承認（InviteRepositoryImpl）からも使うので、private ではなく internal（§4-(131)）。
 */
internal const val COLLECTION_CALENDARS = "calendars"
internal const val SUBCOLLECTION_MEMBERS = "members"
internal const val FIELD_MEMBER_UIDS = "memberUids"

/**
 * [CalendarRepository] の約束を Cloud Firestore で実際に果たすクラス。
 *
 * お手本は同じフォルダの `ScheduleRepositoryImpl`。違いは 2 つ。
 *  ① 書く場所が 2 か所ある（部屋の書類と、その中の名簿）。片方だけ書かれた状態を
 *     作らないよう `runBatch`（§4-(112)）でまとめる
 *  ② 検索用の `memberUids` 配列（§4-(113)）をここで面倒を見る。
 *     domain の `Calendar` には無い項目なので、外からは見えない
 */
@Singleton
class CalendarRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore,
    // Step 46：オーナーの名簿の行に、今ログインしている自分の名前とメールを写すため
    private val firebaseAuth: FirebaseAuth,
    private val storage: FirebaseStorage, // Step 59：グループの写真を置く倉庫
) : CalendarRepository {

    // ---- 30-B ----------------------------------------------------------

    override suspend fun createCalendar(calendar: Calendar): Result<Unit> = try {
        //部屋の書類の住所
        val calenderDoc = firestore.collection(COLLECTION_CALENDARS).document(calendar.id)
        //名簿の中の、オーナーの行の住所
        val ownerDoc = calenderDoc.collection(SUBCOLLECTION_MEMBERS).document(calendar.ownerUid)

        // オーナーの名簿の行を組み立てる
        val owner = CalendarMember(
            uid = calendar.ownerUid,
            role = MemberRole.OWNER,
            joinedAt = Instant.now(),
            invitedBy = null,
            // Step 46：作っているのはオーナー本人（今ログインしている人）なので、自分の名前とメールを写す
            // TODO(46-E-3) 誰の：認証の受付（firebaseAuth）の・今の人（currentUser）の ／ 何か：表示名（displayName）と、メール（email）を小文字にしたもの
            //   今の人がいないことがあるので ?.（44-A-1 と同じ）。メールも無いことがあるので、小文字にするときも ?.（Step 28 の保存と同じ）
            displayName = firebaseAuth.currentUser?.displayName?.ifBlank { null },
            email = firebaseAuth.currentUser?.email?.lowercase(),
        )

        firestore.runBatch { batch ->
            batch.set(calenderDoc, calendar.toMap(memberUids = listOf(calendar.ownerUid)))
            batch.set(ownerDoc, owner.toMap())
        }.await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    // ---- 30-C ----------------------------------------------------------

    override fun observeMyCalendars(uid: String): Flow<List<Calendar>> = callbackFlow {

        val registration = firestore.collection(COLLECTION_CALENDARS)
            // memberUids に自分の uid が入っている書類だけに絞る（§4-(113)）
            .whereArrayContains(FIELD_MEMBER_UIDS, uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                // 読めない 1 件は捨てる（runCatching + getOrNull。§4-(56)）
                val calendars = snapshot?.documents
                    ?.mapNotNull { doc -> runCatching { doc.toCalendar() }.getOrNull() }
                    ?: emptyList()

                trySend(calendars)
            }

        awaitClose { registration.remove() }
    }

    override fun observeMembers(calendarId: String): Flow<List<CalendarMember>> = callbackFlow {

        // 名簿は部屋の書類の中のサブコレクション。collection → document → collection と降りる。
        // 最後に .document(...) は付けない（その部屋の名簿を全部見張るため）
        val registration = firestore.collection(COLLECTION_CALENDARS)
            .document(calendarId)
            .collection(SUBCOLLECTION_MEMBERS)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val members = snapshot?.documents
                    ?.mapNotNull { doc -> runCatching { doc.toCalendarMember() }.getOrNull() }
                    ?: emptyList()

                trySend(members)
            }

        awaitClose { registration.remove() }
    }

    // ---- 30-D ----------------------------------------------------------

    override suspend fun addMember(calendarId: String, member: CalendarMember): Result<Unit> = try {

        // 部屋の書類の住所（createCalendar の calenderDoc と同じ作り方。ただし id は引数から）
        val calendarDoc = firestore.collection(COLLECTION_CALENDARS).document(calendarId)

        // 名簿の中の、その人の行の住所
        val memberDoc = calendarDoc.collection(SUBCOLLECTION_MEMBERS).document(member.uid)

        firestore.runBatch { batch ->
            // ① 名簿に行を書く。Firestore は Kotlin の型を知らないので toMap() で翻訳してから渡す
            batch.set(memberDoc, member.toMap())

            // ② 検索用の配列にも足す（§4-(113)）。①と②が片方だけ書かれないよう runBatch でまとめる
            batch.update(calendarDoc, FIELD_MEMBER_UIDS, FieldValue.arrayUnion(member.uid))
        }.await()

        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    /**
     * 肩書きだけを書き換える。人の出入りではないので `memberUids` は触らない。
     * 1 か所しか書かないので `runBatch` も要らない。
     */
    override suspend fun updateMemberRole(
        calendarId: String,
        uid: String,
        role: MemberRole,
    ): Result<Unit> = try {

        firestore.collection(COLLECTION_CALENDARS)
            .document(calendarId)
            .collection(SUBCOLLECTION_MEMBERS)
            .document(uid)
            // 書類が無ければエラーにしたいので set ではなく update（要件定義書 §3.3 の表）。
            // enum は文字に直す（§4-(111)）
            .update("role", role.name.lowercase())
            .await()

        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun removeMember(calendarId: String, uid: String): Result<Unit> = try {

        val calendarDoc = firestore.collection(COLLECTION_CALENDARS).document(calendarId)
        val memberDoc = calendarDoc.collection(SUBCOLLECTION_MEMBERS).document(uid)

        firestore.runBatch { batch ->
            // ① 名簿の行を消す
            batch.delete(memberDoc)

            // ② 検索用の配列からも外す（addMember の逆）
            batch.update(calendarDoc, FIELD_MEMBER_UIDS, FieldValue.arrayRemove(uid))
        }.await()

        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    // ---- 35-D-1 --------------------------------------------------------

    override suspend fun getCalendar(calendarId: String): Result<Calendar?> = try {
        // TODO(35-D-1-2) 誰の：calendars の棚の ／ 何をする：この calendarId の書類を 1 回読む
        //   お手本は UserRepositoryImpl の getUser
        val snapshot = firestore.collection(COLLECTION_CALENDARS)
            .document(calendarId)
            .get()
            .await()

        // TODO(35-D-1-3) 書類があれば Calendar に組み立て、無ければ「無し」を返す（値を返す if。§5-(68)）
        //   組み立て係はこのファイルの下の toCalendar
        Result.success(if (snapshot.exists()) snapshot.toCalendar() else null)
    } catch (e: Exception) {
        Result.failure(e)
    }

    // Step 59：お手本は ProfileRepositoryImpl.updateProfile の ② と同じ形（書く場所が名刺ではなく部屋の書類なだけ）
    override suspend fun updateCalendarProfile(
        calendarId: String,
        name: String,
        iconEmoji: String?
    ): Result<Unit> = try {
        // TODO(59-A-3) 部屋の書類（calendars/{calendarId}）の 2 項目を書き換える。名札は "name" と "iconEmoji"、値は引数の name / iconEmoji
        //   ルールが「書き換えてよいのは name・photoUrl・iconEmoji だけ」と決めているので、update（あるものを書き換える）を使う
        //   形：firestore.collection(COLLECTION_CALENDARS).document(calendarId).update(mapOf(…)).await()
        firestore.collection(COLLECTION_CALENDARS).document(calendarId)
            .update(mapOf("name" to name, "iconEmoji" to iconEmoji))
            .await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    // Step 59：お手本は ProfileRepositoryImpl.uploadPhoto（Claude が書いた）
    override suspend fun uploadCalendarIcon(calendarId: String, jpeg: ByteArray): Result<Unit> =
        try {
            // Storage のルール（storage.rules）の match /calendars/{calendarId}/icon.jpg と同じ形
            val ref = storage.reference.child("calendars/$calendarId/icon.jpg")
            ref.putBytes(jpeg, storageMetadata { contentType = "image/jpeg" }).await()
            val url = ref.downloadUrl.await()
            firestore.collection(COLLECTION_CALENDARS).document(calendarId)
                .update(mapOf("photoUrl" to url.toString()))
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }

    // Step 59：お手本は ProfileRepositoryImpl.removePhoto（通行証が無いぶん短い）
    override suspend fun removeCalendarIcon(calendarId: String): Result<Unit> = try {
        runCatching { storage.reference.child("calendars/$calendarId/icon.jpg").delete().await() }
        // TODO(59-A-4) 部屋の書類の photoUrl を null にする（すぐ上の uploadCalendarIcon の firestore … .await() の 3 行と同じ形。値は null）
        firestore.collection(COLLECTION_CALENDARS).document(calendarId)
            .update(mapOf("photoUrl" to null))
            .await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}

// ---- 変換係（このファイルの中だけで使う。§4-㊱） --------------------------

/**
 * [Calendar] を Firestore に渡せる形（Map）に詰め替える。
 *
 * `memberUids` は domain の [Calendar] が持っていないので、**引数で受け取って足す**。
 * `type` は enum なので文字に直す（§4-(111)）。
 */
private fun Calendar.toMap(memberUids: List<String>): Map<String, Any?> = mapOf(
    "id" to id,
    "name" to name,
    "ownerUid" to ownerUid,
    "type" to type.name.lowercase(),        // enum は文字に直す（§4-(111)）
    "color" to color,
    "createdAt" to Date.from(createdAt),   // Instant は直接保存できない（お手本: ScheduleItem.toMap の updatedAt）
    FIELD_MEMBER_UIDS to memberUids,
)

/**
 * [CalendarMember] を Map に詰め替える。`role` は enum なので文字に直す（§4-(111)）。
 * 36-C で招待の承認からも使うので internal（§4-(131)）。名簿の行の書き方を 1 か所にまとめておくため。
 */
internal fun CalendarMember.toMap(): Map<String, Any?> = mapOf(
    "uid" to uid,
    "role" to role.name.lowercase(),        // enum は文字に直す。Step 37 のルールが小文字で照合する
    "joinedAt" to Date.from(joinedAt),    // Instant は直接保存できない
    "invitedBy" to invitedBy,   // String? なのでそのまま（null はそのまま保存される）
    // TODO(46-E-1) Step 46 で足した 2 つも書く。名札は "displayName" と "email"（どちらも String? なのでそのまま。invitedBy と同じ形）
    "displayName" to displayName,
    "email" to email,
)

/** Firestore の書類 1 件を [Calendar] に組み立て直す。`toUser()` と同じ形（§4-⑮、§6-㊺）。 */
private fun DocumentSnapshot.toCalendar(): Calendar = Calendar(
    // お手本は UserRepositoryImpl の toUser()。ただしこちらは「無くてよい項目」が無いので、
    // 6 つとも ?: throw で守る（欠けていたら壊れたデータ）
    id = getString("id") ?: throw IllegalStateException("idが入っていません"),
    name = getString("name") ?: throw IllegalStateException("nameが入っていません"),
    ownerUid = getString("ownerUid") ?: throw IllegalStateException("ownerUidが入っていません"),
    // 文字から enum に戻す（§4-(111)）。"personal" → "PERSONAL" → CalendarType.PERSONAL
    type = CalendarType.valueOf(
        (getString("type") ?: throw IllegalStateException("typeが入っていません")).uppercase()
    ),
    color = getString("color") ?: throw IllegalStateException("colorが入っていません"),
    createdAt = getDate("createdAt")?.toInstant()
        ?: throw IllegalStateException("createdAtが入っていません"),
    // TODO(59-A-2) Step 59：写真と絵文字も読む。どちらも「無いことがある」ので ?: throw を付けない（46-E-2 の displayName と同じ形）
    //   名札は "photoUrl" と "iconEmoji"
    photoUrl = getString("photoUrl"),
    iconEmoji = getString("iconEmoji"),
)

/** Firestore の書類 1 件を [CalendarMember] に組み立て直す。 */
private fun DocumentSnapshot.toCalendarMember(): CalendarMember = CalendarMember(
    uid = getString("uid") ?: throw IllegalStateException("uidが入っていません"),
    role = MemberRole.valueOf(
        (getString("role") ?: throw IllegalStateException("roleが入っていません")).uppercase()
    ),
    joinedAt = getDate("joinedAt")?.toInstant()
        ?: throw IllegalStateException("joinedAtが入っていません"),
    // invitedBy は「無いことがある」ので ?: throw を付けない（toUser の email と同じ）
    invitedBy = getString("invitedBy"),
    // TODO(46-E-2) 名前とメールも読む。Step 46 より前の行には無いので ?: throw を付けない（invitedBy と同じ形）
    displayName = getString("displayName"),
    email = getString("email"),
    // TODO(60-A-2) Step 60：アイコンの 3 つも読む。無いことがあるので ?: throw を付けない（すぐ上の 2 行と同じ形）
    //   名札は "photoUrl"・"iconEmoji"・"iconColor"
    photoUrl = getString("photoUrl"),
    iconEmoji = getString("iconEmoji"),
    iconColor = getString("iconColor"),
)
