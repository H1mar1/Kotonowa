package com.example.kotonowa.domain.model

/**
 * 「どのトークか」（Phase 5 / Step 51）。
 *
 * グループのトークは共有カレンダーの id で、DM は DM の部屋の id で見分ける。
 * どちらも文字 1 つだが、ただの String にすると「これはカレンダーの id？ DM の id？」が型から分からず、
 * 取り違えてもビルドが通ってしまう（Step 19-D の calendarId / createdBy と同じ落とし穴）。
 * そこで仲間を 2 つだけに封をした sealed interface で包む（grammar §7-㉘。SplashUiState と同じ形）。
 * when で分けると、Group の枝では calendarId、Direct の枝では chatId が必ずある。
 */
sealed interface ChatRoomId {

    // TODO(51-A-1) グループ：どの共有カレンダーのトークか。文字の calendarId を 1 つ持つ
    //   ( ) の中は ChatMessage の 1 行と同じ「val 名前: 型」の形
    data class Group(val calendarId: String) : ChatRoomId

    // TODO(51-A-2) DM：どの DM の部屋か。文字の chatId を 1 つ持つ（51-A-1 と同じ形）
    data class Direct(val chatId: String) : ChatRoomId
}

/**
 * 「最後に読んだ時刻」の表（Step 52）で使う、トークごとの見出しの文字。
 * グループのカレンダー id と DM の部屋の id が、たまたま同じ文字になっても取り違えないよう、頭に種類を付ける。
 * 例：Group("abc") → "group_abc"、Direct("u1_u2") → "dm_u1_u2"
 *
 * ChatRoomId に足した拡張プロパティ（読むたびに計算する val。grammar §4-(135) の get() と同じ考え方）。
 * roomId.readKey と書ける。
 */
val ChatRoomId.readKey: String
    get() = when (this) {
        is ChatRoomId.Group -> "group_$calendarId"
        // TODO(52-A-1) DM の札なら "dm_" の後ろに、この札の chatId〔箱〕をつなげた文字
        //   すぐ上の ChatRoomId.Group の枝と同じ形（文字列テンプレート $。§6-㉖）。頭の文字と、中身の〔箱〕の名前だけ違う
        is ChatRoomId.Direct -> "dm_$chatId"
    }
