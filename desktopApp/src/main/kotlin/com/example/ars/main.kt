package com.example.ars

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import ars.shared.generated.resources.Res
import ars.shared.generated.resources.ars_icon_image
import org.jetbrains.compose.resources.painterResource

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Ars",
        icon = painterResource(Res.drawable.ars_icon_image),
    ) {
        App(usarNavegacionLateral = true)
    }
}
