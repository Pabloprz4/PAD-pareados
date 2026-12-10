package com.example.ars

import android.Manifest
import android.app.LocaleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.LocaleList
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.view.WindowCompat
import com.example.ars.features.escaner.presentation.LectorQrAndroid
import com.example.ars.notificaciones.EXTRA_TO_SCREEN
import com.example.ars.notificaciones.ProgramadorNotificaciones
import kotlinx.serialization.json.Json
import com.example.ars.core.storage.inicializarAlmacenamientoLocal

class MainActivity : ComponentActivity() {
    private var toScreen by mutableStateOf<Route?>(null)
    private val lectorQr by lazy { LectorQrAndroid(this) }

    private val solicitarPermiso = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            ProgramadorNotificaciones.programarRecordatorioDiario(applicationContext)
        } else {
            Toast.makeText(this, R.string.recordatorio_sin_permiso, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        //Inicializamos lo que tenemos guardado
        inicializarAlmacenamientoLocal(applicationContext)

        toScreen = jsonToRoute(intent) // si la app estaba cerrada, el destino llega por aquí
        ProgramadorNotificaciones.cancelarAvisoAnterior(applicationContext)
        val estadoRecordatorio = ProgramadorNotificaciones.observarRecordatorioDiario(applicationContext)
        setContent {
            App(
                toScreen = toScreen,
                onDestinoAbierto = {
                    toScreen = null
                    // quitamos la ruta del aviso para que no se vuelva a abrir
                    intent?.removeExtra(EXTRA_TO_SCREEN)
                },
                onLeerQr = { leido, cancelado, error ->
                    lectorQr.leer(leido, cancelado, error)
                },
                estadoRecordatorio = estadoRecordatorio,
                onRecordatorioCambiado = ::cambiarRecordatorio,
                onIdiomaCambiado = { idioma ->
                    val gestor = getSystemService(LocaleManager::class.java)
                    val idiomas = LocaleList.forLanguageTags(idioma)
                    // solo avisamos a android si el idioma ha cambiado
                    if (gestor.applicationLocales != idiomas) {
                        gestor.applicationLocales = idiomas
                    }
                },
                onModoOscuroCambiado = { oscuro ->
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !oscuro
                        isAppearanceLightNavigationBars = !oscuro
                    }
                }
            )
        }
    }

    private fun cambiarRecordatorio(activar: Boolean) {
        when {
            !activar -> ProgramadorNotificaciones.cancelarRecordatorioDiario(applicationContext)
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED ->
                ProgramadorNotificaciones.programarRecordatorioDiario(applicationContext)
            else -> solicitarPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // si la actividad ya estaba abierta, el nuevo aviso llega aquí
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        toScreen = jsonToRoute(intent)
    }

    private fun jsonToRoute(intent: Intent?): Route? =
        intent?.getStringExtra(EXTRA_TO_SCREEN)?.let { json ->
            runCatching { Json.decodeFromString<Route>(json) }.getOrNull()
        }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
