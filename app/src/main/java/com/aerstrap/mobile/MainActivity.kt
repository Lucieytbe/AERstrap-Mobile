package com.aerstrap.mobile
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
            setPadding(dp(16), dp(18), dp(16), dp(24))
        }
        val leftColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(7) } }
        val rightColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(7) } }
        root.addView(leftColumn); root.addView(rightColumn)
        // En-tete
        val header = card().apply { background = gradient() }
        header.addView(TextView(this).apply { text = "ROYAL BOOST FPS"; textSize = 27f; setTextColor(c("#FFFFFF")); typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) })
        header.addView(TextView(this).apply { text = "FastFlags Roblox - Shizuku - paysage 16:9"; textSize = 14f; setTextColor(c("#FFF3D6")); setPadding(0, dp(2), 0, dp(12)) })
        val chips = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        chips.addView(chip("v0.4.0", "#FFFFFF")); chips.addView(chip("ROYAL BOOST", "#FFFFFF")); chips.addView(chip("16:9", "#FFFFFF"))
        header.addView(chips)
        stateBadge = chip("ETAT : NON VERIFIE", "#FFC400").apply { layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) } }
        header.addView(stateBadge)
        lastResultView = TextView(this).apply { text = "Dernier resultat : aucun"; textSize = 13f; setTextColor(c("#FFF3D6")); setPadding(0, dp(8), 0, 0) }
        header.addView(lastResultView)
        leftColumn.addView(header)
        // Diagnostic
        val diagCard = card(); diagCard.addView(cardTitle("DIAGNOSTIC", "#FFD54F"))
        diagnosticView = monoText(); diagCard.addView(diagnosticView)
        diagCard.addView(neonButton(true, "#FFD54F").apply { text = detailedText("Actualiser le diagnostic", "Shizuku - Roblox - appareil"); setOnClickListener { refreshDiagnostic() } })
        diagCard.addView(neonButton(false, "#FFD54F").apply { text = detailedText("Demander la permission Shizuku", "Autoriser l ecriture ClientAppSettings"); setOnClickListener { ShizukuBridge.requestPermission(); refreshDiagnostic() } })
        leftColumn.addView(diagCard)
        // Presets
        val presetCard = card(); presetCard.addView(cardTitle("1 - PRESETS", "#FF2A2A"))
        presetCard.addView(bodyText("Test Ciel Gris = 1 seul flag (FFlagDebugSkyGray), pour verifier si Roblox applique les flags sans autre changement."))
        editor = EditText(this).apply {
            minLines = 10; gravity = Gravity.TOP; textSize = 13.5f; typeface = Typeface.MONOSPACE
            setTextColor(c("#FFE9A8")); setHintTextColor(c("#9A7B4F")); hint = "{ }"
            background = rounded("#0D0606", "#8A6D1F", 12); setPadding(dp(12), dp(12), dp(12), dp(12))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        FastFlags.presets.forEach { entry ->
            val name = entry.key; val flags = entry.value
            val presetBtn = neonButton(name.contains("Ciel Gris"), "#FF2A2A").apply {
                text = detailedText(name + " - " + flags.size + " flag(s)", flags.entries.joinToString(", ") { it.key + "=" + it.value }.take(110))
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
        val editorCard = card(); editorCard.addView(cardTitle("2 - EDITEUR JSON", "#FFC400"))
        editor.setText(FastFlags.toJson(FastFlags.presets.getValue("Stable 60 A21s")))
        editorCard.addView(editor)
        editorCard.addView(neonButton(false, "#FFC400").apply { text = detailedText("Valider JSON / allowlist", "Controle flags avant application"); setOnClickListener {
            try { val flags = FastFlags.parse(editor.text.toString()); log.text = FastFlags.validate(flags).summary() }
            catch (e: Exception) { log.text = "JSON invalide : " + e.message }
        } })
        editorCard.addView(neonButton(true, "#FFC400").apply { text = detailedText("Appliquer", "Sauvegarde auto - ecriture - relecture"); setOnClickListener { applyHybrid() } })
        editorCard.addView(neonButton(false, "#FFC400").apply { text = detailedText("Verifier Roblox installe", "Package officiel com.roblox.client"); setOnClickListener {
            log.text = RobloxCheck.status(this@MainActivity).summary() + "\n" + ShizukuBridge.diagnostic(this@MainActivity).summary()
            refreshDiagnostic()
        } })
        editorCard.addView(neonButton(false, "#FFC400").apply { text = detailedText("Lire ClientAppSettings actuel", "Relu depuis Roblox, sans modifier"); setOnClickListener { readCurrent() } })
        editorCard.addView(neonButton(false, "#FFC400").apply { text = detailedText("Benchmarks", "CPU - memoire - stockage"); setOnClickListener { runBenchmarks() } })
        rightColumn.addView(editorCard)
        // Sauvegarde
        val backupCard = card(); backupCard.addView(cardTitle("3 - SAUVEGARDE / RESTAURATION", "#FFD54F"))
        backupView = bodyText(""); backupCard.addView(backupView)
        backupCard.addView(neonButton(true, "#FFD54F").apply { text = detailedText("Sauvegarder ClientAppSettings", "Copie locale datee, 10 max"); setOnClickListener { backupCurrent() } })
        backupCard.addView(neonButton(false, "#FFD54F").apply { text = detailedText("Restaurer la derniere sauvegarde", "Sauvegarde de securite puis relecture"); setOnClickListener { restoreLatest() } })
        rightColumn.addView(backupCard)
        // Profil
        val profileCard = card(); profileCard.addView(cardTitle("4 - PROFIL IMPORT / EXPORT", "#FF5252"))
        profileCard.addView(bodyText("Profil JSON aerstrap-profile v1. Les flags hors allowlist sont refuses a l'import."))
        profileCard.addView(neonButton(false, "#FF5252").apply { text = detailedText("Exporter le profil (JSON)", "Format aerstrap-profile v1"); setOnClickListener { exportProfile() } })
        profileCard.addView(neonButton(false, "#FF5252").apply { text = detailedText("Importer un profil (JSON)", "Hors allowlist refuse"); setOnClickListener { importProfile() } })
        rightColumn.addView(profileCard)
        // Historique
        val historyCard = card(); historyCard.addView(cardTitle("5 - HISTORIQUE LOCAL", "#FFC400"))
        historyView = monoText(); historyCard.addView(historyView)
        historyCard.addView(neonButton(false, "#FFC400").apply { text = detailedText("Effacer l historique", "Journal local uniquement"); setOnClickListener { store.clearHistory(); refreshStoreViews() } })
        rightColumn.addView(historyCard)
        // Journal
        val logCard = card(); logCard.addView(cardTitle("JOURNAL", "#FFC400"))
        log = monoText(); log.text = "Pret. Choisis un preset, valide, puis Appliquer."; logCard.addView(log)
        rightColumn.addView(logCard)
        refreshStoreViews()
        refreshDiagnostic()
        val outer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(c("#050505")) }
        outer.addView(ScrollView(this).apply { setBackgroundColor(c("#050505")); isFillViewport = true; addView(root); layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f) })
        outer.addView(neonButton(true).apply {
            text = detailedText("EXPLOSER LES PERFORMANCES", "Ultra Low-End - backup - appliquer - relire - ouvrir Roblox")
            textSize = 20f; minHeight = dp(76)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { setMargins(dp(16), dp(8), dp(16), dp(14)) }
            setOnClickListener { explodePerformances() }
        })
        setContentView(outer)
        refreshDiagnostic()
    }

    override fun onResume() {
        super.onResume()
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
                    record("Appliquer", if (verified) "relu verifie" else "non verifie")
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
        GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(c("#FF1744"), c("#B71C1C"), c("#FFC400"))
    ).apply { cornerRadius = dp(14).toFloat() }
    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded("#160B0B", "#8A6D1F", 18)
        setPadding(dp(16), dp(16), dp(16), dp(16))
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { bottomMargin = dp(14) }
        elevation = dp(4).toFloat()
    }
    private fun cardTitle(text: String, accent: String = "#FFC400"): TextView = TextView(this).apply {
        this.text = text; textSize = 17f; setTextColor(c("#FFFFFF"))
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setPadding(0, 0, 0, dp(4))
        background = rounded("#1A0D0D", accent, 10)
        setPadding(dp(12), dp(8), dp(12), dp(8))
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { bottomMargin = dp(10) }
    }
    private fun bodyText(text: String): TextView = TextView(this).apply {
        this.text = text; textSize = 14f; setTextColor(c("#E8DCC0")); setLineSpacing(0f, 1.25f)
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { bottomMargin = dp(8) }
    }
    private fun monoText(): TextView = TextView(this).apply {
        textSize = 13.5f; setTextColor(c("#FFE9A8")); typeface = Typeface.MONOSPACE; setLineSpacing(0f, 1.3f)
        background = rounded("#0D0606", "#8A6D1F", 12); setPadding(dp(12), dp(12), dp(12), dp(12))
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { bottomMargin = dp(8) }
    }
    private fun chip(text: String, accent: String): TextView = TextView(this).apply {
        this.text = text; textSize = 12f; setTextColor(c(accent))
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        background = rounded("#1A0D0D", accent, 20); setPadding(dp(12), dp(5), dp(12), dp(5))
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { rightMargin = dp(8) }
    }
    private fun neonButton(primary: Boolean = false, accent: String = "#FFC400"): Button = Button(this).apply {
        isAllCaps = false; textSize = 15f; minHeight = dp(54); gravity = Gravity.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        setTextColor(c(if (primary || accent == "#FF2A2A" || accent == "#FF5252") "#FFFFFF" else "#140A00"))
        background = if (primary) gradient() else rounded(accent, accent, 14)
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
    private fun setState(badge: String, detail: String, color: String = "#FFC400") {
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
            if (name == activeName) { btn.background = rounded("#FFC400", "#FFC400", 14); btn.setTextColor(c("#140A00")); btn.text = "● ACTIF - " + pair.second }
            else { btn.background = rounded("#FF2A2A", "#FF2A2A", 14); btn.setTextColor(c("#FFFFFF")); btn.text = pair.second }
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
        historyView.text = if (lines.isEmpty()) "Aucun historique pour le moment." else lines.joinToString("\n")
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
