package com.example.ars.features.remezclas.presentation

import com.example.ars.features.remezclas.domain.model.Remezcla
import com.example.ars.features.remezclas.domain.model.RemezclasError

data class RemezclasState(
    val panelAbierto: Boolean = false,
    val requiereSesion: Boolean = true,
    val instruccion: String = "",
    val generando: Boolean = false,
    val guardando: Boolean = false,
    val guardadaConfirmada: Boolean = false,
    val resultado: ByteArray? = null,
    val error: RemezclasError? = null,
    val cargandoGuardadas: Boolean = false,
    val guardadas: List<Remezcla> = emptyList(),
    val imagenesGuardadas: Map<String, ByteArray> = emptyMap(),
    val seleccionada: String? = null,
    val errorGuardadas: Boolean = false,
    val erroresImagen: Set<String> = emptySet()
)
