package com.example.ars.features.colecciones.domain.usecase

import com.example.ars.features.colecciones.domain.repository.FavoritosRepository
import kotlinx.coroutines.CancellationException

class ObtenerFavoritasUseCase(
    private val repository: FavoritosRepository
) {
    suspend operator fun invoke(): Result<List<String>> {
        return try {
            Result.success(repository.obtenerFavoritas())
        } catch (cancelacion: CancellationException) {
            throw cancelacion
        } catch (error: Exception) {
            Result.failure(error)
        }
    }
}
