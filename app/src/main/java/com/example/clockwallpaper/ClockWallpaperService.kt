package com.example.clockwallpaper

import android.content.Intent
import android.content.IntentFilter
import android.graphics.*
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.cos
import kotlin.math.sin

class ClockWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = ClockEngine()

    inner class ClockEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private var visible = false
        private var w = 0f
        private var h = 0f
        private var bg: Bitmap? = null
        private val frame = object : Runnable {
            override fun run() { draw(); if (visible) handler.postDelayed(this, 33) }
        }

        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val dateFmt = SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH)
        private val dayFmt = SimpleDateFormat("EEEE", Locale.ENGLISH)
        private val blue = Color.parseColor("#0C2F7A")
        private val glow = Color.parseColor("#35D0FF")
        private val green = Color.parseColor("#22D34B")

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            w = width.toFloat(); h = height.toFloat()
            bg?.recycle()
            val b = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            scenery(Canvas(b))
            bg = b
            draw()
        }

        override fun onVisibilityChanged(v: Boolean) {
            visible = v
            handler.removeCallbacks(frame)
            if (v) handler.post(frame)
        }

        override fun onDestroy() {
            handler.removeCallbacks(frame)
            bg?.recycle()
        }

        private fun batteryInfo(): Pair<Int, Boolean> {
            val i = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
            val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val st = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL
            return Pair(level * 100 / scale, charging)
        }

        private fun draw() {
            if (w == 0f) return
            val holder = surfaceHolder
            val c = holder.lockCanvas() ?: return
            try { render(c) } finally { holder.unlockCanvasAndPost(c) }
        }

        // ---------- Scenery (drawn once into a bitmap) ----------
        private fun cloud(c: Canvas, x: Float, y: Float, s: Float) {
            p.shader = null; p.style = Paint.Style.FILL; p.color = Color.WHITE
            c.drawCircle(x, y, s * 0.55f, p)
            c.drawCircle(x + s * 0.6f, y - s * 0.25f, s * 0.7f, p)
            c.drawCircle(x + s * 1.3f, y, s * 0.6f, p)
            c.drawRoundRect(RectF(x - s * 0.5f, y, x + s * 1.8f, y + s * 0.55f), s * 0.3f, s * 0.3f, p)
        }

        private fun tri(c: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
            val path = Path()
            path.moveTo(x1, y1); path.lineTo(x2, y2); path.lineTo(x3, y3); path.close()
            c.drawPath(path, p)
        }

        private fun tree(c: Canvas, x: Float, base: Float, s: Float, col: Int) {
            p.style = Paint.Style.FILL
            p.color = Color.parseColor("#5D4037")
            c.drawRect(x - s * 0.06f, base - s * 0.2f, x + s * 0.06f, base, p)
            p.color = col
            for (k in 0..2) {
                val top = base - s + k * s * 0.28f
                val bot = top + s * 0.5f
                val half = s * (0.28f + k * 0.12f)
                tri(c, x, top, x - half, bot, x + half, bot)
            }
        }

        private fun scenery(c: Canvas) {
            val hz = h * 0.80f
            p.reset(); p.isAntiAlias = true

            // Sky
            p.shader = LinearGradient(0f, 0f, 0f, hz,
                intArrayOf(Color.parseColor("#1480E8"), Color.parseColor("#59B4FF"), Color.parseColor("#CDEBFF")),
                null, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w, hz, p)
            p.shader = null

            // Sun rays + glow
            val sx = w * 0.84f; val sy = h * 0.07f
            p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND
            for (i in 0 until 18) {
                val a = Math.toRadians(i * 20.0)
                p.color = Color.argb(150, 255, 235, 120)
                p.strokeWidth = w * (if (i % 2 == 0) 0.008f else 0.004f)
                val l = w * (if (i % 2 == 0) 0.42f else 0.28f)
                c.drawLine(sx + (w * 0.09f * cos(a)).toFloat(), sy + (w * 0.09f * sin(a)).toFloat(),
                    sx + (l * cos(a)).toFloat(), sy + (l * sin(a)).toFloat(), p)
            }
            p.style = Paint.Style.FILL
            p.shader = RadialGradient(sx, sy, w * 0.2f,
                intArrayOf(Color.WHITE, Color.parseColor("#FFE36B"), Color.TRANSPARENT),
                floatArrayOf(0.25f, 0.5f, 1f), Shader.TileMode.CLAMP)
            c.drawCircle(sx, sy, w * 0.2f, p)
            p.shader = null

            // Clouds
            cloud(c, w * 0.02f, h * 0.17f, w * 0.06f)
            cloud(c, w * 0.80f, h * 0.31f, w * 0.07f)
            cloud(c, w * 0.02f, h * 0.55f, w * 0.08f)
            cloud(c, w * 0.78f, h * 0.60f, w * 0.09f)
            cloud(c, w * 0.04f, h * 0.67f, w * 0.06f)
            cloud(c, w * 0.62f, h * 0.755f, w * 0.05f)

            // Mountains
            p.style = Paint.Style.FILL
            p.color = Color.parseColor("#6F8FBF")
            tri(c, w * 0.02f, hz, w * 0.30f, h * 0.715f, w * 0.64f, hz)
            p.color = Color.WHITE
            tri(c, w * 0.30f, h * 0.715f, w * 0.245f, h * 0.735f, w * 0.355f, h * 0.735f)
            p.color = Color.parseColor("#4E8F66")
            tri(c, w * 0.42f, hz, w * 0.84f, h * 0.725f, w * 1.15f, hz)
            p.color = Color.parseColor("#C9D9E8")
            tri(c, w * 0.84f, h * 0.725f, w * 0.80f, h * 0.738f, w * 0.88f, h * 0.738f)

            // Forest line
            val rnd = Random(7)
            for (i in 0..26) {
                val x = w * i / 26f
                val s = h * (0.045f + rnd.nextFloat() * 0.03f)
                val g = if (i % 2 == 0) "#2E7D32" else "#1B5E20"
                tree(c, x, hz + h * 0.004f, s, Color.parseColor(g))
            }

            // Lake
            p.shader = LinearGradient(0f, hz, 0f, h,
                Color.parseColor("#3B9BE0"), Color.parseColor("#1D5FA8"), Shader.TileMode.CLAMP)
            c.drawRect(0f, hz, w, h, p)
            p.shader = null
            // Sun reflection
            for (i in 0..8) {
                p.color = Color.argb(150 - i * 14, 255, 236, 140)
                val y = hz + h * 0.012f + i * h * 0.013f
                c.drawRoundRect(RectF(w * (0.62f - 0.01f * i), y, w * (0.72f + 0.01f * i), y + h * 0.005f),
                    8f, 8f, p)
            }

            // Foreground grass (bottom-left)
            p.color = Color.parseColor("#3FA34D")
            c.drawOval(RectF(-w * 0.35f, h * 0.915f, w * 0.65f, h * 1.1f), p)
            // Fence
            p.color = Color.parseColor("#8D5A2B")
            p.strokeWidth = w * 0.008f; p.style = Paint.Style.STROKE
            c.drawLine(0f, h * 0.905f, w * 0.26f, h * 0.925f, p)
            c.drawLine(0f, h * 0.918f, w * 0.26f, h * 0.938f, p)
            p.style = Paint.Style.FILL
            for (i in 0..3) {
                val x = w * 0.01f + i * w * 0.085f
                c.drawRect(x, h * 0.895f + i * h * 0.006f, x + w * 0.014f, h * 0.945f + i * h * 0.006f, p)
            }
            // Flowers
            val fl = arrayOf(floatArrayOf(0.03f, 0.955f), floatArrayOf(0.09f, 0.965f), floatArrayOf(0.15f, 0.95f),
                floatArrayOf(0.06f, 0.98f), floatArrayOf(0.2f, 0.975f), floatArrayOf(0.12f, 0.99f),
                floatArrayOf(0.26f, 0.985f), floatArrayOf(0.01f, 0.995f))
            for ((i, f) in fl.withIndex()) {
                p.color = if (i % 3 == 0) Color.WHITE else Color.parseColor("#FF3E9A")
                c.drawCircle(w * f[0], h * f[1], w * 0.017f, p)
                p.color = Color.parseColor("#FFD54F")
                c.drawCircle(w * f[0], h * f[1], w * 0.005f, p)
            }
        }

        // ---------- Clock, date, battery (every frame) ----------
        private fun render(c: Canvas) {
            bg?.let { c.drawBitmap(it, 0f, 0f, null) }
            p.reset(); p.isAntiAlias = true

            val cx = w / 2f
            val r = w * 0.40f
            val cy = h * 0.27f
            p.color = blue; p.style = Paint.Style.FILL
            c.drawCircle(cx, cy, r, p)
            p.color = glow; p.style = Paint.Style.STROKE; p.strokeWidth = w * 0.006f
            c.drawCircle(cx, cy, r, p)

            p.color = Color.WHITE
            for (i in 0 until 60) {
                val a = Math.toRadians(i * 6.0)
                val big = i % 5 == 0
                p.strokeWidth = if (big) w * 0.008f else w * 0.003f
                val r1 = r * (if (big) 0.88f else 0.93f)
                c.drawLine(cx + (r1 * sin(a)).toFloat(), cy - (r1 * cos(a)).toFloat(),
                    cx + (r * 0.97f * sin(a)).toFloat(), cy - (r * 0.97f * cos(a)).toFloat(), p)
            }
            p.style = Paint.Style.FILL; p.textAlign = Paint.Align.CENTER
            p.typeface = Typeface.DEFAULT_BOLD; p.textSize = r * 0.17f
            for (n in 1..12) {
                val a = Math.toRadians(n * 30.0)
                val x = cx + (r * 0.72f * sin(a)).toFloat()
                val y = cy - (r * 0.72f * cos(a)).toFloat() - (p.ascent() + p.descent()) / 2
                c.drawText(n.toString(), x, y, p)
            }

            val cal = Calendar.getInstance()
            val sec = cal.get(Calendar.SECOND) + cal.get(Calendar.MILLISECOND) / 1000f
            val min = cal.get(Calendar.MINUTE) + sec / 60f
            val hr = (cal.get(Calendar.HOUR) % 12) + min / 60f
            hand(c, cx, cy, hr * 30f, r * 0.48f, w * 0.014f, Color.WHITE)
            hand(c, cx, cy, min * 6f, r * 0.72f, w * 0.010f, Color.WHITE)
            hand(c, cx, cy, sec * 6f, r * 0.9f, w * 0.005f, Color.RED)
            p.color = Color.RED; c.drawCircle(cx, cy, w * 0.015f, p)

            val now = cal.time
            var top = cy + r + h * 0.03f
            val pw = w * 0.74f
            val ph = h * 0.055f
            pill(c, cx, top, pw, ph)
            text(c, dateFmt.format(now), cx, top + ph / 2, ph * 0.62f, Color.WHITE)
            top += ph + h * 0.008f
            pill(c, cx, top, pw, ph * 0.85f)
            text(c, "— " + dayFmt.format(now) + " —", cx, top + ph * 0.425f, ph * 0.5f, Color.YELLOW)

            // Battery pill
            top += ph * 0.85f + h * 0.012f
            val bh = ph * 0.8f
            val bw = w * 0.42f
            pill(c, cx, top, bw, bh)
            val (pct, charging) = batteryInfo()
            drawBattery(c, cx - bw / 2 + bh * 0.45f, top + bh / 2, bh * 1.1f, bh * 0.5f, pct)
            val label = if (charging) "$pct% ⚡" else "$pct%"
            text(c, label, cx + bw * 0.17f, top + bh / 2, bh * 0.5f, Color.WHITE, false)
        }

        private fun hand(c: Canvas, cx: Float, cy: Float, deg: Float, len: Float, wd: Float, col: Int) {
            val a = Math.toRadians(deg.toDouble())
            p.color = col; p.style = Paint.Style.STROKE; p.strokeWidth = wd; p.strokeCap = Paint.Cap.ROUND
            c.drawLine(cx, cy, cx + (len * sin(a)).toFloat(), cy - (len * cos(a)).toFloat(), p)
            p.style = Paint.Style.FILL
        }

        private fun pill(c: Canvas, cx: Float, top: Float, pw: Float, ph: Float) {
            val rect = RectF(cx - pw / 2, top, cx + pw / 2, top + ph)
            p.style = Paint.Style.FILL; p.color = blue
            c.drawRoundRect(rect, ph / 2, ph / 2, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = w * 0.006f; p.color = glow
            c.drawRoundRect(rect, ph / 2, ph / 2, p)
            p.style = Paint.Style.FILL
        }

        private fun text(c: Canvas, s: String, x: Float, cy: Float, size: Float, col: Int, bold: Boolean = true) {
            p.style = Paint.Style.FILL; p.color = col; p.textSize = size
            p.textAlign = Paint.Align.CENTER
            p.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            c.drawText(s, x, cy - (p.ascent() + p.descent()) / 2, p)
        }

        private fun drawBattery(c: Canvas, left: Float, cy: Float, bw: Float, bh: Float, pct: Int) {
            val body = RectF(left, cy - bh / 2, left + bw, cy + bh / 2)
            p.style = Paint.Style.STROKE; p.strokeWidth = bh * 0.1f; p.color = Color.WHITE
            c.drawRoundRect(body, bh * 0.2f, bh * 0.2f, p)
            p.style = Paint.Style.FILL
            c.drawRect(left + bw + 2f, cy - bh * 0.18f, left + bw + bh * 0.12f + 2f, cy + bh * 0.18f, p)
            val pad = bh * 0.14f
            p.color = if (pct <= 15) Color.RED else green
            val fillW = (bw - 2 * pad) * pct.coerceIn(0, 100) / 100f
            c.drawRoundRect(RectF(left + pad, cy - bh / 2 + pad, left + pad + fillW, cy + bh / 2 - pad),
                bh * 0.1f, bh * 0.1f, p)
        }
    }
}
