package com.example.kotonowa.di

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.memoryCacheSettings
import com.google.firebase.firestore.memoryEagerGcSettings
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.storage.FirebaseStorage
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Firebase の SDK が用意しているオブジェクトを Hilt に登録するモジュール。
 *
 * FirebaseAuth などは自分で `new` できず `getInstance()` で取り出す作りになっているため、
 * 「取り出し方」をここで教えておく。
 */
@Module
@InstallIn(SingletonComponent::class)
object FirebaseModule {

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

    /**
     * Firestore の窓口（Step 54 で設定を足した）。
     *
     * 読んだ書類の写し（キャッシュ）を、端末のファイルではなく**メモリだけ**に置き、
     * 見張りが外れた書類の写しはすぐ捨てる（2026-12-08 にユーザーが選択）。
     * ログアウトすると全画面の見張りが止まるので、前の人の予定・トークの写しが端末に残らない。
     * 代わりに、電波の無い所でアプリを開き直すと前回の予定は出ない（要件定義書 §7 のオフライン対応）。
     *
     * ⚠️ 設定は「窓口を初めて使う前」にしか変えられない。ここ（Hilt が窓口を初めて作る場所）で必ず済ませる。
     */
    @Provides
    @Singleton
    fun provideFirebaseFirestore(): FirebaseFirestore {
        // 設定の紙を作る（Claude が書いた。grammar §4-(162)）
        //   写しの置き場所 … メモリ（memoryCacheSettings）
        //   捨て方       … 見張りが外れたらすぐ捨てる（memoryEagerGcSettings。Eager ＝「待たずに」）
        val settings = firestoreSettings {
            setLocalCacheSettings(
                memoryCacheSettings {
                    setGcSettings(memoryEagerGcSettings { })
                }
            )
        }

        return FirebaseFirestore.getInstance().apply {
            // この窓口の設定を、上で作った紙に差し替える（apply の中なので「この窓口の」は書かなくてよい。grammar §8-(139)。
            //   ユーザーの依頼で Claude が書いた）
            firestoreSettings = settings
        }
    }

    // プッシュ通知の受付（Step 41）。端末の宛先（FCM トークン）をもらうのに使う
    @Provides
    @Singleton
    fun provideFirebaseMessaging(): FirebaseMessaging = FirebaseMessaging.getInstance()

    // サーバーの関数の呼び出し口（Step 46）。関数を置いた場所（東京）を指定する。
    // 指定しないと既定の us-central1 に電話してしまい、「そんな関数は無い」（NOT_FOUND）になる
    @Provides
    @Singleton
    fun provideFirebaseFunctions(): FirebaseFunctions = FirebaseFunctions.getInstance("asia-northeast1")

    /**
     * Step 58：写真を置く倉庫（Firebase Storage）の窓口。
     * どの倉庫（バケット）を使うかは google-services.json の storage_bucket（kotonowa-3b2fb.firebasestorage.app）で決まる
     */
    @Provides
    @Singleton
    fun provideFirebaseStorage(): FirebaseStorage = FirebaseStorage.getInstance()
}
