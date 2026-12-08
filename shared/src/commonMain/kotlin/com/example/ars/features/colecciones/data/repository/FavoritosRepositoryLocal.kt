package com.example.ars.features.colecciones.data.repository

import com.example.ars.core.storage.guardarTextoLocal
import com.example.ars.core.storage.leerTextoLocal
import com.example.ars.features.colecciones.domain.repository.FavoritosRepository
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

// Guarda las favoritas en el dispositivo como una lista JSON de ids.
// Cada cuenta (o el modo invitado) tiene su propia lista.
class FavoritosRepositoryLocal(
    usuarioId: String?
) : FavoritosRepository {

    private val clave = "ars_favoritas_${usuarioId ?: "invitado"}"
    private val mutex = Mutex()
    private val formato = ListSerializer(String.serializer())

    override suspend fun obtenerFavoritas(): List<String> {
        val contenido = leerTextoLocal(clave) ?: return emptyList()

        // si el texto guardado está estropeado empezamos con la lista vacía
        return runCatching {
            Json.decodeFromString(formato, contenido)
        }.getOrDefault(emptyList())
    }

    override suspend fun actualizarFavoritas(
        cambio: (List<String>) -> List<String>
    ): List<String> = mutex.withLock {
        val anteriores = obtenerFavoritas()
        val nuevas = cambio(anteriores)

        if (nuevas != anteriores) {
            guardarTextoLocal(clave, Json.encodeToString(formato, nuevas))
        }

        nuevas
    }
}
