package com.example.ars.features.museos.presentation.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ars.shared.generated.resources.*
import com.example.ars.features.museos.domain.model.Museo
import com.example.ars.features.museos.presentation.MuseosAction
import com.example.ars.features.museos.presentation.MuseosUiState
import com.example.ars.features.museos.presentation.MuseosViewModel
import org.jetbrains.compose.resources.stringResource

@Composable
fun MuseosScreenRoot(
    viewModel: MuseosViewModel,
    onVerObras: () -> Unit,
    permitirDosPaneles: Boolean,
    onObraClick: (String) -> Unit,
    onMuseoClick: (Museo) -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var museoSeleccionadoId by rememberSaveable { mutableStateOf<String?>(null) }

    val recargar = { viewModel.onAction(MuseosAction.CargarMuseos) }

    LaunchedEffect(viewModel) {
        recargar()
    }

    when {
        state.cargando -> {
            CircularProgressIndicator()
        }

        state.error != null -> {
            Column {
                Text(
                    text = stringResource(
                        Res.string.museo_error
                    )
                )

                TextButton(
                    onClick = recargar
                ) {
                    Text(
                        text = stringResource(
                            Res.string.museo_reintentar
                        )
                    )
                }
            }
        }

        else -> {
            MuseosListaDetalle(
                estado = state,
                museoSeleccionadoId = museoSeleccionadoId,
                onSeleccionarMuseo = { museoSeleccionadoId = it },
                permitirDosPaneles = permitirDosPaneles,
                onVerObras = onVerObras,
                onMuseoClick = onMuseoClick,
                onObraClick = onObraClick,
                onReintentar = recargar
            )
        }
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
private fun MuseosListaDetalle(
    estado: MuseosUiState,
    museoSeleccionadoId: String?,
    onSeleccionarMuseo: (String?) -> Unit,
    permitirDosPaneles: Boolean,
    onVerObras: () -> Unit,
    onMuseoClick: (Museo) -> Unit,
    onObraClick: (String) -> Unit,
    onReintentar: () -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // medimos el espacio que queda después de la barra lateral
        val dosPaneles = permitirDosPaneles && maxWidth >= 640.dp
        val lista: @Composable () -> Unit = {
            MuseosScreen(
                museos = estado.museos,
                museosVisitados = estado.progreso.museosVisitados,
                onVerObras = onVerObras,
                listaVertical = dosPaneles,
                onMuseoClick = { museo ->
                    onSeleccionarMuseo(museo.id)
                    if (!dosPaneles) onMuseoClick(museo)
                }
            )
        }

        if (dosPaneles) {
            val navigator = rememberListDetailPaneScaffoldNavigator(
                scaffoldDirective = PaneScaffoldDirective.Default.copy(
                    maxHorizontalPartitions = 2,
                    horizontalPartitionSpacerSize = 12.dp
                )
            )
            ListDetailPaneScaffold(
                directive = navigator.scaffoldDirective,
                value = navigator.scaffoldValue,
                listPane = { AnimatedPane(Modifier.preferredWidth(260.dp)) { lista() } },
                detailPane = {
                    AnimatedPane {
                        val museoId = museoSeleccionadoId
                        if (museoId == null) {
                            Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(Res.string.museo_elegir_detalle),
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            key(museoId) {
                                ContenidoDetalleMuseo(
                                    museoId = museoId,
                                    estado = estado,
                                    onVolver = { onSeleccionarMuseo(null) },
                                    onObraClick = onObraClick,
                                    onReintentar = onReintentar
                                )
                            }
                        }
                    }
                }
            )
        } else {
            lista()
        }
    }
}
