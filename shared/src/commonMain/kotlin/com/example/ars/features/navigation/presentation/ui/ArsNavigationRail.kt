package com.example.ars.features.navigation.presentation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ArsNavigationRail(
    selectedItem: ArsNavigationItem,
    onItemSelected: (ArsNavigationItem) -> Unit,
    mostrarEscaner: Boolean
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.width(184.dp).fillMaxHeight(),
        color = colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 12.dp)
                .selectableGroup(),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            ArsNavigationItem.entries
                .filter { mostrarEscaner || it != ArsNavigationItem.Escanear }
                .forEach { item ->
                    val selected = item == selectedItem

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) {
                            colors.primary.copy(alpha = 0.12f)
                        } else {
                            colors.surface
                        },
                        contentColor = if (selected) {
                            colors.primary
                        } else {
                            colors.onSurfaceVariant
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .selectable(
                                    selected = selected,
                                    role = Role.Tab,
                                    onClick = { onItemSelected(item) }
                                )
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(item.icon),
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = stringResource(item.label),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
        }
    }
}