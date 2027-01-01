package com.aerstrap.mobile

import android.app.Activity
import android.app.ActivityManager
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.StatFs
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.util.Locale

/** Mods avancés + mode téléphone. Aucun FPS Roblox inventé : l'overlay
 * mesure le rythme AERstrap/écran. Textures : allowlist FastFlags seule.
 * Téléphone : réglages Android autorisés, aucun overclock ni promesse chiffrée. */
object AdvancedMods {
    private data class Theme(val name: String, val bg: Int, val card: Int, val accent: Int, val text: Int)
    private val themes = listOf(
        Theme("Or noir (défaut)", Color.rgb(5,5,8), Color.rgb(18,18,24), Color.rgb(255,193,7), Color.rgb(245,240,220)),
        Theme("Violet néon", Color.rgb(12,4,28), Color.rgb(30,12,56), Color.rgb(186,104,255), Color.rgb(240,230,255)),
        Theme("Cyan glace", Color.rgb(2,18,28), Color.rgb(6,38,54), Color.rgb(64,224,255), Color.rgb(225,248,255)),
        Theme("Vert matrice", Color.rgb(2,14,6), Color.rgb(6,34,16), Color.rgb(76,255,140), Color.rgb(220,255,230)),
        Theme("Rouge braise", Color.rgb(24,4,4), Color.rgb(48,12,12), Color.rgb(255,92,72), Color.rgb(255,235,225)),
        Theme("Clair lisible", Color.rgb(245,245,248), Color.rgb(255,255,255), Color.rgb(90,60,200), Color.rgb(20,20,28)))

