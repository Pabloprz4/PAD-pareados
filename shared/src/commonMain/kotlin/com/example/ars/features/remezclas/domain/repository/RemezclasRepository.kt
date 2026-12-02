package com.example.ars.features.remezclas.domain.repository

import com.example.ars.features.remezclas.domain.model.ImagenRemezcla
import com.example.ars.features.remezclas.domain.model.Remezcla

interface RemezclasRepository {
    suspend fun listar(usuarioId: String, obraId: String): List<Remezcla>
    suspend fun guardar(
        usuarioId: String,
        id: String,
        obraId: String,
        instruccion: String,
        imagen: ImagenRemezcla
    ): Remezcla
    suspend fun descargar(usuarioId: String, remezcla: Remezcla): ImagenRemezcla
}
