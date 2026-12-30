package com.example.kotonowa.di

import com.example.kotonowa.domain.repository.ReminderSettingRepository
import com.example.kotonowa.data.repository.ReminderSettingRepositoryImpl
import com.example.kotonowa.domain.repository.PlaceSearchRepository
import com.example.kotonowa.domain.repository.ThemeColorRepository
import com.example.kotonowa.data.local.GeocoderPlaceSearchRepository
import com.example.kotonowa.data.local.ThemeColorRepositoryImpl
import com.example.kotonowa.data.repository.ProfileRepositoryImpl
import com.example.kotonowa.domain.repository.ProfileRepository
import com.example.kotonowa.data.local.ReminderSchedulerImpl
import com.example.kotonowa.data.local.SelectedCalendarRepositoryImpl
import com.example.kotonowa.data.repository.AuthRepositoryImpl
import com.example.kotonowa.data.repository.CalendarRepositoryImpl
import com.example.kotonowa.data.repository.ChatReadRepositoryImpl
import com.example.kotonowa.data.repository.ChatRepositoryImpl
import com.example.kotonowa.data.repository.InviteRepositoryImpl
import com.example.kotonowa.data.repository.ScheduleRepositoryImpl
import com.example.kotonowa.data.repository.UserRepositoryImpl
import com.example.kotonowa.domain.repository.AuthRepository
import com.example.kotonowa.domain.repository.CalendarRepository
import com.example.kotonowa.domain.repository.ChatReadRepository
import com.example.kotonowa.domain.repository.ChatRepository
import com.example.kotonowa.domain.repository.InviteRepository
import com.example.kotonowa.domain.repository.ReminderScheduler
import com.example.kotonowa.domain.repository.ScheduleRepository
import com.example.kotonowa.domain.repository.SelectedCalendarRepository
import com.example.kotonowa.domain.repository.UserRepository
import com.example.kotonowa.data.repository.NotificationSettingRepositoryImpl
import com.example.kotonowa.data.repository.PushTokenRepositoryImpl
import com.example.kotonowa.domain.repository.NotificationSettingRepository
import com.example.kotonowa.domain.repository.PushTokenRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * 「domain 層の interface を頼まれたら、対応する data 層の実装を渡す」という対応表。
 *
 * ViewModel は interface（お品書き）しか知らないので、
 * どの実装が担当するかをここで一箇所にまとめて決めている。
 *
 * こう分けておくと、テストのときは偽物の実装に差し替えられる。
 * 新しい Repository を作ったら、ここに 1 つ足すのを忘れないこと
 * （足し忘れると `[Dagger/MissingBinding]` でビルドが通らない）。
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindScheduleRepository(impl: ScheduleRepositoryImpl): ScheduleRepository

    @Binds
    @Singleton
    abstract fun bindReminderScheduler(impl: ReminderSchedulerImpl): ReminderScheduler

    @Binds
    @Singleton
    abstract fun bindUserRepositoryImpl(impl: UserRepositoryImpl): UserRepository

    @Binds
    @Singleton
    abstract fun bindCalendarRepository(impl: CalendarRepositoryImpl): CalendarRepository

    // TODO(33-A-3) 掲示板の約束を頼まれたら、実装を渡す（上の 5 つと同じ形）
    @Binds
    @Singleton
    abstract fun bindSelectedCalendarRepository(impl: SelectedCalendarRepositoryImpl): SelectedCalendarRepository

    // TODO(35-C-5) 招待の約束を頼まれたら、実装を渡す（上と同じ形。@Binds と @Singleton も付ける）
    //   ファイルの上の import も 2 行足す（InviteRepositoryImpl と InviteRepository）
    @Binds
    @Singleton
    abstract fun bindInviteRepository(impl: InviteRepositoryImpl):InviteRepository

    // プッシュ通知の宛先の登録係（Step 41）。上と同じ形
    @Binds
    @Singleton
    abstract fun bindPushTokenRepository(impl: PushTokenRepositoryImpl): PushTokenRepository

    // 通知設定の窓口（Step 45）。上と同じ形
    @Binds
    @Singleton
    abstract fun bindNotificationSettingRepository(
        impl: NotificationSettingRepositoryImpl,
    ): NotificationSettingRepository

    // チャットの窓口（Step 49）。上と同じ形
    @Binds
    @Singleton
    abstract fun bindChatRepository(impl: ChatRepositoryImpl): ChatRepository

    // 未読の窓口（Step 52）。上と同じ形
    // TODO(52-A-5) 約束 ChatReadRepository を頼まれたら、実装 ChatReadRepositoryImpl を渡す。
    //   すぐ上の 3 行（@Binds / @Singleton / abstract fun bindChatRepository(…)）と同じ形。関数の名前は bindChatReadRepository
    @Binds
    @Singleton
    abstract  fun bindChatReadRepository(impl: ChatReadRepositoryImpl): ChatReadRepository

    // TODO(58-B-7) Step 58：プロフィールの窓口（約束 ProfileRepository）に、実装 ProfileRepositoryImpl を結びつける
    //   すぐ上の 3 行と同じ形。関数の名前は bindProfileRepository
    @Binds
    @Singleton
    abstract fun bindProfileRepository(impl: ProfileRepositoryImpl):ProfileRepository

    // テーマの色の窓口（Step 70）。上と同じ形
    @Binds
    @Singleton
    abstract fun bindThemeColorRepository(impl: ThemeColorRepositoryImpl): ThemeColorRepository

    // TODO(81-D-2-a) Step 81：場所を探す窓口（約束 PlaceSearchRepository）に、実装 GeocoderPlaceSearchRepository を結びつける
    //   すぐ上の 3 行と同じ形。関数の名前は bindPlaceSearchRepository
    @Binds
    @Singleton
    abstract fun bindPlaceSearchRepository(impl: GeocoderPlaceSearchRepository): PlaceSearchRepository

    // Step 83：自分のリマインダー設定（予定の下の reminders/{uid}）
    // TODO(83-A-4) 約束の〔型〕を書く。お手本はすぐ上の bindPlaceSearchRepository（: の右は約束。81-D-2 で踏んだところ）
    @Binds
    @Singleton
    abstract fun bindReminderSettingRepository(impl: ReminderSettingRepositoryImpl): ReminderSettingRepository
}
