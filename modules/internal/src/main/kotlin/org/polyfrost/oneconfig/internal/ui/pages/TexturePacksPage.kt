@file:OptIn(ExperimentalOneConfigUiApi::class)

package org.polyfrost.oneconfig.internal.ui.pages

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.polyfrost.compose.backend.asComposeImageBitmap
import org.polyfrost.design.ui.components.Card
import org.polyfrost.design.ui.components.ControlStyle
import org.polyfrost.design.ui.components.TextButton
import org.polyfrost.design.ui.internal.themes.Accent
import org.polyfrost.design.ui.internal.themes.LocalTheme
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.internal.TexturePackBridge
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPage
import org.polyfrost.oneconfig.api.ui.v1.page.PageGroup
import org.polyfrost.oneconfig.api.ui.v1.page.PageText
import org.polyfrost.oneconfig.internal.ui.shell.pageSearchQuery
import java.util.ServiceLoader

private val texturePackBridge: TexturePackBridge? by lazy {
    ServiceLoader.load(TexturePackBridge::class.java, TexturePackBridge::class.java.classLoader).firstOrNull()
}

private val IncompatibleRed = Color(0xFFFF6B6B)

class TexturePacksPage : OneConfigPage(
    id = "oneconfig:texture_packs",
    title = PageText.translatable("oneconfig.page.texture_packs", "Texture Packs"),
    icon = "layers",
    group = PageGroup.PERSONALIZATION
) {
    @Composable
    override fun Content() {
        val theme = LocalTheme.current
        val bridge = texturePackBridge
        val entries = remember { bridge?.packs().orEmpty() }
        val enabled = remember {
            mutableStateMapOf<String, Boolean>().apply { entries.forEach { put(it.id, it.enabled) } }
        }
        var applied by remember { mutableStateOf(entries.filter { it.enabled }.map { it.id }) }

        val activeIds = entries.map { it.id }.filter { enabled[it] == true }
        val dirty = activeIds != applied

        // Texto del filtro de la barra superior, buscado en nombre y descripción
        val query = pageSearchQuery().trim()
        val shown = entries.filter {
            query.isBlank() ||
                it.name.contains(query, ignoreCase = true) ||
                it.description.contains(query, ignoreCase = true)
        }

        // Al salir de esta página se recargan los packs si se aplicaron cambios
        DisposableEffect(Unit) {
            onDispose { bridge?.reloadIfPending() }
        }

        Box(Modifier.fillMaxSize()) {
            if (entries.isEmpty()) {
                Text("No se encontraron texture packs", Modifier.align(Alignment.Center), color = theme.textColor)
            } else {
                // Mismo margen izquierdo que las tarjetas: 8dp del grid + 6dp de cada tarjeta
                Row(
                    Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (dirty) "${activeIds.size} activos · cambios sin aplicar" else "${activeIds.size} activos",
                        color = theme.textColor,
                    )
                    TextButton(
                        text = "Desactivar todos",
                        onClick = { entries.forEach { enabled[it.id] = false } },
                        style = ControlStyle.Ghost,
                    )
                    if (dirty) {
                        TextButton(
                            text = "Restaurar",
                            onClick = { entries.forEach { enabled[it.id] = it.id in applied } },
                            style = ControlStyle.Ghost,
                        )
                    }
                    TextButton(
                        text = "Aplicar packs",
                        onClick = {
                            bridge?.apply(activeIds)
                            applied = activeIds.toList()
                        },
                        style = ControlStyle.Primary,
                    )
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(170.dp),
                    modifier = Modifier.fillMaxSize().padding(top = 56.dp),
                    contentPadding = PaddingValues(8.dp),
                ) {
                    items(shown) { pack ->
                        val selected = enabled[pack.id] == true
                        Card(
                            label = pack.name,
                            onClick = { enabled[pack.id] = !selected },
                            modifier = Modifier.fillMaxWidth().height(160.dp).padding(6.dp),
                        ) {
                            Column(
                                Modifier.fillMaxSize()
                                    .then(
                                        if (selected) {
                                            Modifier
                                                .background(Accent.copy(alpha = 0.15f))
                                                .border(1.dp, Accent)
                                        } else {
                                            Modifier
                                        }
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    Modifier.fillMaxWidth().height(116.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    pack.icon?.let {
                                        Image(
                                            it.asComposeImageBitmap(),
                                            contentDescription = null,
                                            modifier = Modifier.size(64.dp),
                                        )
                                    }
                                    if (pack.incompatible) {
                                        Text(
                                            text = "Incompatible",
                                            color = IncompatibleRed,
                                            fontSize = 9.sp,
                                            modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
                                        )
                                    }
                                }
                                Box(
                                    Modifier.fillMaxWidth().height(44.dp)
                                        .background(if (selected) Accent else theme.textColor.copy(alpha = 0.12f))
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = pack.name,
                                        color = if (selected) theme.accentTextColor else theme.textColor,
                                        fontSize = 12.sp,
                                        lineHeight = 14.sp,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
                if (shown.isEmpty()) {
                    Text("Ningún pack coincide con la búsqueda", Modifier.align(Alignment.Center), color = theme.textColor)
                }
            }
        }
    }
}