package com.example.ars.features.colecciones.domain.repository

// Criaturas que el usuario ha marcado con la estrella
interface FavoritosRepository {

    suspend fun obtenerFavoritas(): List<String>

    // lee, aplica el cambio y guarda de una vez para que dos toques seguidos no se pisen
    suspend fun actualizarFavoritas(
        cambio: (List<String>) -> List<String>
    ): List<String>
}
