package com.example.ars.features.remezclas.domain.repository

import com.example.ars.features.remezclas.domain.model.ImagenRemezcla

interface GeneradorRemezclas {
    suspend fun generar(usuarioId: String, obraId: String, instruccion: String): ImagenRemezcla
}
