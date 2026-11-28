package com.emabot.ema35

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.WindowManager
import java.util.concurrent.atomic.AtomicBoolean

class ScreenCaptureService : Service() {
    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private val processing = AtomicBoolean(false)

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val channel = "ema35_capture"
        if (Build.VERSION.SDK_INT >= 26) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(channel, "Captura EMA35", NotificationManager.IMPORTANCE_LOW))
        }
        val notification = if (Build.VERSION.SDK_INT >= 26)
            Notification.Builder(this, channel).setContentTitle("EMA35 Bot").setContentText("Analizando colores del gráfico; sin operar").setSmallIcon(android.R.drawable.ic_menu_view).build()
        else Notification.Builder(this).setContentTitle("EMA35 Bot").setContentText("Analizando colores del gráfico; sin operar").setSmallIcon(android.R.drawable.ic_menu_view).build()
        startForeground(35, notification)

        if (intent?.action == ACTION_STOP) { stopSelf(); return START_NOT_STICKY }
        if (projection != null) return START_STICKY
        val code = intent?.getIntExtra("resultCode", Activity.RESULT_CANCELED) ?: Activity.RESULT_CANCELED
        val data = projectionIntentExtra(intent)
        if (data != null && code == Activity.RESULT_OK) {
            val mgr = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = mgr.getMediaProjection(code, data)
            startReader()
        } else stopSelf()
        return START_NOT_STICKY
    }

    @Suppress("DEPRECATION")
    private fun projectionIntentExtra(intent: Intent?): Intent? {
        return if (Build.VERSION.SDK_INT >= 33) intent?.getParcelableExtra("data", Intent::class.java)
        else intent?.getParcelableExtra("data")
    }

    private fun startReader() {
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION") wm.defaultDisplay.getRealMetrics(metrics)
        val width = metrics.widthPixels
        val height = metrics.heightPixels
        val density = metrics.densityDpi
        reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        reader?.setOnImageAvailableListener({ source ->
            if (!processing.compareAndSet(false, true)) return@setOnImageAvailableListener
            try {
                source.acquireLatestImage()?.use { image ->
                    val plane = image.planes[0]
                    val pixelStride = plane.pixelStride
                    val rowStride = plane.rowStride
                    val rowPadding = rowStride - pixelStride * image.width
                    val padded = android.graphics.Bitmap.createBitmap(
                        image.width + rowPadding / pixelStride, image.height, android.graphics.Bitmap.Config.ARGB_8888)
                    padded.copyPixelsFromBuffer(plane.buffer)
                    val cropped = android.graphics.Bitmap.createBitmap(padded, 0, 0, image.width, image.height)
                    val report = FrameAnalyzer.analyze(cropped)
                    getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                        .putString("last_report", report.asText())
                        .putString("confidence", report.confidence)
                        .putLong("last_frame", System.currentTimeMillis()).apply()
                    if (cropped !== padded) cropped.recycle()
                    padded.recycle()
                }
            } catch (_: Exception) {
                getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("confidence", "ERROR DE LECTURA").apply()
            } finally { processing.set(false) }
        }, null)
        virtualDisplay = projection?.createVirtualDisplay("EMA35Screen", width, height, density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader?.surface, null, null)
    }

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() {
        virtualDisplay?.release(); virtualDisplay = null
        reader?.close(); reader = null
        projection?.stop(); projection = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.emabot.ema35.STOP_CAPTURE"
        const val PREFS = "ema35_state"
    }
}
