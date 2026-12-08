package com.example.ars.features.colecciones.domain.usecase

import com.example.ars.features.colecciones.domain.repository.FavoritosRepository
import kotlinx.coroutines.CancellationException

// Si la criatura ya era favorita la quita; si no, la añade al principio.
class AlternarFavoritaUseCase(
    private val repository: FavoritosRepository
) {
    suspend operator fun invoke(criaturaId: String): Result<List<String>> {
        return try {
            val favoritas = repository.actualizarFavoritas { actuales ->
                if (criaturaId in actuales) {
                    actuales - criaturaId
                } else {
                    listOf(criaturaId) + actuales
                }
            }
            Result.success(favoritas)
        } catch (cancelacion: CancellationException) {
            throw cancelacion
        } catch (error: Exception) {
            Result.failure(error)
        }
    }
}
