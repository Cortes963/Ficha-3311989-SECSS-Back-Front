package com.example.secss.ui.common

import android.app.AlertDialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.example.secss.data.remote.BackendAddress
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

object ImageViewer {
    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    fun show(context: Context, title: String, localUri: Uri? = null, storedPath: String? = null) {
        if (localUri == null && storedPath.isNullOrBlank()) return

        val image = ImageView(context).apply {
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            minimumHeight = dp(context, 220)
            layoutParams = LinearLayout.LayoutParams(-1, dp(context, 360))
        }
        val status = TextView(context).apply {
            text = "Cargando imagen…"
            setPadding(dp(context, 8), dp(context, 8), dp(context, 8), dp(context, 8))
        }
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(status, ViewGroup.LayoutParams(-1, -2))
            addView(image)
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(title)
            .setView(content)
            .setPositiveButton("Cerrar", null)
            .create()
        dialog.show()

        io.execute {
            val bitmap = runCatching { decode(context, localUri, storedPath) }.getOrNull()
            main.post {
                if (!dialog.isShowing) return@post
                if (bitmap == null) {
                    status.text = "No se pudo cargar la imagen. Comprueba la conexión con el backend."
                    image.setImageDrawable(null)
                } else {
                    status.text = ""
                    image.setImageBitmap(bitmap)
                }
            }
        }
    }

    private fun decode(context: Context, localUri: Uri?, storedPath: String?): Bitmap? {
        fun decodePass(options: BitmapFactory.Options): Bitmap? {
            if (localUri != null) {
                return context.contentResolver.openInputStream(localUri).use { input ->
                    BitmapFactory.decodeStream(input, null, options)
                }
            }

            val connection = URL(BackendAddress.storageUrl(storedPath.orEmpty()))
                .openConnection() as HttpURLConnection
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            return try {
                if (connection.responseCode !in 200..299) return null
                connection.inputStream.use { BitmapFactory.decodeStream(it, null, options) }
            } finally {
                connection.disconnect()
            }
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        decodePass(bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val sample = maxOf(bounds.outWidth / 1200, bounds.outHeight / 1200, 1)
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return decodePass(options)
    }

    private fun dp(context: Context, value: Int) =
        (value * context.resources.displayMetrics.density).toInt()
}
