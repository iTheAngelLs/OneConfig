package org.polyfrost.oneconfig.api.ui.v1.internal

import org.polyfrost.compose.render.PolyBitmap

public data class TexturePackEntry(
    public val id: String,
    public val name: String,
    public val description: String,
    public val enabled: Boolean,
    public val icon: PolyBitmap?,
    public val incompatible: Boolean,
)

public interface TexturePackBridge {
    public fun packs(): List<TexturePackEntry>

    public fun apply(enabledIds: List<String>)

    public fun reloadIfPending()
}