package com.example.ars.notificaciones

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.ars.Route
import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json

object ProgramadorNotificaciones {
    private const val RECORDATORIO = "recordatorio_vuelta"

    fun cancelarRecordatorio(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(RECORDATORIO)
    }

    fun programarNotificacion(
        context: Context,
        titulo: String,
        mensaje: String,
        demoraSegundos: Long,
        destino: Route = Route.Home
    ) {
        // guardamos la ruta como .json, el worker la recibirá luego
        val datos = Data.Builder()
            .putString("title", titulo)
            .putString("message", mensaje)
            .putString("route", Json.encodeToString<Route>(destino))
            .build()
        // la espera es mínima, android puede lanzar el trabajo más tarde
        val trabajo = OneTimeWorkRequestBuilder<NotificacionWorker>()
            .setInitialDelay(demoraSegundos, TimeUnit.SECONDS)
            .setInputData(datos)
            .build()

        // si ya había un aviso pendiente, lo sustituimos por este
        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(RECORDATORIO, ExistingWorkPolicy.REPLACE, trabajo)
    }
}
