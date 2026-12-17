package com.example.kotonowa.domain.repository

import com.example.kotonowa.domain.model.User
import kotlinx.coroutines.flow.Flow

/**
 * 自分のプロフィール（アカウント名・アイコン）の窓口（Step 58）。
 *
 * 置き場所は 3 か所あり、この窓口が必ずそろえて書き換える。
 * - ログインの通行証（Firebase Auth）の displayName / photoUrl … 名簿の行・発言のルールがこの名前と照合する
 * - 名刺 users/{uid} … 画面が見張る・Cloud Functions が名簿の行と DM の部屋へ書き写す元
 * - 写真本体 … Firebase Storage の users/{uid}/avatar.jpg
 */
interface ProfileRepository {

    /** 自分の名刺を見張る。名刺がまだ無ければ null が流れる */
    fun observeMyProfile(uid: String): Flow<User?>

    /** 名前と絵文字のアイコンを書き換える。写真はそのまま（写真の出し入れは下の 2 つ） */
    suspend fun updateProfile(name: String, iconEmoji: String?, iconColor: String?): Result<Unit>

    /** 写真を置く（置き換える）。[jpeg] は 256px に縮めた JPEG の中身。置いたら写真の場所（URL）を通行証と名刺に書く */
    suspend fun uploadPhoto(jpeg: ByteArray): Result<Unit>

    /** 写真を外す（Storage から消し、通行証と名刺の photoUrl を null にする） */
    suspend fun removePhoto(): Result<Unit>
}
