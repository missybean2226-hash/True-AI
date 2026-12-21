package com.clockstopper.ghostline.telecom

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.graphics.*
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.telecom.Call
import java.util.Locale

class GhostlineCallActivity : Activity() {
  private val handler = Handler(Looper.getMainLooper())
  private lateinit var title: TextView
  private lateinit var number: TextView
  private lateinit var state: TextView
  private lateinit var timer: TextView
  private lateinit var controls: LinearLayout
  private var connectedAt = 0L
  private var keypadVisible = false
  private var transferVisible = false
  private var transferPending = false
  private var transferReleaseShown = false
  private var transferDestination = ""
  private var transferStartedAt = 0L
  private var callWaitStartedAt = 0L
  private var callWaitExpiredShown = false
  private val orange = Color.rgb(255, 94, 0)
  private val ember = Color.rgb(255, 116, 28)
  private val crimson = Color.rgb(217, 4, 41)
  private val panel = Color.argb(205, 22, 17, 18)
  private val poll = object : Runnable {
    override fun run() { if (!isFinishing) { refresh(); handler.postDelayed(this, 700) } }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    window.statusBarColor = Color.rgb(8, 5, 6)
    window.navigationBarColor = Color.rgb(8, 5, 6)
    window.decorView.systemUiVisibility = 0
    keypadVisible = intent?.getBooleanExtra("show_dialpad", false) ?: false
    callWaitStartedAt = System.currentTimeMillis()
    buildUi()
    refresh()
  }

  override fun onNewIntent(intent: android.content.Intent) {
    super.onNewIntent(intent); setIntent(intent)
    if (intent.getBooleanExtra("show_dialpad", false)) keypadVisible = true
    if (GhostlineInCallService.primaryCall() == null) {
      callWaitStartedAt = System.currentTimeMillis()
      callWaitExpiredShown = false
    }
    refresh()
  }
  override fun onResume() { super.onResume(); handler.post(poll) }
  override fun onPause() { handler.removeCallbacks(poll); super.onPause() }

