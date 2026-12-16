package io.github.roggzuay.ondalune

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.intercept.Interceptor
import coil.request.ErrorResult
import coil.request.SuccessResult

/**
 * Stands in for the network: every `https://cover.invalid/<rrggbb>` is a cover of that colour with
 * a light disc and a dark bar on it, so pictures of a page look like a page. Anything else fails.
 */
object TestCovers {
    val asked = java.util.concurrent.CopyOnWriteArrayList<String>()

    fun url(rgb: String) = "https://cover.invalid/$rgb"

    fun install(context: Context) {
        asked.clear()
        Coil.setImageLoader(ImageLoader.Builder(context).components {
            add(Interceptor { chain ->
                val url = chain.request.data.toString()
                asked += url
                val rgb = url.substringAfter("https://cover.invalid/", "").take(6)
                if (rgb.length != 6) ErrorResult(null, chain.request, IllegalStateException("no cover at $url"))
                else SuccessResult(BitmapDrawable(context.resources, picture(Color.parseColor("#$rgb"))), chain.request, DataSource.MEMORY)
            })
        }.build())
    }

    fun uninstall() = Coil.reset()

    private fun picture(colour: Int): Bitmap = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888).also {
        val canvas = Canvas(it)
        canvas.drawColor(colour)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = Color.argb(150, 255, 244, 220)
        canvas.drawCircle(290f, 110f, 70f, paint)
        paint.color = Color.argb(150, 20, 18, 40)
        canvas.drawRect(0f, 300f, 400f, 340f, paint)
    }
}
