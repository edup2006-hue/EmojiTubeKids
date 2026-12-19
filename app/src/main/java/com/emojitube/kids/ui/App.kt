package com.emojitube.kids.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.emojitube.kids.AppViewModel
import com.emojitube.kids.Screen

@Composable
fun App(vm: AppViewModel) {
    val screen = vm.screen
    BackHandler(enabled = vm.canGoBack) { vm.pop() }

    val bg = if (screen is Screen.Player) Color.Black else AppColors.bg
    Box(
        Modifier
            .fillMaxSize()
            .background(bg)
            .safeDrawingPadding(),
    ) {
        when (screen) {
            is Screen.Home -> HomeScreen(vm)
            is Screen.Results -> ResultsScreen(vm)
            is Screen.Player -> PlayerScreen(
                video = screen.video,
                compat = vm.compatPlayer,
                onBack = { vm.pop() },
            )
            is Screen.Settings -> SettingsScreen(vm)
            is Screen.Login -> LoginScreen(vm)
            is Screen.About -> AboutScreen(first = screen.first, onClose = { vm.pop() })
        }
        if (vm.showPinDialog) {
            PinDialog(
                error = vm.pinError,
                onDismiss = { vm.dismissPin() },
                onSubmit = { vm.submitPin(it) },
            )
        }
    }
}
