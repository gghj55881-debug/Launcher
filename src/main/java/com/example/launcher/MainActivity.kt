package com.example.launcher

import android.app.Activity
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.*
import android.graphics.drawable.*
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.*
import android.widget.*

class MainActivity : Activity() {
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onResume() {
        super.onResume()
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = packageManager.queryIntentActivities(main, 0)
            .filter { it.activityInfo.packageName != packageName }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase() }

        // Док: телефон, сообщения, браузер, камера
        val wanted = listOf(
            Intent(Intent.ACTION_DIAL),
            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://google.com")),
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
        ).mapNotNull { packageManager.resolveActivity(it, 0)?.activityInfo?.packageName }
        val dockApps = (wanted.mapNotNull { p -> apps.find { it.activityInfo.packageName == p } } + apps)
            .distinct().take(4)

        val grid = GridView(this).apply {
            numColumns = 4
            verticalSpacing = dp(20)
            adapter = object : BaseAdapter() {
                val list = apps - dockApps.toSet()
                override fun getCount() = list.size
                override fun getItem(i: Int) = list[i]
                override fun getItemId(i: Int) = i.toLong()
                override fun getView(i: Int, v: View?, parent: ViewGroup) = icon(list[i], true)
            }
        }

        val dock = LinearLayout(this).apply {
            setPadding(0, dp(14), 0, dp(14))
            background = GradientDrawable().apply {
                orientation = GradientDrawable.Orientation.TL_BR
                colors = intArrayOf(0x77FFFFFF, 0x22FFFFFF, 0x44FFFFFF)
                setStroke(dp(1), 0x99FFFFFF.toInt())
                cornerRadius = dp(32).toFloat()
            }
            dockApps.forEach { addView(icon(it, false), LinearLayout.LayoutParams(0, -2, 1f)) }
        }

        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = true
            setPadding(dp(10), dp(16), dp(10), dp(10))
            addView(grid, LinearLayout.LayoutParams(-1, 0, 1f))
            addView(dock, LinearLayout.LayoutParams(-1, -2))
        })
    }

    private fun icon(app: ResolveInfo, withName: Boolean): View {
        val image = ImageView(this).apply {
            setImageBitmap(cache.getOrPut(app.activityInfo.name) {
                glass(app.loadIcon(packageManager))
            })
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            addView(image, LinearLayout.LayoutParams(dp(60), dp(60)))
            if (withName) addView(TextView(context).apply {
                text = app.loadLabel(packageManager)
                textSize = 12f
                maxLines = 1
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
                setShadowLayer(4f, 0f, 1f, Color.BLACK)
            })
            setOnTouchListener { v, e ->
                val scale = when (e.action) {
                    MotionEvent.ACTION_DOWN -> 0.86f
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> 1f
                    else -> null
                }
                if (scale != null) v.animate().scaleX(scale).scaleY(scale).setDuration(120).start()
                false
            }
            setOnClickListener {
                startActivity(Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                    .setClassName(app.activityInfo.packageName, app.activityInfo.name)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    private val cache = HashMap<String, Bitmap>()

    // "Жидкое стекло": значок, блик сверху и светлая кромка
    private fun glass(d: Drawable): Bitmap {
        val size = dp(60)
        val s = size.toFloat()
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val shape = Path().apply {
            addRoundRect(0f, 0f, s, s, s * 0.27f, s * 0.27f, Path.Direction.CW)
        }
        canvas.clipPath(shape)
        if (d is AdaptiveIconDrawable) {
            listOfNotNull(d.background, d.foreground).forEach {
                it.setBounds(-size / 4, -size / 4, size * 5 / 4, size * 5 / 4)
                it.draw(canvas)
            }
        } else {
            d.setBounds(0, 0, size, size)
            d.draw(canvas)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(0f, 0f, s * 0.4f, s,
            intArrayOf(0x88FFFFFF.toInt(), 0x11FFFFFF, 0x00FFFFFF, 0x44FFFFFF),
            floatArrayOf(0f, 0.45f, 0.7f, 1f), Shader.TileMode.CLAMP)
        canvas.drawPath(shape, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = dp(3).toFloat()
        paint.shader = LinearGradient(0f, 0f, s, s,
            intArrayOf(0xEEFFFFFF.toInt(), 0x22FFFFFF, 0xAAFFFFFF.toInt()),
            null, Shader.TileMode.CLAMP)
        canvas.drawPath(shape, paint)
        return bitmap
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {}
}
