package com.example.ars.features.escaner.presentation.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ars.shared.generated.resources.*
import com.example.ars.features.museos.presentation.MuseosAction
import com.example.ars.features.museos.presentation.MuseosViewModel
import com.example.ars.features.remezclas.presentation.RemezclasAction
import com.example.ars.features.remezclas.presentation.RemezclasViewModel
import org.jetbrains.compose.resources.stringResource

@Composable
fun DetalleObraScreenRoot(
    obraId: String,
    viewModel: MuseosViewModel,
    remezclasViewModel: RemezclasViewModel,
    criaturaBienvenidaId: String?,
    recompensasIds: List<String>,
    onIniciarSesion: () -> Unit,
    onCerrar: () -> Unit
) {
    val estado by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.onAction(MuseosAction.CargarMuseos) }
    val obra = estado.obras.firstOrNull { it.id == obraId }
    val museo = estado.museos.firstOrNull { it.id == obra?.museoId }

    when {
        estado.cargando -> CircularProgressIndicator(modifier = Modifier.padding(24.dp))
        estado.error != null || obra == null || museo == null -> Column(modifier = Modifier.padding(20.dp)) {
            Text(stringResource(Res.string.obra_error))
            TextButton(onClick = { viewModel.onAction(MuseosAction.CargarMuseos) }) {
                Text(stringResource(Res.string.museo_reintentar))
            }
            TextButton(onClick = onCerrar) { Text(stringResource(Res.string.museo_cerrar)) }
        }
        // también comprobamos el acceso si se llega directamente a la ficha
        obra.id !in estado.progreso.obrasEscaneadas || museo.id !in estado.progreso.museosVisitados -> Column(modifier = Modifier.padding(20.dp)) {
            Text(stringResource(Res.string.obra_escanear))
            TextButton(onClick = onCerrar) { Text(stringResource(Res.string.museo_cerrar)) }
        }
        else -> {
            val remezclas by remezclasViewModel.state.collectAsStateWithLifecycle()
            LaunchedEffect(remezclasViewModel) {
                remezclasViewModel.onAction(RemezclasAction.RecargarGuardadas)
            }
            DetalleObraScreen(
                obra = obra,
                museo = museo.nombre,
                bienvenida = estado.criaturas.firstOrNull { it.id == criaturaBienvenidaId }?.nombre,
                recompensas = estado.criaturas.filter { it.id in recompensasIds }.map { it.nombre },
                onCerrar = onCerrar,
                estadoRemezclas = remezclas,
                onAccionRemezclas = { accion ->
                    if (accion == RemezclasAction.IniciarSesion) onIniciarSesion()
                    else remezclasViewModel.onAction(accion)
                }
            )
        }
    }
}
