package com.emojitube.kids.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class GuideItem(val icon: String, val title: String, val text: String)

private val GUIDE = listOf(
    GuideItem("👇", "Buscar vídeos", "Toque em um ou mais emojis e depois na lupa. Cada toque fala o nome do emoji. Também dá para escrever com as letras e os números."),
    GuideItem("📺", "Assistir", "Toque em uma miniatura e o vídeo abre dentro do app. A seta no canto superior esquerdo volta para os resultados."),
    GuideItem("⭐", "Atalhos", "A estrela reúne os emojis mais usados. O relógio mostra as últimas buscas: toque para repetir."),
    GuideItem("🔒", "PIN dos pais", "Toque na engrenagem e defina um PIN. Depois disso, as configurações só abrem com ele. Se esquecer o PIN, limpe os dados do app no Android."),
    GuideItem("🔎", "Chave do YouTube", "Nas configurações, cole uma chave da YouTube Data API v3. Com ela, a busca é a oficial. Sem ela, o app usa um modo experimental que pode parar de funcionar."),
    GuideItem("🛡️", "Supervisão", "A busca segura vem ligada, mas nenhum filtro é perfeito. Acompanhe o que a criança assiste."),
    GuideItem("📌", "Travar no app", "Ative a fixação de tela no Android e use o botão Fixar tela agora, nas configurações do app."),
    GuideItem("🌐", "Internet e voz", "Os vídeos precisam de internet. Para ouvir os nomes dos emojis, instale a voz em português nas configurações de texto para fala do Android."),
)

@Composable
fun AboutScreen(first: Boolean, onClose: () -> Unit) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    if (first) "Boas-vindas ao EmojiTube Kids" else "Sobre o EmojiTube Kids",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text("Busca de vídeos do YouTube com emojis, para quem ainda não escreve.", fontSize = 16.sp)
                GUIDE.forEach { item -> GuideRow(item) }
                Text("EmojiTube Kids 1.1. Aplicativo independente, sem vínculo com o YouTube ou o Google.", fontSize = 12.sp, color = Color.Gray)
            }
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (first) {
                Text("Para rever, abra as configurações e toque em Ver instruções.", fontSize = 13.sp, color = Color.DarkGray)
            }
            Button(onClick = onClose, modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth().height(52.dp)) {
                Text(if (first) "Começar" else "Fechar", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun GuideRow(item: GuideItem) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color.White, RoundedCornerShape(16.dp))
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(item.icon, fontSize = 26.sp)
        Column(Modifier.weight(1f)) {
            Text(item.title, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text(item.text, fontSize = 15.sp, lineHeight = 21.sp)
        }
    }
}
