package com.example.ars.features.ajustes.presentation.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ars.core.i18n.LocalIdioma
import ars.shared.generated.resources.*
import com.example.ars.features.settings.presentation.SettingsAction
import com.example.ars.features.settings.presentation.SettingsUiState
import com.example.ars.features.settings.presentation.SettingsViewModel
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun AjustesScreenRoot(
    viewModel: SettingsViewModel,
    modoOscuro: Boolean,
    onModoOscuroCambiado: (Boolean) -> Unit,
    correoCuenta: String?,
    cuentaCargando: Boolean,
    mensajeCuenta: StringResource?,
    onCuentaClick: () -> Unit,
    estadoRecordatorio: Flow<Boolean>?,
    onRecordatorioCambiado: (Boolean) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val recordatorioActivo = estadoRecordatorio?.collectAsStateWithLifecycle(initialValue = null)?.value

    AjustesScreen(
        state = state,
        onAction = viewModel::onAction,
        modoOscuro = modoOscuro,
        onModoOscuroCambiado = onModoOscuroCambiado,
        correoCuenta = correoCuenta,
        cuentaCargando = cuentaCargando,
        mensajeCuenta = mensajeCuenta,
        onCuentaClick = onCuentaClick,
        recordatorioActivo = recordatorioActivo,
        onRecordatorioCambiado = onRecordatorioCambiado
    )
}

@Composable
fun AjustesScreen(
    state: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
    modoOscuro: Boolean,
    onModoOscuroCambiado: (Boolean) -> Unit,
    correoCuenta: String?,
    cuentaCargando: Boolean,
    mensajeCuenta: StringResource?,
    onCuentaClick: () -> Unit,
    recordatorioActivo: Boolean?,
    onRecordatorioCambiado: (Boolean) -> Unit
) {
    val coloresInterruptor = if (modoOscuro) {
        SwitchDefaults.colors()
    } else {
        val colorApagado = MaterialTheme.colorScheme.onSurfaceVariant
        SwitchDefaults.colors(
            uncheckedThumbColor = colorApagado,
            uncheckedBorderColor = colorApagado
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        Text(
            text = stringResource(Res.string.ajustes_titulo),
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(24.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(stringResource(Res.string.cuenta_titulo), style = MaterialTheme.typography.titleMedium)
                correoCuenta?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                mensajeCuenta?.let {
                    Text(stringResource(it), color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onCuentaClick, enabled = !cuentaCargando) {
                    Text(stringResource(if (correoCuenta == null) Res.string.cuenta_entrar else Res.string.cuenta_salir))
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(Res.string.ajustes_preferencias),
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (recordatorioActivo != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(Res.string.ajustes_recordatorio_diario),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                text = stringResource(Res.string.ajustes_recordatorio_diario_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = recordatorioActivo,
                            onCheckedChange = onRecordatorioCambiado,
                            colors = coloresInterruptor
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(Res.string.ajustes_tema_oscuro),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = stringResource(Res.string.ajustes_tema_oscuro_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = modoOscuro,
                        onCheckedChange = onModoOscuroCambiado,
                        colors = coloresInterruptor
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(Res.string.ajustes_idioma),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = stringResource(Res.string.ajustes_idioma_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = LocalIdioma.current == "es",
                            onClick = { onAction(SettingsAction.CambiarIdioma("es")) },
                            label = { Text(stringResource(Res.string.ajustes_idioma_es)) }
                        )
                        FilterChip(
                            selected = LocalIdioma.current == "en",
                            onClick = { onAction(SettingsAction.CambiarIdioma("en")) },
                            label = { Text(stringResource(Res.string.ajustes_idioma_en)) }
                        )
                        FilterChip(
                            selected = LocalIdioma.current == "uk",
                            onClick = { onAction(SettingsAction.CambiarIdioma("uk")) },
                            label = { Text(stringResource(Res.string.ajustes_idioma_uk)) }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(Res.string.ajustes_cuenta_titulo),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = state.nombreUsuario,
                    onValueChange = { onAction(SettingsAction.CambiarNombreUsuario(it)) },
                    label = { Text(stringResource(Res.string.ajustes_nombre_usuario)) },
                    placeholder = { Text(stringResource(Res.string.ajustes_nombre_placeholder)) },
                    supportingText = { Text(stringResource(Res.string.ajustes_nombre_usuario_desc)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(Res.string.ajustes_acerca_titulo),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(Res.string.ajustes_version),
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = stringResource(Res.string.ajustes_acerca_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
