package com.example.kotonowa.presentation.common

import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kotonowa.ui.theme.KotonowaTheme

/**
 * 画面の下のタブの種類（Step 47-E）。2 択でも enum にすると、名前で読める（47-B の TaskFilter と同じ）。
 * Step 49-F で CHAT（チャット）を足した。足すと `when (tab)` の枝が足りない所がビルドで止まるので、直し忘れない。
 */
enum class MainTab { CALENDAR, TASKS, CHAT }

/**
 * 画面の下の「カレンダー／タスク／チャット」のタブ（Step 47-E。grammar §3-(145)）。
 *
 * カレンダー・タスク・チャットの 3 画面の Scaffold の bottomBar に置く。
 * どちらが選ばれているかは外から受け取り、押されたら呼び鈴を鳴らすだけ。行き先は知らない（NavHost が決める）。
 *
 * @param selected 今いる画面のタブ
 * @param onTabSelected タブが押されたら、そのタブで鳴らす呼び鈴
 */
@Composable
fun MainBottomBar(
    selected: MainTab,
    onTabSelected: (MainTab) -> Unit,
    viewModel: MainBottomBarViewModel = hiltViewModel(),
) {
    // Step 52-D：頭脳から「未読のトークがあるか」を受け取って、見た目係に渡す（ほかの画面の Screen ＋ Content と同じ 2 段）
    val hasUnreadChat by viewModel.hasUnreadChat.collectAsStateWithLifecycle()

    MainBottomBarContent(
        selected = selected,
        hasUnreadChat = hasUnreadChat,
        onTabSelected = onTabSelected,
    )
}

/**
 * 下のタブの見た目係（Step 52-D で MainBottomBar から分けた）。頭脳を持たないので Preview で描ける。
 *
 * @param hasUnreadChat 読んでいないトークがあるか。「はい」ならチャットのタブの絵の角に赤い点
 */
@Composable
private fun MainBottomBarContent(
    selected: MainTab,
    hasUnreadChat: Boolean,
    onTabSelected: (MainTab) -> Unit,
) {
    NavigationBar {
        NavigationBarItem(
            // TODO(47-E-1) 選ばれているか：引数の selected が「カレンダー」と同じか（47-D-3 と同じ形。比べる相手は MainTab）
            selected = selected == MainTab.CALENDAR,
            // TODO(47-E-2) 押されたら：誰の：呼び鈴 onTabSelected を ／ 何をする：「カレンダー」を渡して鳴らす（47-D-4 と同じ形）
            onClick = { onTabSelected(MainTab.CALENDAR) },
            icon = { Text("📅") },
            label = { Text("カレンダー") },
        )
        NavigationBarItem(
            // TODO(47-E-3) 47-E-1 / 47-E-2 の「タスク」版
            selected = selected == MainTab.TASKS,
            onClick = { onTabSelected(MainTab.TASKS) },
            icon = { Text("✅") },
            label = { Text("タスク") },
        )
        NavigationBarItem(
            // TODO(49-F-1) 47-E-3 の「チャット」版。選ばれているか：selected が MainTab.CHAT と同じか ／
            //   押されたら：誰の：呼び鈴 onTabSelected を ／ 何をする：「チャット」を渡して鳴らす
            selected = selected == MainTab.CHAT,
            onClick = { onTabSelected(MainTab.CHAT) },
            // Step 52-D：絵の右上に未読の赤い点（grammar §3-(132)。ホームの ▼ の点と同じ部品）。
            // 箱（BadgedBox）はいつも置いておき、中の印だけ出し分ける（点が出た瞬間に絵の位置がずれないように）
            icon = {
                BadgedBox(
                    badge = {
                        // TODO(52-D-5) 点を出す条件：この見た目係が受け取った「未読のトークがあるか」〔箱〕hasUnreadChat
                        //   52-C-6 の if (row.hasUnread) と同じ形。ここでは row. が要らない（引数の〔箱〕をそのまま書ける）
                        if (hasUnreadChat) {
                            Badge()
                        }
                    },
                ) {
                    Text("💬")
                }
            },
            label = { Text("チャット") },
        )
    }
}

@Preview(showBackground = true, name = "未読なし")
@Composable
private fun MainBottomBarPreview() {
    KotonowaTheme {
        MainBottomBarContent(selected = MainTab.TASKS, hasUnreadChat = false, onTabSelected = {})
    }
}

@Preview(showBackground = true, name = "未読あり")
@Composable
private fun MainBottomBarUnreadPreview() {
    KotonowaTheme {
        MainBottomBarContent(selected = MainTab.CALENDAR, hasUnreadChat = true, onTabSelected = {})
    }
}
