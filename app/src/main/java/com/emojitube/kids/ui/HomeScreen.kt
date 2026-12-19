package com.emojitube.kids.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emojitube.kids.AppViewModel
import com.emojitube.kids.EmojiItem

@Composable
fun HomeScreen(vm: AppViewModel) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QueryBar(vm, Modifier.weight(1f))
            Spacer(Modifier.width(4.dp))
            // Com PIN definido, o guia fica dentro das configurações.
            if (!vm.hasPin) {
                IconButton(onClick = { vm.openAbout() }) {
                    Icon(Icons.Default.Info, contentDescription = "Sobre o aplicativo", tint = AppColors.muted)
                }
            }
            IconButton(onClick = { vm.openSettings() }) {
                Icon(Icons.Default.Settings, contentDescription = "Configurações", tint = AppColors.muted)
            }
        }
        HistoryRow(vm)
        EmojiKeyboard(vm, Modifier.weight(1f).fillMaxWidth())
        Spacer(Modifier.height(4.dp))
        TextKeyboard(vm)
    }
}

@Composable
private fun QueryBar(vm: AppViewModel, modifier: Modifier) {
    val listState = rememberLazyListState()
    val size = vm.queryEmojis.size
    LaunchedEffect(size) {
        if (size > 0) listState.animateScrollToItem(size - 1)
    }
    Row(
        modifier
            .height(68.dp)
            .clip(RoundedCornerShape(34.dp))
            .background(Color.White)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (size == 0) {
                Text("👇", fontSize = 30.sp)
            } else {
                LazyRow(state = listState) {
                    itemsIndexed(vm.queryEmojis) { _, e ->
                        val display = if (e == " ") "␣" else e
                        Text(display, fontSize = 36.sp, modifier = Modifier.padding(horizontal = 2.dp))
                    }
                }
            }
        }
        IconButton(onClick = { vm.clearQuery() }, enabled = size > 0) {
            Icon(Icons.Default.Delete, contentDescription = "Limpar tudo")
        }
        IconButton(onClick = { vm.backspace() }, enabled = size > 0) {
            Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Apagar")
        }
        FilledIconButton(
            onClick = { vm.search() },
            enabled = size > 0,
            modifier = Modifier.size(52.dp),
        ) {
            Icon(Icons.Default.Search, contentDescription = "Buscar", modifier = Modifier.size(30.dp))
        }
    }
}

@Composable
private fun HistoryRow(vm: AppViewModel) {
    if (vm.history.isEmpty()) return
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 4.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("🕒", fontSize = 22.sp)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(vm.history.toList()) { q ->
                Box(
                    Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(AppColors.chip)
                        .clickable { vm.search(q) }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(q, fontSize = 26.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun EmojiKeyboard(vm: AppViewModel, modifier: Modifier = Modifier) {
    var tab by remember { mutableIntStateOf(0) }
    val cats = vm.categories
    if (tab > cats.size) tab = 0

    Column(modifier.background(Color.White, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))) {
        LazyRow(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            contentPadding = PaddingValues(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item { TabButton("⭐", tab == 0) { tab = 0 } }
            itemsIndexed(cats) { i, c -> TabButton(c.icon, tab == i + 1) { tab = i + 1 } }
        }

        if (cats.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            val shown: List<EmojiItem> = if (tab == 0) vm.topUsed else cats[tab - 1].items
            key(tab) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(64.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(6.dp),
                ) {
                    items(shown, key = { it.emoji }) { item ->
                        EmojiCell(item) { picked -> vm.addEmoji(picked) }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabButton(icon: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(if (selected) AppColors.chip else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(icon, fontSize = 24.sp)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EmojiCell(item: EmojiItem, onPick: (String) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Box(
        Modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = { onPick(item.emoji) },
                onLongClick = { if (item.skins.isNotEmpty()) menu = true },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(item.emoji, fontSize = 34.sp, textAlign = TextAlign.Center)
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            item.skins.chunked(5).forEach { line ->
                Row(Modifier.padding(horizontal = 8.dp)) {
                    line.forEach { s ->
                        Text(
                            s,
                            fontSize = 32.sp,
                            modifier = Modifier
                                .clickable {
                                    menu = false
                                    onPick(s)
                                }
                                .padding(6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TextKeyboard(vm: AppViewModel, modifier: Modifier = Modifier) {
    val numberRow = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    val letterRow1 = listOf("A", "B", "C", "D", "E", "F", "G", "H", "I")
    val letterRow2 = listOf("J", "K", "L", "M", "N", "O", "P", "Q", "R")
    val letterRow3 = listOf("S", "T", "U", "V", "W", "X", "Y", "Z", " ")

    Column(
        modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        KeyRow(numberRow) { vm.addEmoji(it) }
        KeyRow(letterRow1) { vm.addEmoji(it) }
        KeyRow(letterRow2) { vm.addEmoji(it) }
        KeyRow(letterRow3) { vm.addEmoji(it) }
    }
}

@Composable
private fun KeyRow(keys: List<String>, onKey: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
    ) {
        for (k in keys) {
            val label = if (k == " ") "␣" else k
            val weight = if (k == " ") 1.5f else 1f
            Box(
                Modifier
                    .weight(weight)
                    .height(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(AppColors.chip)
                    .clickable { onKey(k) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    fontSize = 17.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = Color.DarkGray,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
