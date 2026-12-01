
package com.example.ars.features.museos.presentation

import com.example.ars.features.museos.domain.model.Museo
import com.example.ars.features.escaner.domain.model.Obra
import com.example.ars.features.home.domain.model.Criatura
import com.example.ars.features.home.domain.model.ProgresoUsuario

data class MuseosUiState(
    val museos: List<Museo> = emptyList(),
    val obras: List<Obra> = emptyList(),
    val progreso: ProgresoUsuario = ProgresoUsuario(),
    val criaturas: List<Criatura> = emptyList(),
    val cargando: Boolean = true,
    val error: String? = null
) {
    val museosNacionales: List<Museo>
        get() = museos.filter { it.pais == "España" }

    val museosInternacionales: List<Museo>
        get() = museos.filter { it.pais != "España" }

    val obrasDescubiertas: Int
        get() = museos.sumOf { it.obrasDescubiertas }

    val obrasTotales: Int
        get() = museos.sumOf { it.obrasTotales }

    val progresoGlobal: Float
        get() = if (obrasTotales > 0) {
            obrasDescubiertas.toFloat() / obrasTotales
        } else {
            0f
        }

    // buscamos las fichas a partir de los ids guardados en la partida
    val obrasConseguidas: List<Obra>
        get() = progreso.obrasEscaneadas.mapNotNull { obraId ->
            obras.firstOrNull { obra ->
                obra.id == obraId
            }
        }
}
