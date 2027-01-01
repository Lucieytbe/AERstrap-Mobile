package com.aerstrap.mobile

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
// Service foreground natif, sans dépendance AndroidX
// JSON via FastFlags.toJson
import kotlin.math.abs

object OverlayControls {
fun canDraw(c: Context): Boolean = Settings.canDrawOverlays(c)
fun requestOverlay(a: Activity) {
if (!canDraw(a)) a.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + a.packageName)))
}
fun batteryExempt(c: Context): Boolean {
val pm = c.getSystemService(Context.POWER_SERVICE) as PowerManager
return pm.isIgnoringBatteryOptimizations(c.packageName)
}
fun requestBattery(a: Activity) {
if (batteryExempt(a)) return
try {
a.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + a.packageName)))
} catch (e: Exception) {
a.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
}
}
fun start(c: Context) {
if (canDraw(c)) { val i = Intent(c, OverlayService::class.java); if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i) else c.startService(i) }
}
fun stop(c: Context) { c.stopService(Intent(c, OverlayService::class.java)) }
}

class OverlayService : Service() {
private lateinit var wm: WindowManager
private var root: LinearLayout? = null
private lateinit var menu: LinearLayout
private lateinit var status: TextView
private lateinit var params: WindowManager.LayoutParams
private val handler = Handler(Looper.getMainLooper()); private var fpsText: TextView? = null; private var lastFrameNs = 0L; private var emaMs = 0.0; private var lastUiMs = 0L; private val frameCallback = object : android.view.Choreographer.FrameCallback { override fun doFrame(t: Long) { if (lastFrameNs > 0) { val ms = (t - lastFrameNs) / 1000000.0; if (ms in 1.0..250.0) emaMs = if (emaMs == 0.0) ms else emaMs * 0.9 + ms * 0.1 }; lastFrameNs = t; val now = System.currentTimeMillis(); if (now - lastUiMs >= 500) { lastUiMs = now; updateFpsText() }; android.view.Choreographer.getInstance().postFrameCallback(this) } }; private fun updateFpsText() { val tv = fpsText ?: return; if (!getSharedPreferences("aerstrap", MODE_PRIVATE).getBoolean("overlay_fps", true)) { tv.text = "Overlay FPS coupé dans AERstrap"; return }; @Suppress("DEPRECATION") val hz = wm.defaultDisplay.refreshRate; val fps = if (emaMs > 0) 1000.0 / emaMs else 0.0; tv.text = String.format(java.util.Locale.FRANCE, "Écran %.0f Hz • AERstrap %.1f ms/frame (≈%.0f i/s mesurés dans AERstrap)
FPS Roblox : non mesuré (Android ne le donne pas à AERstrap)", hz, emaMs, fps) }
private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
override fun onBind(intent: Intent?): IBinder? = null
override fun onCreate() {
super.onCreate()
val nm = getSystemService(NotificationManager::class.java)
nm.createNotificationChannel(NotificationChannel("overlay", "Overlay AERstrap", NotificationManager.IMPORTANCE_LOW))
val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
val notif = Notification.Builder(this, "overlay")
.setSmallIcon(android.R.drawable.ic_dialog_info)
.setContentTitle("AERstrap overlay actif")
.setContentText("Menu flottant au-dessus des applis. Fermer dans le menu pour l'arrêter.")
.setContentIntent(open).setOngoing(true).build()
if (Build.VERSION.SDK_INT >= 29) startForeground(42, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(42, notif)
if (!OverlayControls.canDraw(this)) { stopSelf(); return }
showBubble()
}
private fun smallButton(label: String, action: () -> Unit): Button {
val b = Button(this)
b.text = label; b.textSize = 12f; b.isAllCaps = false
b.minWidth = 0; b.minHeight = 0; b.minimumWidth = 0; b.minimumHeight = 0
b.setPadding(dp(10), dp(2), dp(10), dp(2))
b.setTextColor(Color.WHITE)
b.background = GradientDrawable().apply { cornerRadius = dp(10).toFloat(); setColor(Color.parseColor("#263248")) }
b.setOnClickListener { action() }
val lp = LinearLayout.LayoutParams(dp(148), dp(36)); lp.topMargin = dp(4); b.layoutParams = lp
return b
}
private fun showBubble() {
wm = getSystemService(WindowManager::class.java)
val layout = LinearLayout(this)
layout.orientation = LinearLayout.VERTICAL
layout.setPadding(dp(5), dp(5), dp(5), dp(5))
layout.background = GradientDrawable().apply { cornerRadius = dp(14).toFloat(); setColor(Color.parseColor("#E6111826")); setStroke(dp(1), Color.parseColor("#3B82F6")) }
val bubble = Button(this)
bubble.text = "AER"; bubble.textSize = 11f; bubble.isAllCaps = false
bubble.minWidth = 0; bubble.minHeight = 0; bubble.minimumWidth = 0; bubble.minimumHeight = 0
bubble.setPadding(dp(6), 0, dp(6), 0); bubble.setTextColor(Color.WHITE)
bubble.background = GradientDrawable().apply { cornerRadius = dp(18).toFloat(); setColor(Color.parseColor("#2563EB")) }
bubble.layoutParams = LinearLayout.LayoutParams(dp(52), dp(36))
menu = LinearLayout(this); menu.orientation = LinearLayout.VERTICAL; menu.visibility = View.GONE
status = TextView(this); status.textSize = 10f; status.setTextColor(Color.parseColor("#CBD5E1")); status.visibility = View.GONE
status.layoutParams = LinearLayout.LayoutParams(dp(148), LinearLayout.LayoutParams.WRAP_CONTENT)
menu.addView(smallButton("Ultra") { applyPreset("Ultra low-end") })
menu.addView(smallButton("Ciel Gris") { applyPreset("Ciel Gris") })
menu.addView(smallButton("Ouvrir Roblox") { openRoblox() })
menu.addView(smallButton("Fermer") { stopSelf() })
menu.addView(status); fpsText = TextView(this).apply { text = "Mesure écran…"; textSize = 11f; setTextColor(Color.parseColor("#FFE082")); setPadding(dp(6), dp(4), dp(6), dp(4)) }; menu.addView(fpsText); android.view.Choreographer.getInstance().postFrameCallback(frameCallback)
layout.addView(bubble); layout.addView(menu)
params = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT)
params.gravity = Gravity.TOP or Gravity.START; params.x = dp(10); params.y = dp(110)
var downX = 0f; var downY = 0f; var startX = 0; var startY = 0; var moved = false
bubble.setOnTouchListener { _, e ->
when (e.action) {
MotionEvent.ACTION_DOWN -> { downX = e.rawX; downY = e.rawY; startX = params.x; startY = params.y; moved = false; true }
MotionEvent.ACTION_MOVE -> {
val dx = e.rawX - downX; val dy = e.rawY - downY
if (abs(dx) > dp(6) || abs(dy) > dp(6)) moved = true
if (moved) { params.x = startX + dx.toInt(); params.y = startY + dy.toInt(); wm.updateViewLayout(layout, params) }
true
}
MotionEvent.ACTION_UP -> { if (!moved) menu.visibility = if (menu.visibility == View.VISIBLE) View.GONE else View.VISIBLE; true }
else -> false
}
}
root = layout
wm.addView(layout, params)
}
private fun setStatus(msg: String) { handler.post { status.text = msg; status.visibility = View.VISIBLE; Toast.makeText(this, msg, Toast.LENGTH_LONG).show() } }
private fun connectShizuku(): IUserService? { val latch = java.util.concurrent.CountDownLatch(1); var result: IUserService? = null; ShizukuBridge.bindUserService(this) { svc -> result = svc; latch.countDown() }; latch.await(8, java.util.concurrent.TimeUnit.SECONDS); return result }; private fun applyPreset(name: String) {
setStatus("Application de " + name + "...")
Thread {
try {
val svc = connectShizuku()
if (svc == null) { setStatus("Shizuku non prêt. Ouvre AERstrap, autorise Shizuku, puis réessaie."); return@Thread }
val flags = FastFlags.presets[name] ?: run { setStatus("Preset introuvable: " + name); return@Thread }
val result = svc.writeClientAppSettings(FastFlags.toJson(flags))
setStatus(name + " : " + result + " Redémarre Roblox pour l'effet.")
} catch (e: Exception) { setStatus("Échec " + name + " : " + (e.message ?: e.javaClass.simpleName)) }
}.start()
}
private fun openRoblox() {
val i = packageManager.getLaunchIntentForPackage("com.roblox.client")
if (i == null) setStatus("Roblox introuvable sur cet appareil.") else { i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i) }
}
override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY
override fun onDestroy() {
root?.let { try { wm.removeView(it) } catch (e: Exception) { } }
root = null
android.view.Choreographer.getInstance().removeFrameCallback(frameCallback); super.onDestroy()
}
}