  private fun buildUi() {
    val root = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      gravity = Gravity.CENTER_HORIZONTAL
      setPadding(dp(18), dp(14), dp(18), dp(10))
      background = GhostlineWrapDrawable()
    }
    val brand = text("GHOSTLINE", 31, ember, true).apply {
      letterSpacing = 0.17f
      typeface = Typeface.create("sans-serif-black", Typeface.BOLD_ITALIC)
      setShadowLayer(20f, 0f, 0f, orange)
    }
    root.addView(brand, matchWrap())
    root.addView(text("WE DO NOT FORGIVE  •  WE DO NOT FORGET", 9, Color.LTGRAY, true), matchWrap(0, 2))
    root.addView(text("EXPECT US.", 12, orange, true), matchWrap(0, 3))
    root.addView(text("PRIVATE CELLULAR INTERFACE", 8, Color.rgb(143, 112, 105), true), matchWrap(0, 12))
    title = text("CALL", 18, Color.WHITE, true).apply {
      setPadding(dp(18), dp(7), dp(18), dp(7))
      background = android.graphics.drawable.GradientDrawable().apply {
        cornerRadius = dp(22).toFloat()
        setColor(Color.argb(150, 24, 13, 15))
        setStroke(dp(1), Color.argb(150, 255, 94, 0))
      }
    }; root.addView(title, matchWrap(0, 10))
    number = text("", 22, Color.WHITE, true); root.addView(number, matchWrap(0, 4))
    state = text("Connecting", 12, ember, false); root.addView(state, matchWrap(0, 3))
    timer = text("", 17, ember, true); root.addView(timer, matchWrap(0, 10))
    val divider = View(this).apply {
      background = android.graphics.drawable.GradientDrawable().apply { setColor(Color.argb(210, Color.red(orange), Color.green(orange), Color.blue(orange))); cornerRadius = dp(2).toFloat() }
    }
    root.addView(divider, LinearLayout.LayoutParams(dp(90), dp(2)).apply { bottomMargin = dp(12) })
    val scroll = ScrollView(this).apply { isFillViewport = false; clipToPadding = false }
    controls = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
    scroll.addView(controls, ViewGroup.LayoutParams(-1, -2))
    root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
    val footer = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
      setPadding(dp(4), dp(5), dp(4), dp(2))
    }
    footer.addView(text("◷", 38, ember, true).apply {
      background = android.graphics.drawable.GradientDrawable().apply {
        shape = android.graphics.drawable.GradientDrawable.OVAL
        setColor(Color.argb(115, 25, 11, 12))
        setStroke(dp(1), Color.argb(185, 255, 94, 0))
      }
      setShadowLayer(14f, 0f, 0f, orange)
    }, LinearLayout.LayoutParams(dp(56), dp(56)))
    val footerText = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    footerText.addView(text("CLOCKSTOPPER", 12, ember, true).apply { gravity = Gravity.START })
    footerText.addView(text("SILENCE ABOVE ALL ELSE", 8, Color.LTGRAY, true).apply { gravity = Gravity.START })
    footer.addView(footerText, LinearLayout.LayoutParams(0, -2, 1f))
    footer.addView(text("◉", 25, Color.argb(190, Color.red(orange), Color.green(orange), Color.blue(orange)), true))
    root.addView(footer, matchWrap(8, 0))
    setContentView(root)
  }

  private fun refresh() {
    val call = GhostlineInCallService.primaryCall()
    if (call == null) {
      if (transferPending) {
        if (!transferReleaseShown) {
          transferReleaseShown = true
          renderTransferStatus(true)
          handler.postDelayed({ if (!isFinishing) finish() }, 3200)
        }
        return
      }
      val waited = System.currentTimeMillis() - callWaitStartedAt
      if (callWaitStartedAt > 0L && waited < 20_000L) {
        title.text = "CONNECTING CALL"
        number.text = "WAITING FOR TELECOM"
        state.text = "ESTABLISHING CELLULAR CALL"
        timer.text = ""
        controls.removeAllViews()
        controls.addView(text("SECURE LINE INITIALIZING", 12, ember, true), matchWrap(12, 8))
        return
      }
      if (!callWaitExpiredShown && callWaitStartedAt > 0L) {
        callWaitExpiredShown = true
        title.text = "CALL UNAVAILABLE"
        number.text = "NO ACTIVE TELECOM CALL"
        state.text = "CALL COULD NOT BE CONNECTED"
        timer.text = ""
        controls.removeAllViews()
        controls.addView(text("CHECK DEFAULT PHONE APP AND TELECOM PERMISSIONS", 10, ember, true), matchWrap(12, 8))
        handler.postDelayed({ if (!isFinishing) finish() }, 2200)
        return
      }
      if (callWaitStartedAt == 0L) finish()
      return
    }
    callWaitStartedAt = 0L
    val incoming = call.state == Call.STATE_RINGING
    number.text = if (transferPending) "CALL HANDOFF" else (call.details.callerDisplayName ?: call.details.handle?.schemeSpecificPart ?: "Unknown caller")
    title.text = if (transferPending) "TRANSFER IN PROGRESS" else if (incoming) "INCOMING CALL" else "CALL IN PROGRESS"
    if (transferPending) {
      if (transferStartedAt > 0L && System.currentTimeMillis() - transferStartedAt > 15_000L) {
        transferPending = false
        transferVisible = false
        state.text = "ORIGINAL CALL STILL CONNECTED"
        timer.text = ""
        renderTransferFailure()
        return
      }
      state.text = "TRANSFER REQUEST SENT"
      timer.text = ""
      renderTransferStatus(false)
      return
    }
    state.text = when (call.state) {
      Call.STATE_RINGING -> "INCOMING"
      Call.STATE_DIALING -> "CALLING…"
      Call.STATE_CONNECTING -> "CONNECTING…"
      Call.STATE_ACTIVE -> "CONNECTED"
      Call.STATE_HOLDING -> "ON HOLD"
      Call.STATE_DISCONNECTED -> "CALL ENDED"
      else -> "CALL UPDATE"
    }
    if (call.state == Call.STATE_ACTIVE && connectedAt == 0L) connectedAt = System.currentTimeMillis()
    timer.text = if (connectedAt > 0L && call.state == Call.STATE_ACTIVE) {
      val elapsed = ((System.currentTimeMillis() - connectedAt) / 1000L).coerceAtLeast(0)
      String.format(Locale.US, "%02d:%02d", elapsed / 60, elapsed % 60)
    } else ""
    renderControls(incoming, call.state == Call.STATE_ACTIVE || call.state == Call.STATE_HOLDING)
  }

  private fun renderControls(incoming: Boolean, connected: Boolean) {
    controls.removeAllViews()
    if (transferPending) { renderTransferStatus(false); return }
    if (transferVisible && connected && !incoming) { renderTransferPicker(); return }
    if (keypadVisible && connected && !incoming) { renderKeypad(); return }
    if (incoming) {
      addActionRow(button("DECLINE", crimson, true) { GhostlineInCallService.reject(); finish() },
        button("ANSWER", orange) { GhostlineInCallService.answer(); refresh() })
      return
    }
    if (!connected) { addActionRow(button("END CALL", crimson, true) { GhostlineInCallService.disconnect(); finish() }); return }
    val snapshot = GhostlineInCallService.snapshot()
    addActionRow(
      button(if (snapshot["muted"].toString().toBoolean()) "MIC ON" else "MUTE", orange) {
        GhostlineInCallService.setMicrophoneMuted(!GhostlineInCallService.snapshot()["muted"].toString().toBoolean()); refresh()
      },
      button(if (GhostlineInCallService.primaryCall()?.state == Call.STATE_HOLDING) "RESUME" else "HOLD", orange) {
        GhostlineInCallService.toggleHold(); refresh()
      })
    addActionRow(
      button(if (snapshot["speaker"].toString().toBoolean()) "EARPIECE" else "SPEAKER", orange) {
        GhostlineInCallService.setSpeaker(!GhostlineInCallService.snapshot()["speaker"].toString().toBoolean()); refresh()
      },
      button("KEYPAD", orange) { keypadVisible = true; renderKeypad() })
    val audioRow = mutableListOf<View>()
    if (snapshot["bluetoothAvailable"].toString().toBoolean()) audioRow.add(button("BLUETOOTH", orange) {
      GhostlineInCallService.setBluetooth(!GhostlineInCallService.snapshot()["bluetooth"].toString().toBoolean()); refresh()
    })
    if (audioRow.isNotEmpty()) addActionRow(*audioRow.toTypedArray())
    val activeCall = GhostlineInCallService.primaryCall()
    val canTransfer = Build.VERSION.SDK_INT >= 37 &&
      activeCall?.state == Call.STATE_ACTIVE && activeCall.details.can(0x04000000)
    addActionRow(
      button(if (canTransfer) "TRANSFER" else "TRANSFER UNAVAILABLE", if (canTransfer) ember else Color.DKGRAY) {
        if (canTransfer) { transferVisible = true; renderTransferPicker() } else Toast.makeText(this,
          "This call or carrier does not expose Android call-transfer support. No transfer was attempted.", Toast.LENGTH_LONG).show()
      },
      button("END CALL", crimson, true) { GhostlineInCallService.disconnect(); finish() })
  }

  private fun renderTransferPicker() {
    controls.removeAllViews()
    controls.addView(text("TRANSFER CALL", 23, ember, true), matchWrap(8, 4))
    controls.addView(text("SELECT A DESTINATION", 11, Color.WHITE, true), matchWrap(0, 4))
    controls.addView(text("BLIND HANDOFF  •  NO CONFERENCE", 9, Color.rgb(181, 91, 75), true), matchWrap(0, 14))
    val raw = getSharedPreferences("ghostline_native", MODE_PRIVATE).getString("transfer_slots", "[]") ?: "[]"
    val slots = try { org.json.JSONArray(raw) } catch (_: Exception) { org.json.JSONArray() }
    val names = arrayOf("ALPHA", "BRAVO", "CHARLIE", "DELTA")
    val grid = GridLayout(this).apply { columnCount = 2 }
    for (index in 0..3) {
      val item = slots.optJSONObject(index)
      val label = item?.optString("label")?.takeIf { it.isNotBlank() } ?: names[index]
      val destination = item?.optString("number")?.trim().orEmpty()
      val display = if (destination.isBlank()) "NOT CONFIGURED" else destination
      val actionLabel = if (destination.isBlank()) "EMPTY" else "SELECT"
      val card = button(label + "\n" + display + "\n" + actionLabel, orange) {
        if (destination.isBlank()) Toast.makeText(this, "Add this number in Ghostline Settings.", Toast.LENGTH_LONG).show()
        else {
          AlertDialog.Builder(this)
            .setTitle("CONFIRM BLIND HANDOFF")
            .setMessage("Send this live call to $destination? Ghostline will keep the original call unless Android Telecom reports that the network released it. Destination connection is not guaranteed.")
            .setNegativeButton("CANCEL", null)
            .setPositiveButton("CONFIRM") { _, _ ->
              val accepted = GhostlineInCallService.transfer(destination)
              if (accepted) {
                transferPending = true
                transferStartedAt = System.currentTimeMillis()
                transferDestination = destination
                transferVisible = false
                refresh()
              } else {
                Toast.makeText(this, "Transfer is unavailable. Your original call remains connected.", Toast.LENGTH_LONG).show()
              }
            }
            .show()
        }
      }
      grid.addView(card, GridLayout.LayoutParams().apply {
        width = dp(126); height = dp(126)
        setMargins(dp(5), dp(5), dp(5), dp(5))
      })
    }
    controls.addView(grid, LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.CENTER })
    addActionRow(button("CANCEL", orange) { transferVisible = false; refresh() })
  }

  private fun renderTransferFailure() {
    controls.removeAllViews()
    controls.addView(text("TRANSFER NOT CONFIRMED", 21, ember, true), matchWrap(8, 8))
    controls.addView(text("The original call is still connected. The network did not confirm a completed handoff, so Ghostline has not disconnected it.", 13, Color.WHITE, false), matchWrap(4, 16))
    controls.addView(text("DESTINATION", 10, Color.LTGRAY, true), matchWrap(0, 3))
    controls.addView(text(transferDestination, 17, ember, true), matchWrap(0, 10))
    addActionRow(button("BACK TO CALL", orange) { transferStartedAt = 0L; refresh() })
  }

  private fun renderTransferStatus(networkReleased: Boolean) {
    controls.removeAllViews()
    controls.addView(text(if (networkReleased) "HANDOFF RELEASED" else "TRANSFER REQUEST SENT", 22, ember, true), matchWrap(8, 8))
    controls.addView(text(if (networkReleased)
      "The phone network released the original call from Ghostline. Destination connection is not independently confirmed."
      else "Ghostline has sent a blind-transfer request to the selected destination. The original caller is hidden from this screen while the network processes the handoff.",
      13, Color.WHITE, false), matchWrap(4, 16))
    controls.addView(text("DESTINATION", 10, Color.LTGRAY, true), matchWrap(0, 3))
    controls.addView(text(transferDestination, 17, ember, true), matchWrap(0, 10))
    if (!networkReleased) {
      controls.addView(text("WAITING FOR NETWORK RELEASE", 10, Color.LTGRAY, true), matchWrap(0, 8))
    }
  }

  private fun renderKeypad() {
    controls.removeAllViews()
    val grid = GridLayout(this).apply { columnCount = 3 }
    "123456789*0#".forEach { digit ->
      val b = button(digit.toString(), orange) {
        GhostlineInCallService.playDtmf(digit)
        handler.postDelayed({ GhostlineInCallService.stopDtmf() }, 160)
      }
      grid.addView(b, GridLayout.LayoutParams().apply {
        width = dp(88); height = dp(88)
        columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
        setMargins(dp(4), dp(4), dp(4), dp(4))
      })
    }
    controls.addView(grid, LinearLayout.LayoutParams(-1, -2))
    addActionRow(button("BACK TO CALL", orange) { keypadVisible = false; refresh() },
      button("END CALL", crimson, true) { GhostlineInCallService.disconnect(); finish() })
  }

  private fun addActionRow(vararg views: View) {
    val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
    views.forEach { view -> row.addView(view, LinearLayout.LayoutParams(dp(88), dp(88)).apply {
      setMargins(dp(4), dp(4), dp(4), dp(4))
    }) }
    controls.addView(row, LinearLayout.LayoutParams(-1, -2))
  }

  private fun button(label: String, glow: Int, danger: Boolean = false, action: () -> Unit): Button =
    Button(this).apply {
      text = label; textSize = 10f; letterSpacing = 0.045f
      typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
      setTextColor(Color.WHITE)
      background = android.graphics.drawable.GradientDrawable().apply {
        shape = android.graphics.drawable.GradientDrawable.OVAL
        setColor(if (danger) Color.argb(232, 62, 7, 19) else Color.argb(220, 25, 15, 17))
        setStroke(dp(1), if (danger) crimson else Color.argb(230, Color.red(glow), Color.green(glow), Color.blue(glow)))
      }
      setPadding(dp(10), dp(8), dp(10), dp(8))
      minHeight = dp(58)
      if (label == "ANSWER") setTextColor(Color.rgb(118, 255, 168))
      elevation = dp(9).toFloat(); isAllCaps = true
      setOnClickListener { action() }
    }

  private fun text(value: String, size: Int, color: Int, bold: Boolean) =
    TextView(this).apply {
      text = value; textSize = size.toFloat(); setTextColor(color); gravity = Gravity.CENTER
      if (bold) typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
      if (color == orange || color == ember) setShadowLayer(12f, 0f, 0f, orange)
    }
  private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
  private fun matchWrap(top: Int = 0, bottom: Int = 0) =
    LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(top), 0, dp(bottom)) }

  private inner class GhostlineWrapDrawable : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun draw(canvas: Canvas) {
      val b = bounds
      val w = b.width().toFloat(); val h = b.height().toFloat()
      p.shader = LinearGradient(0f, 0f, w, h, intArrayOf(Color.rgb(30, 9, 8), Color.rgb(7, 6, 8), Color.rgb(25, 8, 7)), null, Shader.TileMode.CLAMP)
      canvas.drawRect(b, p); p.shader = null
      p.style = Paint.Style.STROKE; p.strokeWidth = dp(1).toFloat()
      p.color = Color.argb(55, 255, 92, 24)
      val cx = w * .5f; val cy = h * .36f; val radius = w * .43f
      for (i in 0..3) canvas.drawCircle(cx, cy, radius - i * dp(10), p)
      p.color = Color.argb(38, 255, 130, 50); p.strokeWidth = dp(2).toFloat()
      for (i in 0 until 12) {
        val a = Math.toRadians((i * 30 - 90).toDouble())
        val r1 = radius * .82f; val r2 = radius * .95f
        canvas.drawLine(cx + kotlin.math.cos(a).toFloat() * r1, cy + kotlin.math.sin(a).toFloat() * r1,
          cx + kotlin.math.cos(a).toFloat() * r2, cy + kotlin.math.sin(a).toFloat() * r2, p)
      }
      p.style = Paint.Style.FILL
      p.shader = RadialGradient(cx, cy, radius, intArrayOf(Color.argb(48, 255, 78, 15), Color.argb(0, 255, 40, 0)), null, Shader.TileMode.CLAMP)
      canvas.drawCircle(cx, cy, radius, p); p.shader = null
      // Hood silhouette, kept low-contrast so live call controls remain readable.
      val hood = Path().apply {
        moveTo(cx - w*.34f, cy + h*.23f); cubicTo(cx-w*.30f, cy-h*.10f, cx-w*.22f, cy-h*.28f, cx, cy-h*.30f)
        cubicTo(cx+w*.22f, cy-h*.28f, cx+w*.30f, cy-h*.10f, cx+w*.34f, cy+h*.23f)
        cubicTo(cx+w*.22f, cy+h*.35f, cx-w*.22f, cy+h*.35f, cx-w*.34f, cy+h*.23f); close()
      }
      p.color = Color.argb(145, 4, 4, 7); canvas.drawPath(hood, p)
      p.style = Paint.Style.STROKE; p.strokeWidth = dp(2).toFloat(); p.color = Color.argb(115, 255, 85, 24)
      canvas.drawPath(hood, p); p.style = Paint.Style.FILL
      val mask = RectF(cx-w*.19f, cy-h*.12f, cx+w*.19f, cy+h*.12f)
      p.color = Color.argb(175, 22, 19, 19); canvas.drawRoundRect(mask, dp(34).toFloat(), dp(34).toFloat(), p)
      p.color = Color.argb(170, 255, 106, 36); p.strokeWidth = dp(2).toFloat(); p.style = Paint.Style.STROKE
      canvas.drawLine(cx-w*.12f, cy-h*.035f, cx-w*.045f, cy-h*.035f, p)
      canvas.drawLine(cx+w*.045f, cy-h*.035f, cx+w*.12f, cy-h*.035f, p)
      canvas.drawArc(mask, 15f, 150f, false, p); p.style = Paint.Style.FILL
      p.color = Color.argb(50, 255, 80, 20)
      canvas.drawCircle(w*.12f, h*.84f, w*.20f, p); canvas.drawCircle(w*.88f, h*.84f, w*.20f, p)
      p.color = Color.argb(180, 255, 90, 25); p.style = Paint.Style.STROKE; p.strokeWidth = dp(1).toFloat()
      canvas.drawRect(dp(7).toFloat(), dp(7).toFloat(), w-dp(7), h-dp(7), p)
      p.style = Paint.Style.FILL
    }
    override fun setAlpha(alpha: Int) { p.alpha = alpha }
    override fun setColorFilter(colorFilter: ColorFilter?) { p.colorFilter = colorFilter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
  }
}
