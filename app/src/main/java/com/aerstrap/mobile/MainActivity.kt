package com.aerstrap.mobile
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
    private lateinit var diagnosticView: TextView
    private lateinit var editor: EditText
    private lateinit var log: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = LocalStore(filesDir)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }

        root.addView(TextView(this).apply {
            text = "AERstrap Mobile"
            textSize = 24f
        })

        diagnosticView = TextView(this)
        root.addView(diagnosticView)

        root.addView(Button(this).apply {
            text = "Actualiser le diagnostic Shizuku"
            setOnClickListener { refreshDiagnostic() }
        })

        root.addView(Button(this).apply {
            text = "Demander la permission Shizuku"
            setOnClickListener {
                ShizukuBridge.requestPermission()
                refreshDiagnostic()
            }
        })

        editor = EditText(this).apply {
            minLines = 10
            setText(FastFlags.toJson(FastFlags.presets["Stable 60 A21s"]!!))
        }

        root.addView(sectionTitle("1. Choisir un preset"))
        root.addView(TextView(this).apply { text = "Test Ciel Gris = 1 seul flag (FFlagDebugSkyGray), pour verifier si Roblox applique les flags sans autre changement." })
        FastFlags.presets.forEach { entry ->
            val name = entry.key
            val flags = entry.value
            root.addView(Button(this).apply {
                text = name
                setOnClickListener {
                    editor.setText(FastFlags.toJson(flags))
                        record("Preset", name + " (" + flags.size + " flag(s))")
                }
            })
        }

        root.addView(editor)

        log = TextView(this)

        root.addView(Button(this).apply {
            text = "Vérifier les FastFlags"
            setOnClickListener {
                log.text = try {
                    val flags = FastFlags.parse(editor.text.toString())
                    FastFlags.validate(flags).summary() + "\n" +
                        FastFlags.check(flags).joinToString("\n")
                } catch (e: Exception) {
                    "Erreur JSON: " + e.message
                }
            }
        })

        root.addView(Button(this).apply {
            text = "Appliquer (hybride)"
            setOnClickListener { applyHybrid() }
        })

        root.addView(Button(this).apply {
            text = "Vérifier Roblox"
            setOnClickListener {
                log.text = RobloxCheck.status(this@MainActivity).summary() +
                    "\n" + ShizukuBridge.diagnostic(this@MainActivity).summary()
            }
        })

        root.addView(Button(this).apply {
            text = "Lire ClientAppSettings actuel"
            setOnClickListener { readCurrent() }
        })

        root.addView(Button(this).apply {
            text = "Benchmarks"
            setOnClickListener { runBenchmarks() }
        })

        root.addView(sectionTitle("2. Sauvegarde et restauration ClientAppSettings"))
        backupView = TextView(this); root.addView(backupView)
        root.addView(Button(this).apply { text = "Sauvegarder ClientAppSettings actuel"; setOnClickListener { backupCurrent() } })
        root.addView(Button(this).apply { text = "Restaurer la derniere sauvegarde (verification)"; setOnClickListener { restoreLatest() } })
        root.addView(sectionTitle("3. Profil : import / export"))
        root.addView(Button(this).apply { text = "Exporter le profil (JSON)"; setOnClickListener { exportProfile() } })
        root.addView(Button(this).apply { text = "Importer un profil (JSON)"; setOnClickListener { importProfile() } })
        root.addView(sectionTitle("4. Historique local"))
        historyView = TextView(this); root.addView(historyView)
        root.addView(Button(this).apply { text = "Effacer l'historique"; setOnClickListener { store.clearHistory(); refreshStoreViews() } })
        root.addView(sectionTitle("Journal"))
        root.addView(log)
        refreshStoreViews()

        setContentView(ScrollView(this).apply { addView(root) })
        refreshDiagnostic()
    }

    override fun onResume() {
        super.onResume()
        if (::diagnosticView.isInitialized) {
            refreshDiagnostic()
        }
    }

    private fun refreshDiagnostic() {
        diagnosticView.text = ShizukuBridge.diagnostic(this).summary()
    }

    private fun applyHybrid() {
        val flags = try {
            FastFlags.parse(editor.text.toString())
        } catch (e: Exception) {
            log.text = "Erreur JSON: " + e.message
            return
        }
        val validation = FastFlags.validate(flags)
        if (!validation.valid) {
            log.text = validation.summary() + "\nApplication refusée."
            return
        }
        val json = FastFlags.toJson(flags)
        val diagnostic = ShizukuBridge.diagnostic(this)
        if (!diagnostic.ready) {
            log.text = validation.summary() + "\n" +
                diagnostic.summary() + "\n" + exportLocal(json)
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
                    runOnUiThread {
                        log.text = validation.summary() +
                            "\n" + backupNote + "\nAppliquer via UserService : " + result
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
