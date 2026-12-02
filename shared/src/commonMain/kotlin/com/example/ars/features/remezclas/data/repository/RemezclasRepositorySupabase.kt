package com.example.ars.features.remezclas.data.repository

import com.example.ars.features.remezclas.domain.model.FalloRemezcla
import com.example.ars.features.remezclas.domain.model.ImagenRemezcla
import com.example.ars.features.remezclas.domain.model.Remezcla
import com.example.ars.features.remezclas.domain.model.RemezclasError
import com.example.ars.features.remezclas.domain.repository.RemezclasRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.ktor.client.call.body
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private const val TABLA_REMEZCLAS = "usuario_remezcla"
private const val BUCKET_REMEZCLAS = "ars-remezclas"

class RemezclasRepositorySupabase(
    private val cliente: SupabaseClient
) : RemezclasRepository {

    override suspend fun listar(usuarioId: String, obraId: String): List<Remezcla> {
        tokenDe(usuarioId)
        val filas = cliente.from(TABLA_REMEZCLAS).select {
            filter {
                eq("usuario_id", usuarioId)
                eq("obra_id", obraId)
            }
            order("creada_en", Order.DESCENDING)
        }.decodeList<FilaRemezcla>()
        tokenDe(usuarioId)
        return filas.map { it.aDominio() }
    }

    override suspend fun guardar(
        usuarioId: String,
        id: String,
        obraId: String,
        instruccion: String,
        imagen: ImagenRemezcla
    ): Remezcla {
        tokenDe(usuarioId)
        val datos = buildJsonObject {
            put("usuario_id", usuarioId)
            put("id", id)
            put("obra_id", obraId)
            put("instruccion", instruccion)
            put("tipo_imagen", imagen.tipo)
        }
        // El reintento conserva el mismo ID aunque se haya perdido la respuesta de Supabase.
        try {
            cliente.from(TABLA_REMEZCLAS).insert(datos)
        } catch (error: PostgrestRestException) {
            if (error.code != "23505") throw error
        }

        val token = tokenDe(usuarioId)
        val subida = cliente.httpClient.request(
            "${cliente.supabaseHttpUrl}/storage/v1/object/$BUCKET_REMEZCLAS/$usuarioId/$id"
        ) {
            method = HttpMethod.Post
            bearerAuth(token)
            contentType(ContentType.parse(imagen.tipo))
            setBody(imagen.bytes)
        }

        tokenDe(usuarioId)
        val guardada = cliente.from(TABLA_REMEZCLAS).select {
            filter {
                eq("usuario_id", usuarioId)
                eq("id", id)
            }
        }.decodeList<FilaRemezcla>().singleOrNull()
        tokenDe(usuarioId)

        // Si el archivo ya existía, la fila visible también confirma el guardado.
        if (guardada != null && guardada.obraId == obraId &&
            guardada.instruccion == instruccion && guardada.tipoImagen == imagen.tipo
        ) {
            return guardada.aDominio()
        }
        if (subida.status.value in listOf(401, 403)) {
            throw FalloRemezcla(RemezclasError.SESION_REQUERIDA)
        }
        throw FalloRemezcla(RemezclasError.GUARDADO_NO_DISPONIBLE)
    }

    override suspend fun descargar(usuarioId: String, remezcla: Remezcla): ImagenRemezcla {
        val token = tokenDe(usuarioId)
        check(remezcla.rutaImagen == "$usuarioId/${remezcla.id}")
        val respuesta = cliente.httpClient.request(
            "${cliente.supabaseHttpUrl}/storage/v1/object/authenticated/$BUCKET_REMEZCLAS/${remezcla.rutaImagen}"
        ) {
            method = HttpMethod.Get
            bearerAuth(token)
        }
        check(respuesta.status.isSuccess()) { "No se pudo descargar la remezcla." }
        val bytes = respuesta.body<ByteArray>()
        tokenDe(usuarioId)
        return ImagenRemezcla(bytes, remezcla.tipoImagen)
    }

    private fun tokenDe(usuarioId: String): String {
        val sesion = cliente.auth.currentSessionOrNull()
        val usuario = sesion?.user
        if (sesion == null || usuario?.id != usuarioId || usuario.isAnonymous == true) {
            throw FalloRemezcla(RemezclasError.SESION_REQUERIDA)
        }
        return sesion.accessToken
    }
}

@Serializable
private data class FilaRemezcla(
    val id: String,
    @SerialName("obra_id") val obraId: String,
    val instruccion: String,
    @SerialName("creada_en") val creadaEn: String,
    @SerialName("ruta_imagen") val rutaImagen: String,
    @SerialName("tipo_imagen") val tipoImagen: String
) {
    fun aDominio() = Remezcla(id, obraId, instruccion, creadaEn, rutaImagen, tipoImagen)
}
