package com.example.ars.features.remezclas.domain.usecase

import com.example.ars.features.remezclas.domain.repository.RemezclasRepository

class ListarRemezclasUseCase(private val repository: RemezclasRepository) {
    suspend operator fun invoke(usuarioId: String, obraId: String) =
        repository.listar(usuarioId, obraId)
}
