package com.aerstrap.mobile

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File

class MainActivity : Activity() {
    private lateinit var diagnosticView: TextView
    private lateinit var editor: EditText
    private lateinit var log: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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

        FastFlags.presets.forEach { entry ->
            val name = entry.key
            val flags = entry.value
            root.addView(Button(this).apply {
                text = name
                setOnClickListener {
                    editor.setText(FastFlags.toJson(flags))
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

        root.addView(log)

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
                    val result = try {
                        service.writeClientAppSettings(json)
                    } catch (e: Exception) {
                        "ERREUR: " + e.message
                    }
                    runOnUiThread {
                        log.text = validation.summary() +
                            "\nAppliquer via UserService : " + result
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
}
