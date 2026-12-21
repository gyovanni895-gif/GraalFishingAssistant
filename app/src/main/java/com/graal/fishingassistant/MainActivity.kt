package com.graal.fishingassistant

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 28, 28, 28)
            setBackgroundColor(Color.rgb(18, 24, 32))
        }

        val title = TextView(this).apply {
            text = "Graal Fishing Assistant"
            textSize = 24f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        val status = TextView(this).apply {
            text = "Prototipo 0.1.0\\n\\nLa base de Android está instalada.\\nLa captura de pantalla y la detección de picada todavía no están activadas."
            textSize = 16f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 24)
        }

        val stop = Button(this).apply {
            text = "DETENER / CERRAR"
            setOnClickListener { finish() }
        }

        root.addView(title)
        root.addView(status)
        root.addView(stop)
        setContentView(root)
    }
}
