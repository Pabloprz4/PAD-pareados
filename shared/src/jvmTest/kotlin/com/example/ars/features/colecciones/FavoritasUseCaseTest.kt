package com.example.ars.features.colecciones

import com.example.ars.features.colecciones.domain.repository.FavoritosRepository
import com.example.ars.features.colecciones.domain.usecase.AlternarFavoritaUseCase
import com.example.ars.features.colecciones.domain.usecase.ObtenerFavoritasUseCase
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private class FavoritosEnMemoria(var favoritas: List<String> = emptyList()) : FavoritosRepository {
    var falla = false

    override suspend fun obtenerFavoritas(): List<String> {
        check(!falla) { "Fallo al leer" }
        return favoritas
    }

    override suspend fun actualizarFavoritas(cambio: (List<String>) -> List<String>): List<String> {
        check(!falla) { "Fallo al guardar" }
        favoritas = cambio(favoritas)
        return favoritas
    }
}

class FavoritasUseCaseTest {

    @Test
    fun marcarUnaCriaturaLaPoneLaPrimeraDeFavoritas() = runBlocking {
        val repositorio = FavoritosEnMemoria(listOf("criatura_001"))

        val resultado = AlternarFavoritaUseCase(repositorio)("criatura_002")

        assertEquals(listOf("criatura_002", "criatura_001"), resultado.getOrThrow())
        assertEquals(listOf("criatura_002", "criatura_001"), repositorio.favoritas)
    }

    @Test
    fun volverAPulsarLaEstrellaQuitaLaFavorita() = runBlocking {
        val repositorio = FavoritosEnMemoria(listOf("criatura_002", "criatura_001"))

        AlternarFavoritaUseCase(repositorio)("criatura_002")

        assertEquals(listOf("criatura_001"), repositorio.favoritas)
    }

    @Test
    fun unErrorAlGuardarSeDevuelveComoFallo() = runBlocking {
        val repositorio = FavoritosEnMemoria().apply { falla = true }

        assertTrue(AlternarFavoritaUseCase(repositorio)("criatura_001").isFailure)
        assertTrue(ObtenerFavoritasUseCase(repositorio)().isFailure)
    }
}
