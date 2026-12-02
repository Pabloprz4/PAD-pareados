package com.example.ars.features.remezclas.presentation

sealed interface RemezclasAction {
    data object AlternarPanel : RemezclasAction
    data class CambiarInstruccion(val texto: String) : RemezclasAction
    data object Generar : RemezclasAction
    data object Guardar : RemezclasAction
    data object Descartar : RemezclasAction
    data object IniciarSesion : RemezclasAction
    data class VerGuardada(val id: String) : RemezclasAction
    data object CerrarGuardada : RemezclasAction
    data class CargarMiniatura(val id: String) : RemezclasAction
    data object RecargarGuardadas : RemezclasAction
}
