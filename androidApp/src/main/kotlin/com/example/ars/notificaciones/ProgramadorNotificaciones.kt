package com.example.ars.notificaciones

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.ars.Route
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

object ProgramadorNotificaciones {
    private const val RECORDATORIO_DIARIO = "recordatorio_diario"

    fun observarRecordatorioDiario(context: Context) =
        WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow(RECORDATORIO_DIARIO)
            .map { trabajos -> trabajos.any { !it.state.isFinished } }
            .distinctUntilChanged()

    fun programarRecordatorioDiario(context: Context) {
        val datos = Data.Builder()
            .putString("route", Json.encodeToString<Route>(Route.Home))
            .build()

        // Esperamos al primer día y conservamos la programación si ya estaba activa.
        val trabajo = PeriodicWorkRequestBuilder<NotificacionWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(1, TimeUnit.DAYS)
            .setInputData(datos)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            RECORDATORIO_DIARIO,
            ExistingPeriodicWorkPolicy.KEEP,
            trabajo
        )
    }

    fun cancelarRecordatorioDiario(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(RECORDATORIO_DIARIO)
    }

    fun cancelarAvisoAnterior(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork("recordatorio_vuelta")
    }
}
