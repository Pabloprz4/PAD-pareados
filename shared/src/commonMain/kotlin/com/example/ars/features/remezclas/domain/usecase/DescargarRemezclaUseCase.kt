package com.example.ars.features.remezclas.domain.usecase

import com.example.ars.features.remezclas.domain.model.Remezcla
import com.example.ars.features.remezclas.domain.repository.RemezclasRepository

class DescargarRemezclaUseCase(private val repository: RemezclasRepository) {
    suspend operator fun invoke(usuarioId: String, remezcla: Remezcla) =
        repository.descargar(usuarioId, remezcla)
}