    fun install(activity: Activity, column: LinearLayout, editor: EditText, setState: (Boolean, String) -> Unit) {
        val prefs = activity.getSharedPreferences("aerstrap", Context.MODE_PRIVATE)
        fun dp(v: Int) = (v * activity.resources.displayMetrics.density).toInt()
        fun bg(color: Int, stroke: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(16).toFloat(); setStroke(dp(1), stroke) }
        val theme = themes.getOrElse(prefs.getInt("theme_index", 0)) { themes[0] }
        val card = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(16))
            background = bg(theme.card, theme.accent)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(6), 0, dp(6)) } }
        fun label(text: String, size: Float = 14f, bold: Boolean = false) = TextView(activity).apply {
            this.text = text; textSize = size; setTextColor(theme.text)
            if (bold) typeface = Typeface.DEFAULT_BOLD; setPadding(0, dp(4), 0, dp(4)) }
        fun button(text: String, onClick: () -> Unit) = Button(activity).apply {
            this.text = text; isAllCaps = false; setTextColor(theme.text)
            background = bg(Color.argb(70, Color.red(theme.accent), Color.green(theme.accent), Color.blue(theme.accent)), theme.accent)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(4), 0, dp(4)) }
            setOnClickListener { onClick() } }
        fun check(text: String, key: String, def: Boolean) = CheckBox(activity).apply {
            this.text = text; setTextColor(theme.text); isChecked = prefs.getBoolean(key, def)
            setOnCheckedChangeListener { _, v -> prefs.edit().putBoolean(key, v).apply() } }
        card.addView(label("⚡ Boost téléphone + mods avancés", 19f, true))
        card.addView(label("Mode journée hors Roblox, combinable : coche ce que tu veux, puis Appliquer. Réglages Android autorisés seulement — Android garde la main sur CPU/GPU, aucun gain chiffré promis."))
        val status = label(phoneStatus(activity)); card.addView(status)
        val ecoScreen = check("Éco écran : luminosité ~30 % + veille 30 s (réversible)", "boost_eco_screen", true)
        val lowTex = check("Textures basses + herbe coupée (allowlist, prochain lancement Roblox)", "boost_low_tex", true)
        val dark = check("Thème sombre AERstrap", "boost_dark", true)
        val fpsOff = check("Couper le compteur overlay pendant la journée", "boost_fps_off", false)
        val clearCache = check("Vider le cache d'AERstrap", "boost_clear_cache", true)
        listOf(ecoScreen, lowTex, dark, fpsOff, clearCache).forEach { card.addView(it) }
        fun applyCombo(maxDay: Boolean) {
            if (maxDay) listOf(ecoScreen, lowTex, dark, fpsOff, clearCache).forEach { it.isChecked = true }
            val done = mutableListOf<String>()
            if (ecoScreen.isChecked) {
                if (Settings.System.canWrite(activity)) {
                    saveScreenState(activity)
                    Settings.System.putInt(activity.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
                    Settings.System.putInt(activity.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 76)
                    Settings.System.putInt(activity.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, 30000)
                    done += "écran éco"
                } else {
                    toast(activity, "Autorise Modifier les réglages système pour l'éco écran")
                    runCatching { activity.startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + activity.packageName))) } } }
            if (lowTex.isChecked) { editFlags(editor, textureLow()); done += "textures basses dans l'éditeur (touche Appliquer hybride)" }
            if (dark.isChecked) { prefs.edit().putInt("theme_index", 0).apply(); applyTheme(activity, themes[0]); done += "thème or noir" }
            if (fpsOff.isChecked) { prefs.edit().putBoolean("overlay_fps", false).apply(); done += "overlay FPS coupé" }
            if (clearCache.isChecked) { deleteRec(activity.cacheDir); done += "cache AERstrap vidé" }
            status.text = phoneStatus(activity)
            val msg = if (done.isEmpty()) "Rien de coché" else "Combinaison appliquée : " + done.joinToString(", ")
            setState(done.isNotEmpty(), msg); toast(activity, msg) }
        card.addView(button("🌞 Journée max : tout cocher + appliquer") { applyCombo(true) })
        card.addView(button("Appliquer seulement ma combinaison cochée") { applyCombo(false) })
        card.addView(button("↩ Restaurer écran (luminosité auto + délai d'origine)") {
            if (Settings.System.canWrite(activity)) {
                Settings.System.putInt(activity.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, prefs.getInt("prev_brightness_mode", Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC))
                Settings.System.putInt(activity.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, prefs.getInt("prev_timeout", 120000))
                toast(activity, "Écran restauré") } else toast(activity, "Permission réglages système manquante") })
        card.addView(button("🔋 Économiseur de batterie Android (système)") { openSettings(activity, "android.settings.BATTERY_SAVER_SETTINGS") })
        card.addView(button("📶 Réglages réseau / données") { openSettings(activity, Settings.ACTION_WIRELESS_SETTINGS) })
        card.addView(label("Mods", 16f, true))
        card.addView(button("🎮 Overlay FPS honnête : " + if (prefs.getBoolean("overlay_fps", true)) "ACTIVÉ" else "coupé") {
            val on = !prefs.getBoolean("overlay_fps", true)
            prefs.edit().putBoolean("overlay_fps", on).apply()
            if (on && OverlayControls.canDraw(activity)) OverlayControls.start(activity)
            if (on && !OverlayControls.canDraw(activity)) OverlayControls.requestOverlay(activity)
            toast(activity, if (on) "Overlay FPS activé : ouvre la bulle AER" else "Overlay FPS coupé")
            setState(true, "Overlay FPS " + if (on) "activé (mesure AERstrap/écran, pas Roblox)" else "coupé") })
        card.addView(button("🧱 Textures personnalisées (allowlist)") { textureDialog(activity, editor, setState) })
        card.addView(button("🎨 Thème avancé : " + theme.name) { themeDialog(activity, prefs) })
        card.addView(button("↻ Actualiser état téléphone") { status.text = phoneStatus(activity) })
        column.addView(card, minOf(2, column.childCount))
        fun walk(v: View) {
            if (v is Button) when {
                v.text.contains("Textures personnalisées") -> { v.isEnabled = true; v.alpha = 1f; v.setOnClickListener { textureDialog(activity, editor, setState) } }
                v.text.contains("Overlay FPS") -> { v.isEnabled = true; v.alpha = 1f; v.setOnClickListener {
                    prefs.edit().putBoolean("overlay_fps", true).apply()
                    if (OverlayControls.canDraw(activity)) OverlayControls.start(activity) else OverlayControls.requestOverlay(activity)
                    toast(activity, "Overlay FPS honnête activé") } }
                v.text.contains("Thèmes avancés") -> { v.isEnabled = true; v.alpha = 1f; v.setOnClickListener { themeDialog(activity, prefs) } } }
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i)) }
        column.post { walk(column); if (prefs.getInt("theme_index", 0) != 0) applyTheme(activity, theme) }
    }

    private fun textureLow(): Map<String, Any?> = mapOf(
        "DFFlagTextureQualityOverrideEnabled" to true, "DFIntTextureQualityOverride" to 0,
        "FIntFRMMaxGrassDistance" to 0, "FIntFRMMinGrassDistance" to 0,
        "FIntGrassMovementReducedMotionFactor" to 0, "FIntDebugForceMSAASamples" to 1)

    private fun editFlags(editor: EditText, changes: Map<String, Any?>) {
        val flags = FastFlags.parse(editor.text.toString()).toMutableMap()
        for ((k, v) in changes) if (v == null) flags.remove(k) else flags[k] = v.toString()
        editor.setText(FastFlags.toJson(FastFlags.filtered(flags))) }

    fun textureDialog(activity: Activity, editor: EditText, setState: (Boolean, String) -> Unit) {
        val options: List<Pair<String, Map<String, Any?>>> = listOf(
            "Textures basses (0) + herbe coupée" to textureLow(),
            "Textures moyennes-basses (1), herbe 24/0" to mapOf("DFFlagTextureQualityOverrideEnabled" to true, "DFIntTextureQualityOverride" to 1, "FIntFRMMaxGrassDistance" to 24, "FIntFRMMinGrassDistance" to 0),
            "Textures moyennes (2), herbe 64/8" to mapOf("DFFlagTextureQualityOverrideEnabled" to true, "DFIntTextureQualityOverride" to 2, "FIntFRMMaxGrassDistance" to 64, "FIntFRMMinGrassDistance" to 8),
            "Textures hautes (3, si Roblox l'accepte, sinon ignoré)" to mapOf("DFFlagTextureQualityOverrideEnabled" to true, "DFIntTextureQualityOverride" to 3),
            "Ciel gris ON" to mapOf("FFlagDebugSkyGray" to true),
            "Ciel gris OFF / auto" to mapOf("FFlagDebugSkyGray" to null),
            "MSAA 1 (plus léger)" to mapOf("FIntDebugForceMSAASamples" to 1),
            "MSAA auto" to mapOf("FIntDebugForceMSAASamples" to null),
            "Pause voxelizer ON (test, réversible)" to mapOf("FFlagDebugPauseVoxelizer" to true),
            "Tout remettre en auto" to mapOf("DFFlagTextureQualityOverrideEnabled" to null, "DFIntTextureQualityOverride" to null, "FIntFRMMaxGrassDistance" to null, "FIntFRMMinGrassDistance" to null, "FIntGrassMovementReducedMotionFactor" to null, "FIntDebugForceMSAASamples" to null, "FFlagDebugSkyGray" to null, "FFlagDebugPauseVoxelizer" to null))
        AlertDialog.Builder(activity).setTitle("Textures personnalisées — allowlist uniquement")
            .setItems(options.map { it.first }.toTypedArray()) { _, i ->
                editFlags(editor, options[i].second)
                setState(true, "Textures : " + options[i].first + " — touche Appliquer (hybride) puis relance Roblox")
                toast(activity, "Éditeur mis à jour : " + options[i].first) }
            .setNegativeButton("Fermer", null).show() }

    fun themeDialog(activity: Activity) { themeDialog(activity, activity.getSharedPreferences("aerstrap", Context.MODE_PRIVATE)) }     private fun themeDialog(activity: Activity, prefs: android.content.SharedPreferences) {
        AlertDialog.Builder(activity).setTitle("Thème avancé AERstrap")
            .setItems(themes.map { it.name }.toTypedArray()) { _, i ->
                prefs.edit().putInt("theme_index", i).apply(); applyTheme(activity, themes[i])
                toast(activity, "Thème : " + themes[i].name) }
            .setNegativeButton("Fermer", null).show() }

    private fun applyTheme(activity: Activity, theme: Theme) {
        activity.window.statusBarColor = theme.bg; activity.window.navigationBarColor = theme.bg
        fun walk(v: View) {
            when (v) {
                is Button -> { v.setTextColor(theme.text); v.background = GradientDrawable().apply {
                    setColor(Color.argb(70, Color.red(theme.accent), Color.green(theme.accent), Color.blue(theme.accent)))
                    cornerRadius = 28f; setStroke(2, theme.accent) } }
                is CheckBox -> v.setTextColor(theme.text)
                is EditText -> { v.setTextColor(theme.text); v.setBackgroundColor(theme.card) }
                is TextView -> v.setTextColor(theme.text)
                is LinearLayout -> v.setBackgroundColor(theme.bg) }
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i)) }
        walk(activity.window.decorView) }

    private fun phoneStatus(activity: Activity): String {
        val bm = activity.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val charging = if (Build.VERSION.SDK_INT >= 23 && bm.isCharging) "en charge" else "sur batterie"
        val pm = activity.getSystemService(Context.POWER_SERVICE) as PowerManager
        val saver = if (pm.isPowerSaveMode) "économiseur ON" else "économiseur OFF"
        val thermal = if (Build.VERSION.SDK_INT >= 29) " • thermique " + pm.currentThermalStatus + "/6" else ""
        @Suppress("DEPRECATION") val hz = activity.windowManager.defaultDisplay.refreshRate
        val am = activity.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo(); am.getMemoryInfo(mi)
        val freeGb = runCatching { StatFs(activity.filesDir.path).availableBytes / 1000000000.0 }.getOrDefault(0.0)
        return String.format(Locale.FRANCE, "Batterie %d %% (%s, %s)%s • écran %.0f Hz • RAM libre ~%d Mo • stockage libre ~%.1f Go",
            pct, charging, saver, thermal, hz, mi.availMem / (1024 * 1024), freeGb) }

    private fun saveScreenState(activity: Activity) {
        val prefs = activity.getSharedPreferences("aerstrap", Context.MODE_PRIVATE)
        if (prefs.contains("prev_timeout")) return
        runCatching { prefs.edit()
            .putInt("prev_brightness_mode", Settings.System.getInt(activity.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE))
            .putInt("prev_timeout", Settings.System.getInt(activity.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT)).apply() } }

    private fun openSettings(activity: Activity, action: String) {
        runCatching { activity.startActivity(Intent(action)) }
            .onFailure { runCatching { activity.startActivity(Intent(Settings.ACTION_SETTINGS)) } } }

    private fun deleteRec(f: File?) { if (f == null) return; f.listFiles()?.forEach { deleteRec(it) }; runCatching { f.delete() } }
    private fun toast(c: Context, msg: String) = Toast.makeText(c, msg, Toast.LENGTH_LONG).show()
}
