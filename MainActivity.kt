package com.emabot.ema35

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.RadioGroup
import android.widget.RadioButton
import android.view.Gravity
import android.graphics.Color
import android.view.ViewGroup

class MainActivity : Activity() {
    private lateinit var status: TextView
    private val uiHandler = Handler(Looper.getMainLooper())
    private var selectedStrategy = "EMA35"
    private val refreshLoop = object : Runnable {
        override fun run() {
            refreshReport()
            uiHandler.postDelayed(this, 1000L)
        }
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(20))
            setBackgroundColor(Color.rgb(247,248,250))
        }
        val title = TextView(this).apply { text = "EMA35 Bot"; textSize = 28f; setTextColor(Color.rgb(20,35,60)); gravity = Gravity.CENTER; setPadding(0,0,0,dp(8)) }
        val subtitle = TextView(this).apply { text = "HONOR CMA-LX3 · Android 13 · Versión Alpha 0.1"; textSize = 13f; gravity = Gravity.CENTER; setTextColor(Color.DKGRAY) }
        status = TextView(this).apply { text = "Estado: detenido\nModo: análisis DEMO / solo observación\nLectura visual: pendiente de calibración"; textSize = 16f; setTextColor(Color.rgb(30,41,59)); setPadding(dp(14),dp(18),dp(14),dp(18)); setBackgroundColor(Color.WHITE) }
        root.addView(title); root.addView(subtitle)
        root.addView(status, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin=dp(22); bottomMargin=dp(18) })
        val strategyTitle = TextView(this).apply {
            text = "ESTRATEGIA ACTIVA (motores independientes)"
            textSize = 14f; setTextColor(Color.rgb(20,35,60)); setPadding(0, dp(8), 0, dp(4))
        }
        root.addView(strategyTitle)
        val strategyGroup = RadioGroup(this).apply {
            orientation = RadioGroup.VERTICAL
            val ema = RadioButton(this@MainActivity).apply { id = 3501; text = "Estrategia EMA35"; isChecked = true }
            val video = RadioButton(this@MainActivity).apply { id = 3502; text = "Estrategia del video (pendiente de verificar reglas)" }
            val compare = RadioButton(this@MainActivity).apply { id = 3503; text = "Comparar ambas (señales separadas)" }
            addView(ema); addView(video); addView(compare)
            setOnCheckedChangeListener { _, checkedId ->
                selectedStrategy = when (checkedId) {
                    3502 -> "VIDEO"
                    3503 -> "COMPARAR"
                    else -> "EMA35"
                }
                getSharedPreferences(ScreenCaptureService.PREFS, Context.MODE_PRIVATE).edit()
                    .putString("selected_strategy", selectedStrategy).apply()
                refreshReport()
            }
        }
        root.addView(strategyGroup)
        root.addView(actionButton("Activar bot y comenzar lectura en vivo") { requestCapture() })
        root.addView(actionButton("Actualizar lectura del gráfico") { refreshReport() })
        root.addView(actionButton("Detener captura") { stopCapture() })
        root.addView(actionButton("Configurar accesibilidad (opcional)") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) })
        root.addView(actionButton("Abrir Olymp Trade") { openOlympTrade() })
        root.addView(actionButton("Modo manual: activar análisis") { status.text = "Análisis visual en vivo solicitado. Las señales quedan deshabilitadas hasta validar velas, escala y medias móviles." })
        root.addView(actionButton("Modo automático: BLOQUEADO") { status.text = "Modo automático bloqueado por seguridad. Primero debe validarse la lectura visual en DEMO." })
        root.addView(actionButton("STOP DE EMERGENCIA") { status.text = "STOP: análisis y acciones detenidos."; BotAccessibilityService.stopRequested = true })
        val note = TextView(this).apply { text = "La captura comienza después de conceder el permiso de Android. Cambia a Olymp Trade para que el servicio observe la pantalla completa en segundo plano. La lectura actual solo clasifica colores: todavía no reconstruye OHLC ni identifica de forma fiable las EMA. No ejecuta operaciones. Usa DEMO."; textSize=13f; setTextColor(Color.DKGRAY); setPadding(0,dp(20),0,0) }
        root.addView(note)
        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label; isAllCaps = false; setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
    }

    override fun onResume() { super.onResume(); uiHandler.removeCallbacks(refreshLoop); uiHandler.post(refreshLoop) }

    override fun onPause() { uiHandler.removeCallbacks(refreshLoop); super.onPause() }

    override fun onDestroy() { uiHandler.removeCallbacks(refreshLoop); super.onDestroy() }

    private fun refreshReport() {
        val prefs = getSharedPreferences(ScreenCaptureService.PREFS, Context.MODE_PRIVATE)
        val report = prefs.getString("last_report", null)
        val confidence = prefs.getString("confidence", "Sin lectura todavía")
        val lastFrame = prefs.getLong("last_frame", 0L)
        val ageMs = if (lastFrame > 0L) System.currentTimeMillis() - lastFrame else Long.MAX_VALUE
        val liveState = when {
            lastFrame == 0L -> "Esperando primer fotograma"
            ageMs < 3000L -> "LECTURA EN VIVO · fotograma hace ${ageMs / 1000.0}s"
            else -> "CAPTURA SIN ACTUALIZAR · último fotograma hace ${ageMs / 1000.0}s"
        }
        status.text = if (report != null) "Estado: $liveState\nEstrategia seleccionada: $selectedStrategy\n$report\n\n$confidence\n\nAviso: detección preliminar de colores; no equivale a lectura validada de velas OHLC ni de medias móviles."
            else "Estado: detenido o sin fotograma\nEstrategia seleccionada: $selectedStrategy\nModo: DEMO / solo observación\nLectura visual: esperando captura autorizada."
    }

    private fun stopCapture() {
        stopService(Intent(this, ScreenCaptureService::class.java))
        status.text = "Captura detenida. No se ejecutan operaciones."
    }

    private fun requestCapture() {
        val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(mgr.createScreenCaptureIntent(), 410)
    }

    @Deprecated("Deprecated by Android API; retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 410 && resultCode == RESULT_OK && data != null) {
            val svc = Intent(this, ScreenCaptureService::class.java).apply { putExtra("resultCode", resultCode); putExtra("data", data) }
            startForegroundService(svc)
            status.text = "Permiso concedido. Iniciando captura continua de la pantalla completa. Cambia a Olymp Trade para mostrar el gráfico."
        } else if (requestCode == 410) status.text = "Captura no autorizada."
    }

    private fun openOlympTrade() {
        val launch = packageManager.getLaunchIntentForPackage("com.olymptrade")
        if (launch != null) startActivity(launch) else status.text = "No se encontró la app con ese identificador. Abre Olymp Trade manualmente; el paquete puede variar por instalación."
    }
}
