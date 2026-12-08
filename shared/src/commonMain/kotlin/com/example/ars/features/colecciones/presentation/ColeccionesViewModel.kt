package com.example.ars.features.colecciones.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ars.features.colecciones.domain.usecase.AlternarFavoritaUseCase
import com.example.ars.features.colecciones.domain.usecase.ObtenerFavoritasUseCase
import com.example.ars.features.home.domain.usecase.ObtenerCriaturasUseCase
import com.example.ars.features.home.domain.usecase.ObtenerProgresoUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ColeccionesViewModel(
    private val obtenerCriaturasUseCase: ObtenerCriaturasUseCase,
    private val obtenerProgresoUseCase: ObtenerProgresoUseCase,
    private val obtenerFavoritasUseCase: ObtenerFavoritasUseCase,
    private val alternarFavoritaUseCase: AlternarFavoritaUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(ColeccionesUiState())
    val state = _state.asStateFlow()

    private var carga: Job? = null

    fun onAction(action: ColeccionesAction) {
        when (action) {
            ColeccionesAction.CargarContenido -> cargarContenido()
            ColeccionesAction.Reintentar -> cargarContenido()
            is ColeccionesAction.AlternarFavorita -> alternarFavorita(action.criaturaId)
        }
    }

    private fun cargarContenido() {
        if (carga?.isActive == true) return

        _state.update {
            it.copy(
                cargando = true,
                error = false
            )
        }

        carga = viewModelScope.launch {
            try {
                coroutineScope {
                    val cargaCriaturas = async {
                        obtenerCriaturasUseCase()
                    }

                    val cargaProgreso = async {
                        obtenerProgresoUseCase()
                    }

                    val cargaFavoritas = async {
                        obtenerFavoritasUseCase()
                    }

                    val criaturas = cargaCriaturas.await().getOrThrow()
                    val progreso = cargaProgreso.await().getOrThrow()
                    // si fallan las favoritas la colección se sigue viendo, sin estrellas marcadas
                    val favoritas = cargaFavoritas.await().getOrDefault(emptyList())

                    _state.update {
                        it.copy(
                            criaturas = criaturas,
                            progreso = progreso,
                            favoritas = favoritas
                        )
                    }
                }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                _state.update {
                    it.copy(
                        error = true
                    )
                }
            } finally {
                _state.update {
                    it.copy(cargando = false)
                }
            }
        }
    }

    private fun alternarFavorita(criaturaId: String) {
        // la estrella solo aparece en criaturas descubiertas, pero lo comprobamos también aquí
        if (criaturaId !in _state.value.progreso.criaturasDescubiertas) return

        viewModelScope.launch {
            alternarFavoritaUseCase(criaturaId).onSuccess { favoritas ->
                _state.update {
                    it.copy(favoritas = favoritas)
                }
            }
        }
    }
}
