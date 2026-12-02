package com.example.ars.features.remezclas.domain.model

data class Remezcla(
    val id: String,
    val obraId: String,
    val instruccion: String,
    val creadaEn: String,
    val rutaImagen: String,
    val tipoImagen: String
)

class ImagenRemezcla(val bytes: ByteArray, val tipo: String)

enum class RemezclasError {
    SESION_REQUERIDA,
    INSTRUCCION_INVALIDA,
    LIMITE_ALCANZADO,
    GENERACION_NO_DISPONIBLE,
    GUARDADO_NO_DISPONIBLE
}

class FalloRemezcla(val motivo: RemezclasError) : Exception()
