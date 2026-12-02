package com.example.ars.features.remezclas.domain.usecase

import com.example.ars.features.remezclas.domain.model.FalloRemezcla
import com.example.ars.features.remezclas.domain.model.ImagenRemezcla
import com.example.ars.features.remezclas.domain.model.RemezclasError
import com.example.ars.features.remezclas.domain.repository.GeneradorRemezclas

const val LIMITE_INSTRUCCION = 300

class GenerarRemezclaUseCase(private val generador: GeneradorRemezclas) {
    suspend operator fun invoke(
        usuarioId: String,
        obraId: String,
        instruccion: String
    ): ImagenRemezcla {
        if (instruccion.isBlank() || instruccion.length > LIMITE_INSTRUCCION) {
            throw FalloRemezcla(RemezclasError.INSTRUCCION_INVALIDA)
        }
        return generador.generar(usuarioId, obraId, instruccion)
    }
}
