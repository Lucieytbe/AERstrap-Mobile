package com.aerstrap.mobile
import android.content.Context
import android.content.IntentFilter
import android.os.Build
import android.os.BatteryManager
import android.app.ActivityManager
import android.text.Editable
import android.text.TextWatcher
import android.widget.SeekBar
import android.text.TextUtils
import android.widget.Switch
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.Spanned
import android.text.SpannableString
import android.view.ViewGroup
import android.view.View
import android.view.Gravity
import android.graphics.drawable.GradientDrawable
import android.graphics.Typeface
import android.graphics.Color
import android.content.Intent
import android.net.Uri

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File

class MainActivity : Activity() {
    private lateinit var store: LocalStore
    private lateinit var backupView: TextView
    private lateinit var historyView: TextView
    private var pendingProfileJson: String? = null
    private lateinit var stateBadge: TextView
    private lateinit var lastResultView: TextView
    private val pageCards = mutableMapOf<String, List<View>>()
    private val navButtons = mutableMapOf<String, MutableList<Button>>()
    private lateinit var flagTable: LinearLayout
    private lateinit var systemView: TextView
    private lateinit var sessionView: TextView
    private lateinit var shizukuStateView: TextView
    private val presetButtons = mutableMapOf<String, Pair<Button, CharSequence>>()
    private lateinit var diagnosticView: TextView
    private lateinit var editor: EditText
    private lateinit var log: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = LocalStore(filesDir)

