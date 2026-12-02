package com.example.ars.features.remezclas.presentation.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ars.shared.generated.resources.*
import com.example.ars.features.remezclas.domain.model.Remezcla
import com.example.ars.features.remezclas.domain.model.RemezclasError
import com.example.ars.features.remezclas.presentation.RemezclasAction
import com.example.ars.features.remezclas.presentation.RemezclasState
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun BotonRemezclas(panelAbierto: Boolean, onClick: () -> Unit) {
    val descripcion = stringResource(
        if (panelAbierto) Res.string.remezcla_cerrar_panel else Res.string.remezcla_abrir_panel
    )
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier.semantics { contentDescription = descripcion },
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Icon(
            painter = painterResource(Res.drawable.nav_sparkles),
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(stringResource(Res.string.remezcla_ia))
    }
}

@Composable
internal fun PanelRemezclas(estado: RemezclasState, onAction: (RemezclasAction) -> Unit) {
    val colores = MaterialTheme.colorScheme
    Card(colors = CardDefaults.cardColors(containerColor = colores.surfaceVariant)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.remezcla_crear), style = MaterialTheme.typography.titleMedium)
            if (estado.requiereSesion) {
                Text(stringResource(Res.string.remezcla_invitado))
                Button(onClick = { onAction(RemezclasAction.IniciarSesion) }) {
                    Text(stringResource(Res.string.cuenta_entrar))
                }
            } else {
                if (estado.resultado == null) {
                    val etiqueta = stringResource(Res.string.remezcla_instruccion)
                    Text(etiqueta, style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = estado.instruccion,
                        onValueChange = { onAction(RemezclasAction.CambiarInstruccion(it)) },
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = etiqueta },
                        placeholder = {
                            Text(
                                stringResource(Res.string.remezcla_ejemplo),
                                color = colores.onSurfaceVariant.copy(alpha = 0.72f)
                            )
                        },
                        enabled = !estado.generando,
                        maxLines = 4
                    )
                    Button(
                        onClick = { onAction(RemezclasAction.Generar) },
                        enabled = !estado.generando && estado.instruccion.isNotBlank()
                    ) {
                        if (estado.generando) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(stringResource(
                            if (estado.generando) Res.string.remezcla_generando else Res.string.remezcla_generar
                        ))
                    }
                } else {
                    ImagenRemezcla(
                        datos = estado.resultado,
                        descripcion = stringResource(Res.string.remezcla_imagen_generada),
                        modifier = Modifier.fillMaxWidth().height(220.dp)
                    )
                    Text(estado.instruccion, style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(onClick = { onAction(RemezclasAction.Guardar) }, enabled = !estado.guardando) {
                            Text(stringResource(
                                if (estado.guardando) Res.string.remezcla_guardando else Res.string.remezcla_guardar
                            ))
                        }
                        TextButton(onClick = { onAction(RemezclasAction.Descartar) }, enabled = !estado.guardando) {
                            Text(stringResource(Res.string.remezcla_descartar))
                        }
                    }
                }
                estado.error?.let { error ->
                    Text(
                        stringResource(when (error) {
                            RemezclasError.SESION_REQUERIDA -> Res.string.remezcla_invitado
                            RemezclasError.INSTRUCCION_INVALIDA -> Res.string.remezcla_error_instruccion
                            RemezclasError.LIMITE_ALCANZADO -> Res.string.remezcla_error_limite
                            RemezclasError.GENERACION_NO_DISPONIBLE -> Res.string.remezcla_error_generar
                            RemezclasError.GUARDADO_NO_DISPONIBLE -> Res.string.remezcla_error_guardar
                        }),
                        color = colores.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
                if (estado.guardadaConfirmada) {
                    Text(
                        stringResource(Res.string.remezcla_guardada),
                        color = colores.primary,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
            }
        }
    }
}

@Composable
internal fun GaleriaRemezclas(estado: RemezclasState, onAction: (RemezclasAction) -> Unit) {
    HorizontalDivider()
    Text(stringResource(Res.string.remezclas_titulo), style = MaterialTheme.typography.titleMedium)
    when {
        estado.cargandoGuardadas -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        estado.errorGuardadas -> {
            Text(stringResource(Res.string.remezclas_error_cargar), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = { onAction(RemezclasAction.RecargarGuardadas) }) {
                Text(stringResource(Res.string.museo_reintentar))
            }
        }
        estado.guardadas.isEmpty() -> Text(
            stringResource(Res.string.remezclas_vacias),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        else -> {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(estado.guardadas, key = { it.id }) { remezcla ->
                    MiniaturaRemezcla(
                        remezcla = remezcla,
                        datos = estado.imagenesGuardadas[remezcla.id],
                        error = remezcla.id in estado.erroresImagen,
                        onAction = onAction
                    )
                }
            }
            estado.guardadas.firstOrNull { it.id == estado.seleccionada }?.let { remezcla ->
                val datos = estado.imagenesGuardadas[remezcla.id]
                if (datos != null) {
                    Card {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ImagenRemezcla(datos, remezcla.instruccion, Modifier.fillMaxWidth().height(240.dp))
                            Text(remezcla.instruccion)
                            TextButton(onClick = { onAction(RemezclasAction.CerrarGuardada) }) {
                                Text(stringResource(Res.string.remezcla_cerrar_guardada))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniaturaRemezcla(
    remezcla: Remezcla,
    datos: ByteArray?,
    error: Boolean,
    onAction: (RemezclasAction) -> Unit
) {
    val tamano = Modifier.size(96.dp)
    // Las imágenes se piden según aparecen sus miniaturas.
    LaunchedEffect(remezcla.id) {
        if (datos == null && !error) onAction(RemezclasAction.CargarMiniatura(remezcla.id))
    }
    when {
        error -> Card(
            onClick = { onAction(RemezclasAction.CargarMiniatura(remezcla.id)) },
            modifier = tamano
        ) {
            Box(Modifier.fillMaxSize().padding(4.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.museo_reintentar), style = MaterialTheme.typography.labelSmall)
            }
        }
        datos == null -> Card(modifier = tamano) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            }
        }
        else -> Card(
            onClick = { onAction(RemezclasAction.VerGuardada(remezcla.id)) },
            modifier = tamano
        ) {
            ImagenRemezcla(
                datos,
                stringResource(Res.string.remezcla_abrir_guardada, remezcla.instruccion),
                Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}

@Composable
private fun ImagenRemezcla(
    datos: ByteArray,
    descripcion: String,
    modifier: Modifier,
    contentScale: ContentScale = ContentScale.Fit
) {
    val imagen = remember(datos) { runCatching { datos.decodeToImageBitmap() }.getOrNull() }
    val fondo = modifier.clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surface)
    if (imagen == null) {
        Box(fondo.padding(4.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(Res.string.remezcla_error_imagen), style = MaterialTheme.typography.labelSmall)
        }
    } else {
        Image(imagen, contentDescription = descripcion, modifier = fondo, contentScale = contentScale)
    }
}
