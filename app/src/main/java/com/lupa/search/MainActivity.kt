package com.lupa.search

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (24 * resources.displayMetrics.density).toInt()
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 2, pad, pad)
        }
        col.addView(TextView(this).apply {
            text = "Lupa\n\nBuscador universal: apps, contactos, archivos, ajustes y web.\n\n" +
                "Para abrirlo con la pulsación larga del botón de encendido, elige Lupa como " +
                "\"Aplicación de asistente digital\"."
            textSize = 16f
        })
        col.addView(Button(this).apply {
            text = "1. Elegir Lupa como asistente"
            setOnClickListener {
                try {
                    startActivity(Intent(Settings.ACTION_VOICE_INPUT_SETTINGS))
                } catch (_: Exception) {
                    startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
                }
            }
        })
        col.addView(Button(this).apply {
            text = "2. Probar la búsqueda"
            setOnClickListener { startActivity(Intent(this@MainActivity, SearchActivity::class.java)) }
        })
        setContentView(col)
    }
}
