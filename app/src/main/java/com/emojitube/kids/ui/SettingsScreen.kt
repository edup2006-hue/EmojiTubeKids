package com.emojitube.kids.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.emojitube.kids.AppViewModel

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val ctx = LocalContext.current
    var pinDialog by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.pop() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
            }
            Text("Configurações (pais)", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }

        Section("Sobre o aplicativo") {
            Text("Informações principais e instruções de uso.")
            OutlinedButton(onClick = { vm.openAbout() }) { Text("Ver instruções") }
        }

        Section("PIN dos pais") {
            Text(
                if (vm.hasPin) "PIN ativo: as configurações pedem o PIN."
                else "Sem PIN: qualquer pessoa abre estas configurações. Defina um PIN!",
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { pinDialog = true }) {
                    Text(if (vm.hasPin) "Trocar PIN" else "Definir PIN")
                }
                if (vm.hasPin) {
                    OutlinedButton(onClick = { vm.removePin() }) { Text("Remover PIN") }
                }
            }
        }

        Section("Conta Google (opcional)") {
            Text(
                if (vm.loggedIn) "Conectada. Os vídeos usam a sua conta (ex.: YouTube Premium, sem anúncios)."
                else "Sem conta: o app funciona normalmente, com anúncios.",
            )
            if (vm.loggedIn) {
                OutlinedButton(onClick = { vm.logout() }) { Text("Sair da conta") }
            } else {
                Button(onClick = { vm.openLogin() }) { Text("Entrar com conta Google") }
            }
            Text(
                "Obs.: o Google às vezes bloqueia login dentro de apps. Se aparecer erro, o app segue funcionando sem conta.",
                fontSize = 12.sp,
                color = Color.Gray,
            )
        }

        Section("Busca no YouTube") {
            OutlinedTextField(
                value = vm.apiKey,
                onValueChange = { vm.updateApiKey(it) },
                label = { Text("Chave da API (YouTube Data API v3)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "Recomendado: com a chave a busca é oficial e filtra vídeos que não podem ser exibidos. " +
                    "Sem chave, o app usa um modo alternativo (experimental).",
                fontSize = 12.sp,
                color = Color.Gray,
            )
            SwitchRow("Busca segura (conteúdo infantil)", vm.safeSearch) { vm.updateSafeSearch(it) }
        }

        Section("Reprodução e voz") {
            SwitchRow("Falar o nome do emoji ao tocar", vm.speakEmoji) { vm.updateSpeakEmoji(it) }
            OutlinedButton(onClick = { vm.testVoice() }) { Text("Testar voz (\"cachorro\")") }
            SwitchRow("Modo compatibilidade (site do YouTube)", vm.compatPlayer) { vm.updateCompatPlayer(it) }
            Text(
                "Use o modo compatibilidade só se algum vídeo não tocar no player normal. " +
                    "Nele o YouTube mostra sugestões de outros vídeos.",
                fontSize = 12.sp,
                color = Color.Gray,
            )
        }

        Section("Dados") {
            OutlinedButton(onClick = { vm.clearHistory() }) { Text("Limpar histórico de buscas") }
            OutlinedButton(onClick = { vm.resetUsage() }) { Text("Zerar \"mais usados\"") }
        }

        Section("Travar o app (modo criança)") {
            Text(
                "Ative \"Fixação de tela\" nas configurações do Android e toque abaixo. " +
                    "Para sair: segure Voltar + Visão geral (ou o gesto equivalente).",
                fontSize = 13.sp,
            )
            OutlinedButton(onClick = {
                try {
                    ctx.findActivity()?.startLockTask()
                } catch (e: Exception) {
                    // sem permissão / não suportado
                }
            }) { Text("Fixar tela agora") }
        }

        Text("EmojiTube Kids 1.1", fontSize = 12.sp, color = Color.Gray)
    }

    if (pinDialog) {
        SetPinDialog(
            onDismiss = { pinDialog = false },
            onSave = {
                vm.savePin(it)
                pinDialog = false
            },
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        content()
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
