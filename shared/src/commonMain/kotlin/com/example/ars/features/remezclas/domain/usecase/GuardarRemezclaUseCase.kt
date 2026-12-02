package com.example.ars.features.remezclas.domain.usecase

import com.example.ars.features.remezclas.domain.model.ImagenRemezcla
import com.example.ars.features.remezclas.domain.repository.RemezclasRepository

class GuardarRemezclaUseCase(private val repository: RemezclasRepository) {
    suspend operator fun invoke(
        usuarioId: String,
        id: String,
        obraId: String,
        instruccion: String,
        imagen: ImagenRemezcla
    ) = repository.guardar(usuarioId, id, obraId, instruccion, imagen)
}
