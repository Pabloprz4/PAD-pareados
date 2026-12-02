package com.example.ars.features.remezclas

import androidx.lifecycle.ViewModelStore
import com.example.ars.features.remezclas.domain.model.FalloRemezcla
import com.example.ars.features.remezclas.domain.model.ImagenRemezcla
import com.example.ars.features.remezclas.domain.model.Remezcla
import com.example.ars.features.remezclas.domain.model.RemezclasError
import com.example.ars.features.remezclas.domain.repository.GeneradorRemezclas
import com.example.ars.features.remezclas.domain.repository.RemezclasRepository
import com.example.ars.features.remezclas.domain.usecase.DescargarRemezclaUseCase
import com.example.ars.features.remezclas.domain.usecase.GenerarRemezclaUseCase
import com.example.ars.features.remezclas.domain.usecase.GuardarRemezclaUseCase
import com.example.ars.features.remezclas.domain.usecase.ListarRemezclasUseCase
import com.example.ars.features.remezclas.presentation.RemezclasAction
import com.example.ars.features.remezclas.presentation.RemezclasViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

class RemezclasViewModelTest {
    @Test
    fun reintentaGuardarLaMismaRemezclaSinVolverAGenerar() = runBlocking {
        withTimeout(5_000) {
            withContext(Dispatchers.Main) {
                val usuarioId = "usuario_1"
                val obraId = "obra_001"
                val instruccion = "  Añade una niña con un chándal amarillo.  "
                val imagen = ImagenRemezcla(byteArrayOf(1, 2, 3), "image/png")
                val generacion = CompletableDeferred<ImagenRemezcla>()
                val peticiones = mutableListOf<String>()
                val intentos = mutableListOf<Pair<Remezcla, ImagenRemezcla>>()
                val generador = object : GeneradorRemezclas {
                    override suspend fun generar(usuarioId: String, obraId: String, instruccion: String): ImagenRemezcla {
                        peticiones += instruccion
                        return generacion.await()
                    }
                }
                val repository = object : RemezclasRepository {
                    override suspend fun listar(usuarioId: String, obraId: String): List<Remezcla> = emptyList()

                    override suspend fun descargar(usuarioId: String, remezcla: Remezcla) = imagen

                    override suspend fun guardar(
                        usuarioId: String,
                        id: String,
                        obraId: String,
                        instruccion: String,
                        imagen: ImagenRemezcla
                    ): Remezcla {
                        val remezcla = Remezcla(
                            id = id,
                            obraId = obraId,
                            instruccion = instruccion,
                            creadaEn = "2026-12-02T12:00:00Z",
                            rutaImagen = "$usuarioId/$id.png",
                            tipoImagen = imagen.tipo
                        )
                        intentos += remezcla to imagen
                        if (intentos.size == 1) throw FalloRemezcla(RemezclasError.GUARDADO_NO_DISPONIBLE)
                        return remezcla
                    }
                }
                val vm = RemezclasViewModel(
                    obraId = obraId,
                    usuarioId = usuarioId,
                    generarRemezcla = GenerarRemezclaUseCase(generador),
                    guardarRemezcla = GuardarRemezclaUseCase(repository),
                    listarRemezclas = ListarRemezclasUseCase(repository),
                    descargarRemezcla = DescargarRemezclaUseCase(repository)
                )
                val store = ViewModelStore().apply { put("remezclas", vm) }
                try {
                    vm.onAction(RemezclasAction.CambiarInstruccion(instruccion))
                    vm.onAction(RemezclasAction.Generar)
                    vm.onAction(RemezclasAction.Generar)
                    assertTrue(vm.state.value.generando)
                    assertEquals(listOf(instruccion), peticiones)
                    generacion.complete(imagen)
                    assertSame(imagen.bytes, vm.state.first { it.resultado != null }.resultado)

                    vm.onAction(RemezclasAction.Guardar)
                    val fallo = vm.state.first { it.error == RemezclasError.GUARDADO_NO_DISPONIBLE }
                    assertSame(imagen.bytes, fallo.resultado)
                    assertTrue(fallo.guardadas.isEmpty())

                    vm.onAction(RemezclasAction.Guardar)
                    val guardado = vm.state.first { it.guardadaConfirmada }
                    assertEquals(2, intentos.size)
                    assertEquals(intentos[0].first.id, intentos[1].first.id)
                    assertTrue(intentos.all { (remezcla, archivo) ->
                        remezcla.instruccion == instruccion && remezcla.obraId == obraId && archivo === imagen
                    })
                    assertEquals(listOf(intentos[1].first), guardado.guardadas)
                    assertSame(imagen.bytes, guardado.imagenesGuardadas[guardado.guardadas.single().id])
                    assertNull(guardado.resultado)
                    assertEquals(listOf(instruccion), peticiones)
                } finally {
                    store.clear()
                }
            }
        }
    }
}
