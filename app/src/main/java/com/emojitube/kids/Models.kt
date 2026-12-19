package com.emojitube.kids

data class EmojiItem(
    val emoji: String,
    val label: String,
    val skins: List<String> = emptyList(),
)

data class EmojiCategory(
    val icon: String,
    val title: String,
    val items: List<EmojiItem>,
)

data class VideoItem(
    val id: String,
    val title: String,
    val channel: String,
    val thumb: String,
    val duration: String?,
)

data class SearchResult(
    val videos: List<VideoItem>,
    val nextPageToken: String?,
)

sealed interface Screen {
    data object Home : Screen
    data object Results : Screen
    data class Player(val video: VideoItem) : Screen
    data object Settings : Screen
    data object Login : Screen
    data class About(val first: Boolean) : Screen
}
