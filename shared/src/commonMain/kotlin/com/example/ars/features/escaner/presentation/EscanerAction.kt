package com.example.ars.features.escaner.presentation

sealed interface EscanerAction {
    data object LeerQr : EscanerAction
    data class QrLeido(val contenido: String?) : EscanerAction
    data object LecturaCancelada : EscanerAction
    data object LecturaFallida : EscanerAction
    data object MuseoAbierto : EscanerAction
    data object ObraAbierta : EscanerAction
    data object AvisoCerrado : EscanerAction

    // CÓDIGO DE PRUEBA DE POP-UPS
//    data class SimularQr(val contenido: String) : EscanerAction
}