        window.statusBarColor = c("#050505"); window.navigationBarColor = c("#050505")
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; setBackgroundColor(c("#050505"))
            setPadding(dp(10), dp(12), dp(10), dp(16))
        }
        val leftColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(7) } }
        val rightColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(7) } }
        root.addView(leftColumn); root.addView(rightColumn)
        // En-tete
        val header = card().apply { background = gradient() }
                header.addView(TextView(this).apply { text = "Optimisation FastFlags vérifiable - Shizuku - paysage 16:9"; textSize = 13f; setTextColor(c("#FFF3D6")); setPadding(0, dp(2), 0, dp(12)) })
        val chips = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        chips.addView(chip("★ v1.2.0", "#FFFFFF")); chips.addView(chip("Vérifié par relecture", "#FFFFFF")); chips.addView(chip("Sans root - 16:9", "#FFFFFF"))
        header.addView(chips)
        stateBadge = chip("ETAT : NON VERIFIE", "#D4AF37").apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) } }
        header.addView(stateBadge)
        lastResultView = TextView(this).apply { text = "Dernier resultat : aucun"; textSize = 13f; setTextColor(c("#FFF3D6")); setPadding(0, dp(8), 0, 0) }
        header.addView(lastResultView)
        leftColumn.addView(header)
        // Diagnostic
        val diagCard = card(); diagCard.addView(cardTitle("✚ Diagnostic", "#FFD54F"))
        diagnosticView = monoText(); diagCard.addView(diagnosticView)
        diagCard.addView(neonButton(true, "#FFD54F").apply { text = detailedText("↻ Actualiser le diagnostic", "Shizuku - Roblox - appareil"); setOnClickListener { refreshDiagnostic() } })
        diagCard.addView(neonButton(false, "#FFD54F").apply { text = detailedText("⚿ Permission Shizuku", "Autoriser l ecriture ClientAppSettings"); setOnClickListener { ShizukuBridge.requestPermission(); refreshDiagnostic() } })
        leftColumn.addView(diagCard)
        // Presets
        val presetCard = card(); presetCard.addView(cardTitle("● 1 - Presets", "#C62828"))
        presetCard.addView(bodyText("Test Ciel Gris = 1 seul flag (FFlagDebugSkyGray), pour verifier si Roblox applique les flags sans autre changement."))
        editor = EditText(this).apply {
            minLines = 10; gravity = Gravity.TOP; textSize = 12f; typeface = Typeface.MONOSPACE
            setTextColor(c("#FFE9A8")); setHintTextColor(c("#9A7B4F")); hint = "{ }"
            background = rounded("#0D0606", "#6B5A2E", 12); setPadding(dp(12), dp(12), dp(12), dp(12))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        FastFlags.presets.forEach { entry ->
            val name = entry.key; val flags = entry.value
            val presetBtn = neonButton(name.contains("Ciel Gris"), "#C62828").apply {
                text = detailedText(name + " - " + flags.size + " flag(s)", flags.entries.joinToString(10.toChar().toString()) { it.key + "=" + it.value }.take(64))
                setOnClickListener {
                    editor.setText(FastFlags.toJson(flags))
                    record("Preset", name + " (" + flags.size + " flag(s))"); markActivePreset(name); setState("PRESET ACTIF - NON APPLIQUE", name + " charge, pas encore applique")
                    log.text = "Preset charge : " + name + "\n" + FastFlags.validate(flags).summary()
                }
            }
            presetButtons[name] = presetBtn to presetBtn.text
            presetCard.addView(presetBtn)
        }
        leftColumn.addView(presetCard)
        // Editeur + actions
        val editorCard = card(); editorCard.addView(cardTitle("✎ 2 - Éditeur JSON", "#D4AF37"))
        editor.setText(FastFlags.toJson(FastFlags.presets.getValue("Stable 60 A21s")))
        editorCard.addView(editor)
        editorCard.addView(neonButton(false, "#D4AF37").apply { text = detailedText("✓ Valider JSON / allowlist", "Controle flags avant application"); setOnClickListener {
            try { val flags = FastFlags.parse(editor.text.toString()); log.text = FastFlags.validate(flags).summary() }
            catch (e: Exception) { log.text = "JSON invalide : " + e.message }
        } })
        editorCard.addView(neonButton(true, "#D4AF37").apply { text = detailedText("★ Appliquer", "Sauvegarde auto - ecriture - relecture"); setOnClickListener { applyHybrid() } })
        editorCard.addView(neonButton(false, "#D4AF37").apply { text = detailedText("▶ Vérifier Roblox", "Package officiel com.roblox.client"); setOnClickListener {
            log.text = RobloxCheck.status(this@MainActivity).summary() + "\n" + ShizukuBridge.diagnostic(this@MainActivity).summary()
            refreshDiagnostic()
        } })
        editorCard.addView(neonButton(false, "#D4AF37").apply { text = detailedText("◉ Lire ClientAppSettings", "Relu depuis Roblox, sans modifier"); setOnClickListener { readCurrent() } })
        editorCard.addView(neonButton(false, "#D4AF37").apply { text = detailedText("▦ Benchmarks", "CPU - memoire - stockage"); setOnClickListener { runBenchmarks() } })
        rightColumn.addView(editorCard)
        // Sauvegarde
        val backupCard = card(); backupCard.addView(cardTitle("▣ 3 - Sauvegarde", "#FFD54F"))
        backupView = bodyText(""); backupCard.addView(backupView)
        backupCard.addView(neonButton(true, "#FFD54F").apply { text = detailedText("▣ Sauvegarder", "Copie locale datee, 10 max"); setOnClickListener { backupCurrent() } })
        backupCard.addView(neonButton(false, "#FFD54F").apply { text = detailedText("↩ Restaurer sauvegarde", "Sauvegarde de securite puis relecture"); setOnClickListener { restoreLatest() } })
        rightColumn.addView(backupCard)
        // Profil
        val profileCard = card(); profileCard.addView(cardTitle("● 4 - Profil", "#FF5252"))
        profileCard.addView(bodyText("Profil JSON aerstrap-profile v1. Les flags hors allowlist sont refuses a l'import."))
        profileCard.addView(neonButton(false, "#FF5252").apply { text = detailedText("↑ Exporter profil", "Format aerstrap-profile v1"); setOnClickListener { exportProfile() } })
        profileCard.addView(neonButton(false, "#FF5252").apply { text = detailedText("↓ Importer profil", "Hors allowlist refuse"); setOnClickListener { importProfile() } })
        rightColumn.addView(profileCard)
        // Historique
        val historyCard = card(); historyCard.addView(cardTitle("◷ 5 - Historique", "#D4AF37"))
        historyView = monoText(); historyCard.addView(historyView)
        historyCard.addView(neonButton(false, "#D4AF37").apply { text = detailedText("Effacer l historique", "Journal local uniquement"); setOnClickListener { store.clearHistory(); refreshStoreViews() } })
        rightColumn.addView(historyCard)
        // Journal
        val logCard = card(); logCard.addView(cardTitle("≡ Journal", "#D4AF37"))
        log = monoText(); log.text = "Pret. Choisis un preset, valide, puis Appliquer."; logCard.addView(log)
        rightColumn.addView(logCard)
        refreshStoreViews()
        refreshDiagnostic()
        val trustCard = card()
        trustCard.addView(cardTitle(
            "✓ Confiance & vérification",
            "#D4AF37"))
        trustCard.addView(bodyText(
            "✓ Sauvegarde automatique avant" +
            " chaque application."))
        trustCard.addView(bodyText(
            "✓ Allowlist stricte : seuls les" +
            " flags connus sont écrits."))
        trustCard.addView(bodyText(
            "✓ Relecture après écriture :" +
            " état appliqué, relu ou" +
            " non vérifié, sans promesse."))
        trustCard.addView(bodyText(
            "Roblox peut ignorer certains" +
            " flags côté serveur : le preset" +
            " Ciel Gris sert à le mesurer."))
        leftColumn.addView(trustCard)
        val launchCard = card()
        launchCard.addView(cardTitle(
            "▲ Lancement", "#C62828"))
        launchCard.addView(
            neonButton(true, "#FFFFFF").apply {
            text = detailedText(
                "▶ Launch Roblox",
                "Ouvrir le jeu officiel")
            setOnClickListener { openRoblox() } })
        launchCard.addView(
            neonButton(false, "#D4AF37").apply {
            text = detailedText(
                "⚙ Configure Settings",
                "FastFlag Settings et presets")
            setOnClickListener {
                showPage("FastFlags") } })
        leftColumn.addView(launchCard)
        val toggleCard = card()
        toggleCard.addView(cardTitle(
            "● FastFlag Settings",
            "#D4AF37"))
        toggleCard.addView(toggleRow(
            "Ciel gris",
            "FFlagDebugSkyGray - test visuel",
            "FFlagDebugSkyGray"))
        toggleCard.addView(toggleRow(
            "Préférer OpenGL",
            "FFlagDebugGraphicsPreferOpenGL",
            "FFlagDebugGraphicsPreferOpenGL"))
        toggleCard.addView(toggleRow(
            "Préférer Vulkan",
            "FFlagDebugGraphicsPreferVulkan",
            "FFlagDebugGraphicsPreferVulkan"))
        rightColumn.addView(toggleCard)
        val stateCard = card()
        stateCard.addView(cardTitle(
            "● État des flags", "#D4AF37"))
        stateCard.addView(bodyText(
            "● Non vérifié : rien n a été" +
            " relu après écriture."))
        stateCard.addView(bodyText(
            "● Appliqué - relu vérifié :" +
            " fichier relu identique."))
        stateCard.addView(bodyText(
            "● Non appliqué / invalide :" +
            " aucune écriture confirmée."))
        stateCard.addView(bodyText(
            "▣ Sections : diagnostic, presets," +
            " éditeur, backup, profil," +
            " historique, journal."))
        leftColumn.addView(stateCard)
        val profileCard2 = card()
        profileCard2.addView(cardTitle(
            "★ Profils rapides", "#C62828"))
        FastFlags.presets.keys.forEach { name ->
            profileCard2.addView(
                neonButton(false, "#D4AF37")
                .apply {
                text = detailedText(
                    "★ " + name,
                    "Charger ce profil")
                setOnClickListener {
                    val flags =
                        FastFlags.presets[name]
                    if (flags != null) {
                        editor.setText(
                            FastFlags.toJson(flags))
                        markActivePreset(name)
                        refreshFlagTable()
                        setState(
                            "PROFIL CHARGÉ", name) } } }) }
        leftColumn.addView(profileCard2)
        val sliderCard = card()
        sliderCard.addView(cardTitle(
            "● Réglages fins", "#D4AF37"))
        val qualityLabel = bodyText(
            "Qualité FRM : 2 / 10")
        sliderCard.addView(qualityLabel)
        sliderCard.addView(SeekBar(this)
            .apply { max = 10; progress = 2
            setOnSeekBarChangeListener(
                object :
                SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(
                    b: SeekBar?, v: Int,
                    fromUser: Boolean) {
                    qualityLabel.text =
                        "Qualité FRM : " + v +
                        " / 10"
                    if (fromUser) try {
                        val m = FastFlags.parse(
                            editor.text.toString())
                            .toMutableMap()
                        m["DFIntDebugFRM" +
                            "QualityLevelOverride"] =
                            v.toString()
                        editor.setText(
                            FastFlags.toJson(m))
                        refreshFlagTable()
                        setState(
                            "MODIFIÉ - NON APPLIQUÉ",
                            "Qualité FRM " + v)
                    } catch (e: Exception) {} }
                override fun onStartTrackingTouch(
                    b: SeekBar?) {}
                override fun onStopTrackingTouch(
                    b: SeekBar?) {} }) })
        sliderCard.addView(bodyText(
            "Plus bas = plus de FPS," +
            " image plus simple."))
        rightColumn.addView(sliderCard)
        val tableCard = card()
        tableCard.addView(cardTitle(
            "▦ FastFlag editor - tableau",
            "#D4AF37"))
        flagTable = LinearLayout(this)
            .apply { orientation =
                LinearLayout.VERTICAL }
        tableCard.addView(flagTable)
        tableCard.addView(
            neonButton(false, "#D4AF37")
            .apply { text = detailedText(
                "↻ Actualiser le tableau",
                "Depuis l éditeur JSON")
            setOnClickListener {
                refreshFlagTable() } })
        rightColumn.addView(tableCard)
        val systemCard = card()
        systemCard.addView(cardTitle(
            "⚙ Diagnostic système",
            "#D4AF37"))
        systemView = monoText()
        systemCard.addView(systemView)
        sessionView = monoText()
        systemCard.addView(sessionView)
        systemCard.addView(
            neonButton(false, "#D4AF37")
            .apply { text = detailedText(
                "↻ Actualiser système",
                "RAM - batterie - température")
            setOnClickListener {
                refreshSystem() } })
        rightColumn.addView(systemCard)
        val modsCard = card()
        modsCard.addView(cardTitle(
            "● Mods & apparence", "#C62828"))
        listOf("Textures personnalisées",
            "Overlay FPS", "Thèmes avancés")
            .forEach { name ->
            val row = neonButton(false, "#D4AF37").apply { text = detailedText(name,
                "Actif en 1.2.0 - Ouvrir") }
                // ouvrir
            row.alpha = 1f
            row.isEnabled = true
            for (i in 0 until row.childCount) {
                row.getChildAt(i).isEnabled = true }
            row.setOnClickListener { when (name) { "Textures personnalisées" -> AdvancedMods.textureDialog(this, editor) { ok, msg -> setState(if (ok) "BOOST" else "INFO", msg) }; "Thèmes avancés" -> AdvancedMods.themeDialog(this); else -> { getSharedPreferences("aerstrap", MODE_PRIVATE).edit().putBoolean("overlay_fps", true).apply(); if (OverlayControls.canDraw(this)) OverlayControls.start(this) else OverlayControls.requestOverlay(this) } } }; modsCard.addView(row) }
        modsCard.addView(bodyText(
            "Actifs : textures allowlist, overlay honnête, thèmes." +
            " Touche un bouton pour ouvrir."))
        rightColumn.addView(modsCard)
        val settingsCard = card()
        settingsCard.addView(cardTitle(
            "⚙ Paramètres A21s recommandés",
            "#D4AF37"))
        settingsCard.addView(bodyText(
            "Bons choix par défaut :"
            + " Stable 60, qualité FRM 2."))
        fun setFlagOption(
            key: String, value: String,
            label: String) {
            try { val m = FastFlags.parse(
                editor.text.toString())
                .toMutableMap()
            m[key] = value
            editor.setText(FastFlags.toJson(m))
            refreshFlagTable()
            setState("MODIFIÉ - NON APPLIQUÉ",
                label) }
            catch (e: Exception) {
                setState("NON APPLIQUÉ - JSON",
                    label) } }
        listOf(
            Triple("FPS cible 30",
                "DFIntTaskSchedulerTargetFps",
                "30"),
            Triple("FPS cible 60 recommandé",
                "DFIntTaskSchedulerTargetFps",
                "60"),
            Triple("Qualité FRM 1 max FPS",
                "DFIntDebugFRMQualityLevelOverride",
                "1"),
            Triple("Qualité FRM 2 recommandé",
                "DFIntDebugFRMQualityLevelOverride",
                "2"),
            Triple("Qualité FRM 4 plus beau",
                "DFIntDebugFRMQualityLevelOverride",
                "4"))
            .forEach { (label, key, value) ->
            settingsCard.addView(
                neonButton(false, "#D4AF37")
                .apply { text = detailedText(
                    "● " + label,
                    key + " = " + value)
                setOnClickListener {
                    setFlagOption(key, value,
                        label) } }) }
        settingsCard.addView(
            neonButton(false, "#C62828")
            .apply { text = detailedText(
                "✓ Valider les flags",
                "Allowlist + valeurs")
            setOnClickListener { try {
                val v = FastFlags.validate(
                    FastFlags.parse(
                        editor.text.toString()))
                setState("VALIDATION",
                    v.summary()) }
                catch (e: Exception) {
                setState("VALIDATION",
                    "JSON invalide") } } })
        settingsCard.addView(
            neonButton(false, "#C62828")
            .apply { text = detailedText(
                "↩ Revenir Stable 60 A21s",
                "Choix par défaut sûr")
            setOnClickListener {
                val stable =
                    FastFlags.presets[
                        "Stable 60 A21s"]
                if (stable != null) {
                    editor.setText(
                        FastFlags.toJson(stable))
                    markActivePreset(
                        "Stable 60 A21s")
                    refreshFlagTable()
                    setState(
                        "PROFIL CHARGÉ",
                        "Stable 60 A21s") } } })
        leftColumn.addView(settingsCard)
        val shizukuCard = card()
        shizukuCard.addView(cardTitle(
            "⚿ Connexion Shizuku", "#D4AF37"))
        shizukuStateView = monoText()
        shizukuCard.addView(shizukuStateView)
        shizukuCard.addView(
            neonButton(true, "#C62828")
            .apply { text = detailedText(
                "⚿ CONNECTER SHIZUKU",
                "Installer - démarrer - autoriser")
            textSize = 20f; minHeight = dp(48)
            setOnClickListener {
                val d =
                    ShizukuBridge.diagnostic(
                        this@MainActivity)
                refreshShizukuState()
                when {
                    d.ready -> {
                        ShizukuBridge
                            .bindUserService(
                                this@MainActivity) {
                                service ->
                            runOnUiThread {
                                refreshShizukuState()
                                if (service != null) {
                                    setState(
                                        "SHIZUKU CONNECTÉ",
                                        "Service vérifié") }
                                else { setState(
                                    "SHIZUKU NON CONNECTÉ",
                                    "Service indisponible") } } } }
                    !d.installed -> {
                        setState(
                            "SHIZUKU ABSENT",
                            "Installe Shizuku officiel")
                        try { startActivity(Intent(
                            Intent.ACTION_VIEW,
                            android.net.Uri.parse(
                                "market://details?id="
                                + "moe.shizuku.privileged.api"))) }
                        catch (e: Exception) { } }
                    !d.active -> {
                        setState(
                            "SHIZUKU INACTIF",
                            "Ouvre Shizuku et Start")
                        val launch = packageManager
                            .getLaunchIntentForPackage(
                                "moe.shizuku.privileged.api")
                        if (launch != null) {
                            startActivity(launch) } }
                    else -> {
                        setState(
                            "PERMISSION SHIZUKU",
                            "Autorise AERstrap")
                        ShizukuBridge
                            .requestPermission() } } } })
        shizukuCard.addView(bodyText(
            "Guide : 1 Installer Shizuku officiel."
            + " 2 Ouvrir Shizuku, démarrer via"
            + " débogage sans fil. 3 Revenir ici,"
            + " CONNECTER SHIZUKU, autoriser."))
        shizukuCard.addView(
            neonButton(false, "#D4AF37")
            .apply { text = detailedText(
                "↻ Vérifier Shizuku",
                "Installé - actif - permission")
            setOnClickListener {
                refreshShizukuState()
                setState("SHIZUKU",
                    ShizukuBridge.diagnostic(
                        this@MainActivity)
                        .summary()) } })
        leftColumn.addView(shizukuCard)
        refreshShizukuState()
        val optionsCard = card()
        optionsCard.addView(cardTitle(
            "▦ Options allowlist complètes",
            "#D4AF37"))
        optionsCard.addView(bodyText(
            "Tous les flags autorisés."
            + " Touchez pour ajouter"
            + " la valeur par défaut."))
        FastFlags.presets.values.flatMap { it.keys }.toSet().sorted()
            .forEach { key ->
            val def = FastFlags.presets.values
                .firstNotNullOfOrNull { it[key] }
                ?: "true"
            optionsCard.addView(
                neonButton(false, "#D4AF37")
                .apply { text = detailedText(
                    "● " + key,
                    "Défaut : " + def)
                setOnClickListener { try {
                    val m = FastFlags.parse(
                        editor.text.toString())
                        .toMutableMap()
                    m[key] = def
                    editor.setText(
                        FastFlags.toJson(m))
                    refreshFlagTable()
                    setState(
                        "MODIFIÉ - NON APPLIQUÉ",
                        key) }
                    catch (e: Exception) {
                    setState(
                        "NON APPLIQUÉ - JSON",
                        key) } } }) }
        rightColumn.addView(optionsCard)
        pageCards["Home"] = listOf(trustCard, stateCard, diagCard, launchCard, shizukuCard, optionsCard, settingsCard, presetCard, profileCard2, toggleCard, sliderCard, tableCard, systemCard, modsCard, editorCard, backupCard, profileCard, historyCard, logCard)
        pageCards["Game"] = listOf(
            launchCard, presetCard,
            toggleCard, editorCard)
        pageCards["System"] = listOf(
            diagCard, backupCard,
            historyCard, logCard)
        pageCards["Mods"] = listOf(
            profileCard, toggleCard,
            historyCard, logCard)
        pageCards["FastFlags"] = listOf(
            presetCard, toggleCard,
            editorCard, backupCard)
        fun navBtn(label: String,
            page: String): Button {
            val b = neonButton(false,
                "#2A2A2A").apply {
                text = label; textSize = 15f
                minHeight = dp(48)
                setOnClickListener {
                    showPage(page) } }
            navButtons.getOrPut(page)
                { mutableListOf() }.add(b)
            return b }
        val sideRail = LinearLayout(this)
            .apply {
            orientation =
                LinearLayout.VERTICAL
            setBackgroundColor(c("#111111"))
            setPadding(dp(8), dp(12),
                dp(8), dp(12))
            layoutParams =
                LinearLayout.LayoutParams(
                dp(124),
                ViewGroup.LayoutParams.MATCH_PARENT)
            }
        sideRail.addView(bodyText("☰ EXPLORATEUR"))
        sideRail.addView(
            navBtn("⌂ Accueil", "Home"))
        sideRail.addView(
            navBtn("▶ Jeu", "Game"))
        sideRail.addView(
            navBtn("⚙ Système", "System"))
        sideRail.addView(
            navBtn("● Mods", "Mods"))
        sideRail.addView(
            navBtn("★ FastFlags", "FastFlags"))
        sideRail.addView(bodyText(
            "★ v1.2.0 - État honnête :" +
            " relu ou non vérifié."))
        val outer = LinearLayout(this).apply {
            orientation =
                LinearLayout.VERTICAL
            setBackgroundColor(c("#050505")) }
        val contentRow = LinearLayout(this)
            .apply {
            orientation =
                LinearLayout.HORIZONTAL
            layoutParams =
                LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0, 1f) }
        contentRow.addView(sideRail)
        contentRow.addView(ScrollView(this)
            .apply {
            setBackgroundColor(c("#050505"))
            isFillViewport = true
            addView(root)
            layoutParams =
                LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.MATCH_PARENT,
                1f) })
        val titleBar = LinearLayout(this)
            .apply { orientation =
                LinearLayout.HORIZONTAL
            setBackgroundColor(c("#1F1F1F"))
            setPadding(dp(12), dp(6),
                dp(12), dp(6)) }
        titleBar.addView(bodyText(
            "■ Fenêtre principale"
            + "  -  grand écran paysage"))
        titleBar.addView(bodyText("   "))
        listOf("—", "▢", "✕").forEach { sym ->
            val b = chip(sym, "#3A3A3A")
            b.alpha = 0.6f
            b.contentDescription =
                "Bouton fenêtre décoratif"
            titleBar.addView(b) }
        outer.addView(titleBar)
        outer.addView(contentRow)
        val bottomNav = LinearLayout(this)
            .apply {
            orientation =
                LinearLayout.HORIZONTAL
            setBackgroundColor(c("#111111"))
            setPadding(dp(8), dp(4),
                dp(8), dp(4)) }
        listOf("⌂ Home", "▶ Game",
            "System", "Mods").forEach { page ->
            val b = navBtn(page, page)
            b.layoutParams =
                LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f).apply {
                setMargins(dp(4), 0, dp(4), 0) }
            bottomNav.addView(b) }
        val taskbar = LinearLayout(this)
            .apply { orientation =
                LinearLayout.HORIZONTAL
            setBackgroundColor(c("#202020"))
            setPadding(dp(12), dp(4),
                dp(12), dp(4)) }
        taskbar.addView(chip(
            "▦ Démarrer", "#C62828"))
        taskbar.addView(chip(
            "● Prêt", "#D4AF37"))
        taskbar.addView(chip(
            "★ v1.2.0", "#3A3A3A"))
        outer.addView(taskbar)
        outer.addView(bottomNav)
        outer.addView(
            neonButton(true, "#C62828").apply {
            text = detailedText(
                "★ EXPLOSER LES PERFORMANCES",
                "Ultra Low-End - backup -" +
                " appliquer - relire - Roblox")
            textSize = 16f; minHeight = dp(48); setTextColor(c("#000000"))
            layoutParams =
                LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { setMargins(dp(16),
                    dp(8), dp(16), dp(14)) }
            setOnClickListener {
                explodePerformances() } })
        refreshFlagTable(); refreshSystem()
        showPage("Home"); AdvancedMods.install(this, leftColumn, editor) { ok, msg -> setState(if (ok) "BOOST" else "INFO", msg) }
        setContentView(outer); fun compactTree(v: View) { if (v is TextView) { val sp = v.textSize / resources.displayMetrics.scaledDensity; v.textSize = maxOf(10f, sp * 0.85f) }; v.setPadding((v.paddingLeft * 0.6f).toInt(), (v.paddingTop * 0.6f).toInt(), (v.paddingRight * 0.6f).toInt(), (v.paddingBottom * 0.6f).toInt()); if (v is Button) { v.minHeight = dp(36); v.minimumHeight = dp(36) }; if (v is EditText) { v.minLines = 5 }; val lp = v.layoutParams; if (lp is ViewGroup.MarginLayoutParams) { lp.topMargin = (lp.topMargin * 0.6f).toInt(); lp.bottomMargin = (lp.bottomMargin * 0.6f).toInt(); lp.leftMargin = (lp.leftMargin * 0.6f).toInt(); lp.rightMargin = (lp.rightMargin * 0.6f).toInt() }; if (v is ViewGroup) { for (i in 0 until v.childCount) compactTree(v.getChildAt(i)) } }; compactTree(outer); val topCard = card(); topCard.setPadding(dp(8), dp(6), dp(8), dp(6)); val cielRow = LinearLayout(this); cielRow.orientation = LinearLayout.HORIZONTAL; cielRow.gravity = Gravity.CENTER_VERTICAL; var updatingSwitch = false; val cielSwitch = Switch(this); cielSwitch.text = "☁ CIEL GRIS"; cielSwitch.textSize = 15f; cielSwitch.setTextColor(Color.WHITE); cielSwitch.typeface = Typeface.DEFAULT_BOLD; cielSwitch.isChecked = FastFlags.parse(editor.text.toString()).containsKey("FFlagDebugSkyGray"); cielSwitch.setOnCheckedChangeListener { _, on -> if (!updatingSwitch) { val m = FastFlags.parse(editor.text.toString()).toMutableMap(); if (on) { m["FFlagDebugSkyGray"] = "true"; markActivePreset("Ciel Gris") } else { m.remove("FFlagDebugSkyGray") }; editor.setText(FastFlags.toJson(m)); applyHybrid() } }; cielRow.addView(cielSwitch, LinearLayout.LayoutParams(0, dp(44), 1f)); val ultraBtn = neonButton(true, "#7C3AED"); ultraBtn.text = "Ultra"; ultraBtn.textSize = 13f; ultraBtn.setOnClickListener { editor.setText(FastFlags.toJson(FastFlags.presets["Ultra low-end"] ?: emptyMap())); markActivePreset("Ultra low-end"); updatingSwitch = true; cielSwitch.isChecked = true; updatingSwitch = false; applyHybrid() }; cielRow.addView(ultraBtn, LinearLayout.LayoutParams(dp(48), dp(40))); topCard.addView(cielRow); val quickRow = LinearLayout(this); quickRow.orientation = LinearLayout.HORIZONTAL; fun quick(label: String, action: () -> Unit): Button { val b = neonButton(false, "#2563EB"); b.text = label; b.textSize = 11f; b.minHeight = dp(36); b.minimumHeight = dp(36); b.setPadding(dp(4), 0, dp(4), 0); b.setOnClickListener { action() }; return b }; val overlayBtn = quick(if (OverlayControls.canDraw(this)) "Overlay ▶" else "Overlay: autoriser") { if (!OverlayControls.canDraw(this)) { OverlayControls.requestOverlay(this); setState("OVERLAY", "Autorise l'affichage par-dessus les autres applis, reviens ici, puis touche Overlay.") } else { if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 7); OverlayControls.start(this); setState("OVERLAY", "Overlay démarré : bulle AER flottante au-dessus des applis.") } }; quickRow.addView(overlayBtn, LinearLayout.LayoutParams(0, dp(38), 1f)); val battBtn = quick(if (OverlayControls.batteryExempt(this)) "Batterie ✓" else "Batterie: libérer") { OverlayControls.requestBattery(this); setState("BATTERIE", "Autorise AERstrap sans optimisation batterie pour éviter l'économie d'énergie.") }; quickRow.addView(battBtn, LinearLayout.LayoutParams(0, dp(38), 1f)); val stopBtn = quick("Overlay ✕") { OverlayControls.stop(this) }; quickRow.addView(stopBtn, LinearLayout.LayoutParams(dp(48), dp(38))); topCard.addView(quickRow); val topParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT); topParams.topMargin = dp(6); topParams.bottomMargin = dp(6); topCard.layoutParams = topParams; leftColumn.addView(topCard, 1); if (OverlayControls.canDraw(this)) OverlayControls.start(this)
        refreshDiagnostic()
    }

    override fun onResume() {
        super.onResume()
        refreshShizukuState()
        try { if (::flagTable.isInitialized) {
            refreshFlagTable() } }
        catch (e: Exception) { }
        try { if (::systemView.isInitialized) {
            refreshSystem() } }
        catch (e: Exception) { }
        if (::diagnosticView.isInitialized) {
            refreshDiagnostic()
        }
    }

    private fun refreshDiagnostic() {
        val summary = ShizukuBridge.diagnostic(this).summary()
        diagnosticView.text = summary
        val ok = summary.contains("autorise", true) || summary.contains("pret", true) || summary.contains("actif", true)
        diagnosticView.setTextColor(c(if (ok) "#FFD54F" else "#FFD54F"))
    }

    private fun applyHybrid(onVerified: ((Boolean) -> Unit)? = null) {
        val flags = try {
            FastFlags.parse(editor.text.toString())
        } catch (e: Exception) {
            log.text = "Erreur JSON: " + e.message; setState("NON APPLIQUE - JSON", e.message ?: "JSON invalide", "#FF5252"); onVerified?.invoke(false)
            return
        }
        val validation = FastFlags.validate(flags)
        if (!validation.valid) {
            log.text = validation.summary() + "\nApplication refusée."; setState("NON APPLIQUE - INVALIDE", validation.summary(), "#FF5252"); onVerified?.invoke(false)
            return
        }
        val json = FastFlags.toJson(flags)
        val diagnostic = ShizukuBridge.diagnostic(this)
        if (!diagnostic.ready) {
            log.text = validation.summary() + "\n" +
                diagnostic.summary() + "\n" + exportLocal(json); setState("NON VERIFIE - SHIZUKU", diagnostic.summary(), "#FF5252"); onVerified?.invoke(false)
            return
        }
        log.text = validation.summary() + "\nConnexion au UserService..."
        val started = ShizukuBridge.bindUserService(this) { service ->
            if (service == null) {
                runOnUiThread {
                    log.text = "UserService indisponible.\n" + exportLocal(json)
                }
            } else {
                Thread {
                    val backupNote = try {
                        val before = service.readClientAppSettings()
                        if (before.isNullOrBlank() || before.startsWith("ERREUR")) "Sauvegarde auto: aucune (lecture impossible)"
                        else "Sauvegarde auto: " + store.saveBackup(before).name
                    } catch (e: Exception) { "Sauvegarde auto impossible: " + e.message }
                    val result = try {
                        service.writeClientAppSettings(json)
                    } catch (e: Exception) {
                        "ERREUR: " + e.message
                    }
                    val reread = try { service.readClientAppSettings() } catch (e: Exception) { null }
                    val verified = try { FastFlags.parse(reread ?: "") == flags } catch (e: Exception) { false }
                    runOnUiThread {
                        log.text = validation.summary() +
                            "\n" + backupNote + "\nAppliquer via UserService : " + result
                    setState(if (verified) "APPLIQUE - RELU VERIFIE" else "APPLIQUE - NON VERIFIE", result, if (verified) "#FFD54F" else "#FF5252")
                    record("★ Appliquer", if (verified) "relu verifie" else "non verifie")
                    onVerified?.invoke(verified)
                    }
                }.start()
            }
        }
        if (!started) {
            log.text = "Bind UserService refusé.\n" + exportLocal(json)
        }
    }

    private fun exportLocal(json: String): String {
        return try {
            val dir = File(getExternalFilesDir(null), "ClientSettings")
            dir.mkdirs()
            val file = File(dir, "ClientAppSettings.json")
            file.writeText(json)
            "Export local (hybride) : " + file.absolutePath
        } catch (e: Exception) {
            "ERREUR export local: " + e.message
        }
    }

    private fun readCurrent() {
        val expected = try {
            FastFlags.parse(editor.text.toString())
        } catch (e: Exception) {
            log.text = "Erreur JSON éditeur: " + e.message
            return
        }
        val diagnostic = ShizukuBridge.diagnostic(this)
        if (!diagnostic.ready) {
            log.text = RobloxCheck.status(this).summary() + "\n" +
                diagnostic.summary() +
                "\nLecture impossible sans Shizuku prêt."
            return
        }
        log.text = "Lecture via UserService..."
        ShizukuBridge.bindUserService(this) { service ->
            if (service == null) {
                runOnUiThread { log.text = "UserService indisponible." }
            } else {
                Thread {
                    val current = try {
                        service.readClientAppSettings()
                    } catch (e: Exception) {
                        "ERREUR: " + e.message
                    }
                    val message = if (current.isBlank()) {
                        "ClientAppSettings actuel : absent ou vide"
                    } else if (current.startsWith("ERREUR")) {
                        current
                    } else {
                        try {
                            val actual = FastFlags.parse(current)
                            RobloxCheck.compareMaps(expected, actual).summary() +
                                "\n--- Actuel ---\n" + current
                        } catch (e: Exception) {
                            "Actuel illisible: " + e.message +
                                "\n" + current
                        }
                    }
                    runOnUiThread { log.text = message }
                }.start()
            }
        }
    }

    private fun runBenchmarks() {
        val flags = try {
            FastFlags.parse(editor.text.toString())
        } catch (e: Exception) {
            log.text = "Erreur JSON: " + e.message
            return
        }
        log.text = "Benchmarks en cours..."
        Thread {
            val text = try {
                "Benchmarks (" + flags.size + " flags)\n" +
                    Benchmarks.summary(Benchmarks.runAll(flags))
            } catch (e: Exception) {
                "ERREUR benchmarks: " + e.message
            }
            runOnUiThread { log.text = text }
        }.start()
    }


    // ---- Theme sombre neon (refonte UI, fonctions inchangees) ----
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun c(hex: String): Int = Color.parseColor(hex)
    private fun rounded(fill: String, stroke: String, radius: Int): GradientDrawable =
        GradientDrawable().apply { setColor(c(fill)); setStroke(dp(1), c(stroke)); cornerRadius = dp(radius).toFloat() }
    private fun gradient(): GradientDrawable = GradientDrawable(
        GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(c("#C62828"), c("#7F1D1D"), c("#D4AF37"))
    ).apply { cornerRadius = dp(14).toFloat() }
    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded("#171717", "#6B5A2E", 18)
        setPadding(dp(16), dp(16), dp(16), dp(16))
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { bottomMargin = dp(14) }
        elevation = dp(4).toFloat()
    }
    private fun cardTitle(text: String, accent: String = "#D4AF37"): TextView = TextView(this).apply {
        this.text = text; textSize = 18f; setTextColor(c("#FFFFFF"))
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setPadding(0, 0, 0, dp(4))
        background = rounded("#1A0D0D", accent, 10)
        setPadding(dp(12), dp(8), dp(12), dp(8))
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { bottomMargin = dp(10) }
    }
    private fun bodyText(text: String): TextView = TextView(this).apply {
        this.text = text; textSize = 15f; setTextColor(c("#E8DCC0")); setLineSpacing(0f, 1.25f)
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { bottomMargin = dp(8) }
    }
    private fun monoText(): TextView = TextView(this).apply {
        textSize = 14f; setTextColor(c("#FFE9A8")); typeface = Typeface.MONOSPACE; setLineSpacing(0f, 1.3f)
        background = rounded("#0D0606", "#6B5A2E", 12); setPadding(dp(12), dp(12), dp(12), dp(12))
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { bottomMargin = dp(8) }
    }
    private fun chip(text: String, accent: String): TextView = TextView(this).apply {
        this.text = text; textSize = 13f; maxLines = 1; ellipsize = TextUtils.TruncateAt.END; setTextColor(c(accent))
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        background = rounded("#1A0D0D", accent, 20); setPadding(dp(12), dp(5), dp(12), dp(5))
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { rightMargin = dp(8) }
    }
    private fun neonButton(primary: Boolean = false, accent: String = "#D4AF37"): Button = Button(this).apply {
        isAllCaps = false; textSize = 17f; minHeight = dp(68); gravity = Gravity.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setTextColor(c(if (primary || accent == "#C62828" || accent == "#FF5252") "#FFFFFF" else "#140A00"))
        background = if (primary) gradient() else rounded(accent, accent, 14)
        maxLines = 3; ellipsize = TextUtils.TruncateAt.END
        setPadding(dp(10), dp(6), dp(10), dp(6))
        stateListAnimator = null; elevation = dp(3).toFloat()
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { topMargin = dp(8) }
    }

    private fun detailedText(title: String, subtitle: String): CharSequence {
        val full = title + "\n" + subtitle
        return SpannableString(full).apply {
            setSpan(RelativeSizeSpan(0.72f), title.length + 1, full.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }
    private fun setState(badge: String, detail: String, color: String = "#D4AF37") {
        runOnUiThread {
            if (::stateBadge.isInitialized) {
                stateBadge.text = "● " + badge; stateBadge.setTextColor(c(color))
                stateBadge.background = rounded("#1A0D0D", color, 20)
            }
            if (::lastResultView.isInitialized) lastResultView.text = "Dernier resultat : " + detail
        }
    }
    private fun markActivePreset(activeName: String) {
        presetButtons.forEach { (name, pair) ->
            val btn = pair.first
            if (name == activeName) { btn.background = rounded("#D4AF37", "#D4AF37", 14); btn.setTextColor(c("#140A00")); btn.text = "● ACTIF - " + pair.second }
            else { btn.background = rounded("#C62828", "#C62828", 14); btn.setTextColor(c("#FFFFFF")); btn.text = pair.second }
        }
    }
    private fun explodePerformances() {
        val flags =
            FastFlags.presets["Ultra low-end"]
        if (flags == null) {
            setState("ULTRA INTROUVABLE",
                "Preset absent", "#FF5252")
            return }
        editor.setText(
            FastFlags.toJson(flags))
        markActivePreset("Ultra low-end")
        setState("ULTRA LOW-END - APPLICATION",
            "Backup, ecriture, relecture")
        record("Exploser les performances",
            "Ultra low-end " + flags.size)
        applyHybrid { verified ->
            if (verified) openRoblox()
            else setState(
                "NON VERIFIE - ROBLOX NON OUVERT",
                "Relecture non confirmee",
                "#FF5252") }
    }
    private fun openRoblox() {
        val intent = packageManager
            .getLaunchIntentForPackage(
                "com.roblox.client")
        if (intent == null) {
            setState("ROBLOX INTROUVABLE",
                "com.roblox.client absent",
                "#FF5252")
            showLog("Roblox officiel introuvable.")
            return }
        intent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        setState("ROBLOX OUVERT",
            "Ultra applique et relu", "#FFD54F")
        record("Roblox", "ouvert apres Ultra")
    }
    private fun showPage(page: String) {
        val visible =
            pageCards[page] ?: return
        pageCards.values.flatten()
            .distinct().forEach {
            it.visibility =
                if (it in visible)
                    View.VISIBLE else View.GONE }
        navButtons.forEach { (name, btns) ->
            btns.forEach { btn ->
                val active = name == page
                btn.background = rounded(
                    if (active) "#D4AF37"
                    else "#2A2A2A",
                    if (active) "#D4AF37"
                    else "#6B5A2E", 12)
                btn.setTextColor(c(
                    if (active) "#171717"
                    else "#F5EFE0")) } }
    }
    private fun toggleRow(
        title: String, desc: String,
        flag: String): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation =
                LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(
                "#1F1F1F", "#6B5A2E", 12)
            setPadding(dp(12), dp(10),
                dp(12), dp(10))
            layoutParams =
                LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { topMargin = dp(8) } }
        val texts = LinearLayout(this).apply {
            orientation =
                LinearLayout.VERTICAL
            layoutParams =
                LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT,
                1f) }
        texts.addView(bodyText(title))
        texts.addView(bodyText(desc))
        row.addView(texts)
        row.addView(Switch(this).apply {
            setOnCheckedChangeListener { _, on ->
                try {
                    val flags = FastFlags.parse(
                        editor.text.toString())
                        .toMutableMap()
                    if (on) flags[flag] = "true"
                    else flags.remove(flag)
                    editor.setText(
                        FastFlags.toJson(flags))
                    setState(
                        "MODIFIÉ - NON APPLIQUÉ",
                        title + " " +
                        if (on) "activé" else "retiré")
                } catch (e: Exception) {
                    setState("JSON INVALIDE",
                        e.message ?: "", "#FF5252")
                } } })
        return row
    }
    private fun refreshFlagTable() {
        if (!::flagTable.isInitialized)
            return
        flagTable.removeAllViews()
        val flags = try { FastFlags.parse(
            editor.text.toString()) }
            catch (e: Exception) {
                flagTable.addView(bodyText(
                    "⚠ JSON invalide"))
                return }
        if (flags.isEmpty())
            flagTable.addView(bodyText(
                "Aucun flag."))
        flags.toSortedMap().forEach { (k, v) ->
            val row = LinearLayout(this)
                .apply { orientation =
                    LinearLayout.HORIZONTAL
                    gravity =
                        Gravity.CENTER_VERTICAL
                    background = rounded(
                        "#1F1F1F", "#6B5A2E", 10)
                    setPadding(dp(10), dp(6),
                        dp(10), dp(6)) }
            row.addView(bodyText(
                "● " + k).apply {
                layoutParams =
                    LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    2f) })
            row.addView(chip(v, "#D4AF37"))
            row.addView(
                neonButton(false, "#C62828")
                .apply { text = "✕"
                    minHeight = dp(40)
                    layoutParams =
                        LinearLayout.LayoutParams(
                        dp(52),
                        ViewGroup.LayoutParams.WRAP_CONTENT)
                    setOnClickListener {
                        val m = flags.toMutableMap()
                        m.remove(k)
                        editor.setText(
                            FastFlags.toJson(m))
                        refreshFlagTable()
                        setState(
                            "MODIFIÉ - NON APPLIQUÉ",
                            k + " retiré") } })
            flagTable.addView(row) }
    }
    private fun refreshShizukuState() {
        if (!::shizukuStateView.isInitialized) return
        val d = ShizukuBridge.diagnostic(this)
        fun mark(ok: Boolean) = if (ok) "✓" else "✕"
        shizukuStateView.text = listOf(
            mark(d.installed) + " Installé",
            mark(d.active) + " Actif",
            mark(d.permissionGranted)
                + " Permission accordée",
            mark(d.ready) + " Connecté")
            .joinToString(10.toChar().toString()) }
    private fun refreshSystem() {
        if (!::systemView.isInitialized)
            return
        val am = getSystemService(
            Context.ACTIVITY_SERVICE)
            as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val freeMb = mi.availMem / 1048576
        val totalMb = mi.totalMem / 1048576
        val bm = getSystemService(
            Context.BATTERY_SERVICE)
            as BatteryManager
        val pct = bm.getIntProperty(
            BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val intent = registerReceiver(null,
            IntentFilter(
                Intent.ACTION_BATTERY_CHANGED))
        val temp = (intent?.getIntExtra(
            BatteryManager.EXTRA_TEMPERATURE, 0)
            ?: 0) / 10.0
        systemView.text = listOf(
            "RAM libre : " + freeMb,
            "RAM totale : " + totalMb,
            "Batterie : " + pct + " %",
            "Temp. batterie : " + temp +
                " C")
            .joinToString(10.toChar().toString())
        if (::sessionView.isInitialized)
            sessionView.text = listOf(
                "Session en cours",
                "Sauvegardes : " +
                    store.listBackups().size,
                "Historique : " +
                    store.history(100).size +
                    " entrees")
                .joinToString(10.toChar().toString())
    }
    private fun sectionTitle(text: String): TextView = TextView(this).apply {
        this.text = text; textSize = 18f; setPadding(0, 28, 0, 8)
    }

    private fun record(action: String, detail: String) {
        try { store.appendHistory(action, detail) } catch (_: Exception) { }
        runOnUiThread { if (::historyView.isInitialized) refreshStoreViews() }
    }

    private fun refreshStoreViews() {
        val backups = store.listBackups()
        backupView.text = if (backups.isEmpty()) "Aucune sauvegarde locale. Une sauvegarde est aussi creee automatiquement avant chaque application."
            else backups.size.toString() + " sauvegarde(s) locale(s). Derniere : " + backups.first().name + " (" + backups.first().length() + " octets)"
        val lines = store.history()
        historyView.text = if (lines.isEmpty()) "Aucun historique pour le moment." else lines.joinToString(10.toChar().toString())
    }

    private fun showLog(message: String) { runOnUiThread { log.text = message } }

    private fun backupCurrent() {
        ShizukuBridge.bindUserService(this) { service ->
            if (service == null) { showLog("Sauvegarde impossible : UserService Shizuku indisponible."); record("Sauvegarde", "echec UserService indisponible") }
            else Thread {
                try {
                    val current = service.readClientAppSettings()
                    if (current.isNullOrBlank() || current.startsWith("ERREUR")) throw IllegalStateException(current ?: "lecture vide")
                    val file = store.saveBackup(current)
                    showLog("Sauvegarde creee : " + file.name + " (" + file.length() + " octets)")
                    record("Sauvegarde", file.name)
                } catch (e: Exception) { showLog("Sauvegarde impossible : " + e.message); record("Sauvegarde", "echec " + e.message) }
            }.start()
        }
    }

    private fun restoreLatest() {
        val backup = store.latestBackup()
        if (backup == null) { log.text = "Aucune sauvegarde a restaurer."; return }
        val raw = try { backup.readText() } catch (e: Exception) { log.text = "Sauvegarde illisible : " + e.message; return }
        ShizukuBridge.bindUserService(this) { service ->
            if (service == null) { showLog("Restauration impossible : UserService Shizuku indisponible."); record("Restauration", "echec UserService indisponible") }
            else Thread {
                try {
                    val before = service.readClientAppSettings()
                    val safety = if (!before.isNullOrBlank() && !before.startsWith("ERREUR")) store.saveBackup(before).name else "aucune"
                    val result = service.writeClientAppSettings(raw)
                    val after = service.readClientAppSettings()
                    val verified = try { FastFlags.parse(raw) == FastFlags.parse(after ?: "") } catch (_: Exception) { raw.trim() == (after ?: "").trim() }
                    showLog("Restauration de " + backup.name + "\nSauvegarde de securite : " + safety + "\nEcriture : " + result + "\nVerification relecture : " + if (verified) "OK, contenu identique" else "ECHEC, contenu different")
                    record("Restauration", backup.name + if (verified) " verifiee" else " NON verifiee")
                } catch (e: Exception) { showLog("Restauration impossible : " + e.message); record("Restauration", "echec " + e.message) }
            }.start()
        }
    }

    private fun exportProfile() {
        try {
            val flags = FastFlags.parse(editor.text.toString())
            pendingProfileJson = ProfileCodec.encode("Profil AERstrap", flags, System.currentTimeMillis())
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE); type = "application/json"
                putExtra(Intent.EXTRA_TITLE, "aerstrap-profil.json")
            }
            startActivityForResult(intent, 4101)
        } catch (e: Exception) { log.text = "Export impossible : " + e.message; record("Export profil", "echec " + e.message) }
    }

    private fun importProfile() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/json", "text/plain"))
        }
        startActivityForResult(intent, 4102)
    }

    @Deprecated("Resultats SAF")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri: Uri = data?.data ?: return
        if (resultCode != RESULT_OK) return
        try {
            if (requestCode == 4101) {
                val json = pendingProfileJson ?: throw IllegalStateException("aucun profil en attente")
                contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) } ?: throw IllegalStateException("flux de sortie absent")
                log.text = "Profil exporte vers " + uri
                record("Export profil", uri.toString())
            } else if (requestCode == 4102) {
                val text = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: throw IllegalStateException("flux d'entree absent")
                val profile = ProfileCodec.decode(text)
                editor.setText(FastFlags.toJson(profile.flags))
                log.text = "Profil importe : " + profile.name + " (" + profile.flags.size + " flag(s)). Verifiez puis Appliquer."
                record("Import profil", profile.name + " (" + profile.flags.size + " flags)")
            }
        } catch (e: Exception) { log.text = "Operation profil impossible : " + e.message; record("Profil", "echec " + e.message) }
    }
}
