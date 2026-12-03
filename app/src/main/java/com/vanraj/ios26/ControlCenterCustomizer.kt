package com.vanraj.ios26

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Immutable

enum class CcTileKind(
    val title: String,
    val category: String,
    val defaultCols: Int,
    val defaultRows: Int,
    val allowedSizes: List<Pair<Int, Int>>
) {
    CONNECTIVITY("Connectivity", "System", 2, 2, listOf(2 to 2)),
    MEDIA("Now Playing", "Media", 2, 2, listOf(2 to 2, 4 to 1)),
    BRIGHTNESS("Brightness", "Display", 1, 2, listOf(1 to 2, 2 to 1)),
    VOLUME("Volume", "Media", 1, 2, listOf(1 to 2, 2 to 1)),
    ROTATION("Rotation Lock", "System", 1, 1, listOf(1 to 1, 2 to 1)),
    SILENT("Silent Mode", "Sound", 1, 1, listOf(1 to 1, 2 to 1)),
    FOCUS("Focus / DND", "System", 2, 1, listOf(2 to 1, 1 to 1)),
    TORCH("Flashlight", "Utilities", 1, 1, listOf(1 to 1, 2 to 1)),
    AUTO_BRIGHT("Auto Brightness", "Display", 1, 1, listOf(1 to 1, 2 to 1)),
    WIFI("Wi-Fi", "Connectivity", 1, 1, listOf(1 to 1, 2 to 1)),
    MOBILE_DATA("Mobile Data", "Connectivity", 1, 1, listOf(1 to 1, 2 to 1)),
    BLUETOOTH("Bluetooth", "Connectivity", 1, 1, listOf(1 to 1, 2 to 1)),
    AIRPLANE("Airplane Mode", "Connectivity", 1, 1, listOf(1 to 1, 2 to 1)),
    HOTSPOT("Hotspot", "Connectivity", 1, 1, listOf(1 to 1, 2 to 1)),
    CALCULATOR("Calculator", "Utilities", 1, 1, listOf(1 to 1, 2 to 1)),
    CAMERA("Camera", "Utilities", 1, 1, listOf(1 to 1, 2 to 1)),
    CLOCK("Clock / Timer", "Utilities", 1, 1, listOf(1 to 1, 2 to 1)),
    BATTERY("Battery", "System", 1, 1, listOf(1 to 1, 2 to 1)),
    SETTINGS("Phone Settings", "System", 1, 1, listOf(1 to 1, 2 to 1)),
    GLASS_SETTINGS("Glass Settings", "Launcher", 1, 1, listOf(1 to 1, 2 to 1)),
    LOCK_SCREEN("Lock Screen", "Launcher", 1, 1, listOf(1 to 1, 2 to 1)),
    APP_SHORTCUT("App Shortcut", "Apps", 1, 1, listOf(1 to 1, 2 to 1))
}

@Immutable
data class CcTileSpec(
    val id: String,
    val kind: CcTileKind,
    val colSpan: Int = kind.defaultCols,
    val rowSpan: Int = kind.defaultRows,
    val appPkg: String = "",
    val appLabel: String = ""
)

@Immutable
data class PlacedCcTile(val tile: CcTileSpec, val col: Int, val row: Int)

fun packCcTiles(tiles: List<CcTileSpec>, cols: Int = 4): Pair<List<PlacedCcTile>, Int> {
    val grid = mutableListOf<BooleanArray>()
    fun ensureRows(count: Int) { while (grid.size < count) grid.add(BooleanArray(cols)) }
    val placed = mutableListOf<PlacedCcTile>()
    var maxRow = 0
    for (tile in tiles) {
        val cw = tile.colSpan.coerceIn(1, cols)
        val ch = tile.rowSpan.coerceIn(1, 2)
        var found = false
        var r = 0
        while (!found) {
            ensureRows(r + ch)
            for (c in 0..(cols - cw)) {
                var free = true
                for (dr in 0 until ch) {
                    for (dc in 0 until cw) {
                        if (grid[r + dr][c + dc]) { free = false; break }
                    }
                    if (!free) break
                }
                if (free) {
                    for (dr in 0 until ch) for (dc in 0 until cw) grid[r + dr][c + dc] = true
                    placed.add(PlacedCcTile(tile.copy(colSpan = cw, rowSpan = ch), c, r))
                    if (r + ch > maxRow) maxRow = r + ch
                    found = true
                    break
                }
            }
            if (!found) r++
        }
    }
    return placed to maxRow.coerceAtLeast(1)
}

object CcLayoutPrefs {
    private const val PREF_NAME = "ios26_cc_custom_v1"
    private const val KEY_TILES = "tiles_v1"

    fun defaultTiles(): List<CcTileSpec> = listOf(
        CcTileSpec("t_conn", CcTileKind.CONNECTIVITY, 2, 2),
        CcTileSpec("t_media", CcTileKind.MEDIA, 2, 2),
        CcTileSpec("t_rot", CcTileKind.ROTATION, 1, 1),
        CcTileSpec("t_sil", CcTileKind.SILENT, 1, 1),
        CcTileSpec("t_bright", CcTileKind.BRIGHTNESS, 1, 2),
        CcTileSpec("t_vol", CcTileKind.VOLUME, 1, 2),
        CcTileSpec("t_focus", CcTileKind.FOCUS, 2, 1),
        CcTileSpec("t_torch", CcTileKind.TORCH, 1, 1),
        CcTileSpec("t_calc", CcTileKind.CALCULATOR, 1, 1),
        CcTileSpec("t_cam", CcTileKind.CAMERA, 1, 1),
        CcTileSpec("t_clk", CcTileKind.CLOCK, 1, 1)
    )

    fun load(context: Context): List<CcTileSpec> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getString(KEY_TILES, null)
        if (raw.isNullOrBlank()) return defaultTiles()
        val parsed = raw.split(";").mapNotNull { entry ->
            val p = entry.split("|")
            if (p.size < 4) return@mapNotNull null
            val kind = runCatching { CcTileKind.valueOf(p[1]) }.getOrNull() ?: return@mapNotNull null
            val cw = p[2].toIntOrNull()?.coerceIn(1, 4) ?: kind.defaultCols
            val ch = p[3].toIntOrNull()?.coerceIn(1, 2) ?: kind.defaultRows
            CcTileSpec(p[0], kind, cw, ch, p.getOrNull(4).orEmpty(), p.getOrNull(5).orEmpty())
        }
        return if (parsed.isEmpty()) defaultTiles() else parsed
    }

    fun save(context: Context, tiles: List<CcTileSpec>) {
        val enc = tiles.joinToString(";") { t ->
            val safeLbl = t.appLabel.replace("|", "").replace(";", "")
            "${t.id}|${t.kind.name}|${t.colSpan}|${t.rowSpan}|${t.appPkg}|$safeLbl"
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().putString(KEY_TILES, enc).apply()
    }

    fun reset(context: Context): List<CcTileSpec> {
        val def = defaultTiles()
        save(context, def)
        return def
    }
}

data class CcInstallableApp(val name: String, val pkg: String)

fun loadCcLaunchableApps(context: Context): List<CcInstallableApp> {
    return runCatching {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(intent, 0)
            .map { CcInstallableApp(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .distinctBy { it.pkg }
            .sortedBy { it.name.lowercase() }
    }.getOrDefault(emptyList())
}
