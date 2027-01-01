package com.aerstrap.mobile

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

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
                    FastFlags.check(
                        FastFlags.parse(editor.text.toString())
                    ).joinToString("\n")
                } catch (e: Exception) {
                    "Erreur JSON: " + e.message
                }
            }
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
}
