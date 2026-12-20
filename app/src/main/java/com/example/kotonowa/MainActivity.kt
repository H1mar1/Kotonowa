package com.example.kotonowa

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.kotonowa.data.remote.EXTRA_CHAT_CALENDAR_ID
import com.example.kotonowa.data.remote.EXTRA_DM_CHAT_ID
import com.example.kotonowa.presentation.navigation.KotonowaNavHost
import com.example.kotonowa.ui.theme.KotonowaTheme
import dagger.hilt.android.AndroidEntryPoint
import com.example.kotonowa.domain.repository.ThemeColorRepository
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import javax.inject.Inject

/** `@AndroidEntryPoint` を付けると、この Activity 配下で Hilt が材料を配れるようになる。 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    // Step 70：テーマの色の窓口。Activity はコンストラクタで材料を受け取れないので、Hilt に後から入れてもらう（grammar §8-(137)）
    @Inject
    lateinit var themeColorRepository: ThemeColorRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Step 50：チャットの通知から開かれたなら、依頼書に書き添えられたカレンダーの id（grammar §8-(150)）。
        // savedInstanceState が null ＝「初めて作られた」。画面を回したときの作り直しでは読まない（同じトークへ何度も飛ばないため）
        val chatCalendarIdFromNotification: String? =
            if (savedInstanceState == null) {
                // TODO(50-F-3) 誰の：この Activity を開いた依頼書（intent）の ／ 何をする：名札 EXTRA_CHAT_CALENDAR_ID の文字を読む（getStringExtra(名札)）
                intent.getStringExtra(EXTRA_CHAT_CALENDAR_ID)
            } else {
                null
            }

        // Step 51-I：DM の通知から開かれたなら、依頼書に書き添えられた DM の部屋の id（すぐ上と同じ考え方）
        val dmChatIdFromNotification: String? =
            if (savedInstanceState == null) {
                // TODO(51-I-3) 誰の：この Activity を開いた依頼書〔箱〕intent の ／ 何をする：名札〔箱〕EXTRA_DM_CHAT_ID の文字を読む〔係〕
                //   お手本はすぐ上の intent.getStringExtra(EXTRA_CHAT_CALENDAR_ID)（名札だけ違う）
                intent.getStringExtra(EXTRA_DM_CHAT_ID)
            } else {
                null
            }

        setContent {
            // Step 70：選んだ色を見張る。設定で選び直すと、ここが変わって全画面の色が塗り替わる
            val themeColor by themeColorRepository.themeColor.collectAsStateWithLifecycle()
            KotonowaTheme(themeColor = themeColor) {

                // Android 13 以降は通知に許可が要る（grammar §8-(100)）。
                // いまは起動時に尋ねる。将来はリマインダーを設定した瞬間に尋ねる形へ寄せる。
                val launcher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                ) { granted ->
                    // 拒否されても画面は使える。通知だけが出なくなる
                }

                // LaunchedEffect(Unit) で包まないと、画面が描き直されるたびにダイアログが出る（§8-(101)）
                LaunchedEffect(Unit) {
                    // POST_NOTIFICATIONS は Android 13 で追加された権限。
                    // minSdk 26 なので、古い端末で呼ばないよう世代で分ける（§8-(102)）
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                // これから開くトーク（Step 50。Claude が書いた）。開いたら null に戻す。
                // rememberSaveable は画面を回しても覚えている remember（開き終わった null のまま保つ。grammar §8-(150)）
                var chatToOpen by rememberSaveable { mutableStateOf(chatCalendarIdFromNotification) }
                // これから開く DM（Step 51-I。Claude が書いた。すぐ上の chatToOpen と同じ形）
                var dmToOpen by rememberSaveable { mutableStateOf(dmChatIdFromNotification) }

                // Step 63-A：外側の Scaffold をやめた（Claude）。ここで時計の帯・ナビゲーションの帯の余白を空けると、
                //   自分の Scaffold を持つ画面（カレンダー・チャットなど）がもう一度空けて、上下の余白が二重になっていた。
                //   余白は各画面が自分で空ける：Scaffold のある画面は Scaffold が、無い画面は systemBarsPadding()（grammar §3-(177)）
                // Step 63-E：全画面の下に、テーマの背景色の台紙（Surface）を 1 枚敷く（形は Claude）。
                //   Scaffold のある画面は Scaffold が背景を塗るが、無い画面（詳細・作成・ログインなど）は誰も塗らず、
                //   窓（Activity）の既定の背景（灰色がかった白）が見えていた。ここで塗れば全画面がさくらの白に揃う
                Surface(
                    // TODO(63-E) 台紙の色。誰の：テーマ（MaterialTheme）の・色の一覧（colorScheme）の ／ 何か：背景（background）
                    //   お手本：CalendarScreen の「閲覧のみ」の color = MaterialTheme.colorScheme.onSurfaceVariant（最後の名前だけ違う）
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    KotonowaNavHost(
                        modifier = Modifier.fillMaxSize(),
                        openChatCalendarId = chatToOpen,
                        onChatOpened = { chatToOpen = null },
                        openDmChatId = dmToOpen,
                        onDmOpened = { dmToOpen = null },
                    )
                }
            }
        }
    }
}
