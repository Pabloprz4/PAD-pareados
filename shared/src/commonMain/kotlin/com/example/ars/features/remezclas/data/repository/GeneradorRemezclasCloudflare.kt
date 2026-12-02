package com.example.ars.features.remezclas.data.repository

import com.example.ars.features.remezclas.domain.model.FalloRemezcla
import com.example.ars.features.remezclas.domain.model.ImagenRemezcla
import com.example.ars.features.remezclas.domain.model.RemezclasError
import com.example.ars.features.remezclas.domain.repository.GeneradorRemezclas
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.timeout
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val URL_REMEZCLAS = "https://ars-remezclas.pcpowerstation.workers.dev/remezclas"

class GeneradorRemezclasCloudflare(
    private val cliente: SupabaseClient,
    private val http: HttpClient
) : GeneradorRemezclas {

    override suspend fun generar(
        usuarioId: String,
        obraId: String,
        instruccion: String
    ): ImagenRemezcla {
        // Usamos la sesión de Ars para que el Worker identifique la cuenta.
        val sesion = cliente.auth.currentSessionOrNull()
        val usuario = sesion?.user
        if (sesion == null || usuario == null || usuario.id != usuarioId || usuario.isAnonymous == true) {
            throw FalloRemezcla(RemezclasError.SESION_REQUERIDA)
        }

        val respuesta = http.post(URL_REMEZCLAS) {
            bearerAuth(sesion.accessToken)
            contentType(ContentType.Application.Json)
            timeout { requestTimeoutMillis = 90_000 }
            setBody(Json.encodeToString(SolicitudRemezcla(obraId, instruccion)))
        }

        when (respuesta.status.value) {
            200 -> Unit
            400 -> throw FalloRemezcla(RemezclasError.INSTRUCCION_INVALIDA)
            401, 403 -> throw FalloRemezcla(RemezclasError.SESION_REQUERIDA)
            429 -> throw FalloRemezcla(RemezclasError.LIMITE_ALCANZADO)
            else -> throw FalloRemezcla(RemezclasError.GENERACION_NO_DISPONIBLE)
        }

        val tipo = respuesta.contentType()?.withoutParameters()?.toString()
        if (tipo == null || tipo !in setOf("image/jpeg", "image/png", "image/webp")) {
            throw FalloRemezcla(RemezclasError.GENERACION_NO_DISPONIBLE)
        }
        val bytes = respuesta.body<ByteArray>()
        if (bytes.isEmpty()) throw FalloRemezcla(RemezclasError.GENERACION_NO_DISPONIBLE)
        return ImagenRemezcla(bytes, tipo)
    }
}

@Serializable
private data class SolicitudRemezcla(val obraId: String, val instruccion: String)
