package com.example.ars.features.remezclas.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ars.features.remezclas.domain.model.FalloRemezcla
import com.example.ars.features.remezclas.domain.model.ImagenRemezcla
import com.example.ars.features.remezclas.domain.model.Remezcla
import com.example.ars.features.remezclas.domain.model.RemezclasError
import com.example.ars.features.remezclas.domain.usecase.DescargarRemezclaUseCase
import com.example.ars.features.remezclas.domain.usecase.GenerarRemezclaUseCase
import com.example.ars.features.remezclas.domain.usecase.GuardarRemezclaUseCase
import com.example.ars.features.remezclas.domain.usecase.LIMITE_INSTRUCCION
import com.example.ars.features.remezclas.domain.usecase.ListarRemezclasUseCase
import kotlin.uuid.Uuid
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RemezclasViewModel(
    private val obraId: String,
    private val usuarioId: String?,
    private val generarRemezcla: GenerarRemezclaUseCase,
    private val guardarRemezcla: GuardarRemezclaUseCase,
    private val listarRemezclas: ListarRemezclasUseCase,
    private val descargarRemezcla: DescargarRemezclaUseCase
) : ViewModel() {
    private val _state = MutableStateFlow(RemezclasState(requiereSesion = usuarioId == null))
    val state = _state.asStateFlow()

    private var pendiente: RemezclaPendiente? = null
    private val descargasEnCurso = mutableSetOf<String>()

    fun onAction(action: RemezclasAction) {
        when (action) {
            RemezclasAction.AlternarPanel -> _state.update { it.copy(panelAbierto = !it.panelAbierto) }
            is RemezclasAction.CambiarInstruccion -> cambiarInstruccion(action.texto)
            RemezclasAction.Generar -> generar()
            RemezclasAction.Guardar -> guardar()
            RemezclasAction.Descartar -> descartar()
            RemezclasAction.IniciarSesion -> Unit
            is RemezclasAction.VerGuardada -> abrirGuardada(action.id)
            RemezclasAction.CerrarGuardada -> _state.update { it.copy(seleccionada = null) }
            is RemezclasAction.CargarMiniatura -> descargar(action.id)
            RemezclasAction.RecargarGuardadas -> cargarGuardadas()
        }
    }

    private fun cambiarInstruccion(texto: String) {
        if (texto.length <= LIMITE_INSTRUCCION && !_state.value.generando && pendiente == null) {
            _state.update {
                it.copy(instruccion = texto, error = null, guardadaConfirmada = false)
            }
        }
    }

    private fun generar() {
        val usuario = usuarioId ?: return
        val estado = _state.value
        if (estado.generando || estado.guardando || pendiente != null || estado.instruccion.isBlank()) return

        _state.update { it.copy(generando = true, error = null, guardadaConfirmada = false) }
        viewModelScope.launch {
            try {
                val imagen = generarRemezcla(usuario, obraId, estado.instruccion)
                // El resultado conserva su ID aunque haya que reintentar el guardado.
                pendiente = RemezclaPendiente(Uuid.random().toString(), estado.instruccion, imagen)
                _state.update { it.copy(generando = false, resultado = imagen.bytes) }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (error: Exception) {
                val motivo = (error as? FalloRemezcla)?.motivo ?: RemezclasError.GENERACION_NO_DISPONIBLE
                _state.update { it.copy(generando = false, error = motivo) }
            }
        }
    }

    private fun guardar() {
        val usuario = usuarioId ?: return
        val resultado = pendiente ?: return
        if (_state.value.guardando) return

        _state.update { it.copy(guardando = true, error = null) }
        viewModelScope.launch {
            try {
                val guardada = guardarRemezcla(usuario, resultado.id, obraId, resultado.instruccion, resultado.imagen)
                pendiente = null
                _state.update {
                    it.copy(
                        guardando = false,
                        guardadaConfirmada = true,
                        resultado = null,
                        guardadas = listOf(guardada) + it.guardadas.filterNot { anterior -> anterior.id == guardada.id },
                        imagenesGuardadas = it.imagenesGuardadas + (guardada.id to resultado.imagen.bytes)
                    )
                }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (error: Exception) {
                val motivo = (error as? FalloRemezcla)?.motivo ?: RemezclasError.GUARDADO_NO_DISPONIBLE
                _state.update { it.copy(guardando = false, error = motivo) }
            }
        }
    }

    private fun descartar() {
        if (_state.value.guardando) return
        pendiente = null
        _state.update { it.copy(resultado = null, error = null) }
    }

    private fun cargarGuardadas() {
        val usuario = usuarioId ?: return
        if (_state.value.cargandoGuardadas) return

        val idsAntesDeCargar = _state.value.guardadas.map(Remezcla::id).toSet()
        _state.update { it.copy(cargandoGuardadas = true, errorGuardadas = false) }
        viewModelScope.launch {
            try {
                val remotas = listarRemezclas(usuario, obraId)
                _state.update {
                    // Conservamos una imagen guardada mientras se consultaba la lista.
                    val nuevas = it.guardadas.filterNot { guardada -> guardada.id in idsAntesDeCargar }
                    it.copy(
                        cargandoGuardadas = false,
                        guardadas = (nuevas + remotas).distinctBy(Remezcla::id)
                    )
                }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                _state.update { it.copy(cargandoGuardadas = false, errorGuardadas = true) }
            }
        }
    }

    private fun abrirGuardada(id: String) {
        if (_state.value.guardadas.none { it.id == id }) return
        _state.update { it.copy(seleccionada = id) }
        descargar(id)
    }

    private fun descargar(id: String) {
        val usuario = usuarioId ?: return
        val remezcla = _state.value.guardadas.firstOrNull { it.id == id } ?: return
        if (id in _state.value.imagenesGuardadas || !descargasEnCurso.add(id)) return

        _state.update { it.copy(erroresImagen = it.erroresImagen - id) }
        viewModelScope.launch {
            try {
                val imagen = descargarRemezcla(usuario, remezcla)
                _state.update { it.copy(imagenesGuardadas = it.imagenesGuardadas + (id to imagen.bytes)) }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                _state.update { it.copy(erroresImagen = it.erroresImagen + id) }
            } finally {
                descargasEnCurso.remove(id)
            }
        }
    }

    private data class RemezclaPendiente(
        val id: String,
        val instruccion: String,
        val imagen: ImagenRemezcla
    )
}
