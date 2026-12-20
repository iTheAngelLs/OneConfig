package org.polyfrost.oneconfig.api.ui.v1.internal

import net.minecraft.client.Minecraft
import net.minecraft.server.packs.PackResources
import net.minecraft.server.packs.repository.Pack
import net.minecraft.server.packs.repository.PackRepository
import org.polyfrost.compose.render.PolyBitmap

class TexturePackBridgeImpl : TexturePackBridge {
    private fun repository(): PackRepository = Minecraft.getInstance().resourcePackRepository

    // Quita los códigos de color de Minecraft, como §7 o §l
    private fun clean(text: String): String = text.replace(Regex("§."), "").trim()

    // Lee pack.png de la raíz del pack; si no existe o falla, devuelve null
    private fun loadIcon(pack: Pack): PolyBitmap? = try {
        val stream = pack.open()
        val resources: PackResources? = stream.findFirst().orElse(null)
        val bytes: ByteArray? = resources?.getRootResource("pack.png")?.get()?.use { it.readAllBytes() }
        resources?.close()
        stream.close()
        bytes?.let { PolyBitmap.decode(it) }
    } catch (t: Exception) {
        null
    }

    // Packs que se pueden elegir: los mismos que muestra el menú de Minecraft.
    // Se ocultan solo los obligatorios del juego, como el pack base.
    private fun selectablePacks(repository: PackRepository): List<Pack> =
        repository.availableIds
            .mapNotNull { repository.getPack(it) }
            .filter { !it.isRequired && it.id != "vanilla" }

    // Los activos van primero, en el orden en que Minecraft los tiene; el resto después
    override fun packs(): List<TexturePackEntry> {
        val repository = repository()
        val selectedList = repository.selectedIds.toList()
        return selectablePacks(repository)
            .map { pack ->
                TexturePackEntry(
                    id = pack.id,
                    name = clean(pack.title.string),
                    description = clean(pack.description.string),
                    enabled = pack.id in selectedList,
                    icon = loadIcon(pack),
                    incompatible = !pack.compatibility.isCompatible,
                )
            }
            .sortedBy { selectedList.indexOf(it.id).let { i -> if (i < 0) Int.MAX_VALUE else i } }
    }

    // Reemplaza solo los packs que muestra esta página; los obligatorios se conservan
    override fun apply(enabledIds: List<String>) {
        val mc = Minecraft.getInstance()
        val repository = mc.resourcePackRepository
        val managed = selectablePacks(repository).map { it.id }.toSet()
        val kept = repository.selectedIds.filter { it !in managed }
        val selected = kept + enabledIds
        repository.setSelected(selected)
        mc.options.resourcePacks = selected.toMutableList()
        mc.options.save()
        mc.execute { mc.reloadResourcePacks() }
    }

    // Ya no hace falta recargar al salir, porque apply recarga al momento
    override fun reloadIfPending() {}
}