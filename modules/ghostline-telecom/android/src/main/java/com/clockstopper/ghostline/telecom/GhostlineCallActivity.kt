package com.clockstopper.ghostline.telecom

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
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
  private val orange = Color.rgb(255, 94, 0)
  private val ember = Color.rgb(255, 116, 28)
  private val crimson = Color.rgb(217, 4, 41)
  private val bg = Color.rgb(8, 7, 9)
  private val panel = Color.argb(190, 38, 25, 21)
  private val poll = object : Runnable {
    override fun run() {
      if (!isFinishing) { refresh(); handler.postDelayed(this, 700) }
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    if (android.os.Build.VERSION.SDK_INT >= 27) {
      setShowWhenLocked(true)
      setTurnScreenOn(true)
    }
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    window.statusBarColor = Color.rgb(10, 7, 8)
    window.navigationBarColor = Color.rgb(10, 7, 8)
    window.decorView.systemUiVisibility = 0
    keypadVisible = intent?.getBooleanExtra("show_dialpad", false) ?: false
    buildUi()
    refresh()
  }

  override fun onNewIntent(intent: android.content.Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    if (intent.getBooleanExtra("show_dialpad", false)) keypadVisible = true
    refresh()
  }

  override fun onResume() { super.onResume(); handler.post(poll) }
  override fun onPause() { handler.removeCallbacks(poll); super.onPause() }

  private fun buildUi() {
    val root = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      gravity = Gravity.CENTER_HORIZONTAL
      setPadding(dp(18), dp(14), dp(18), dp(10))
      background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
        intArrayOf(Color.rgb(20, 9, 9), Color.rgb(8, 7, 9), Color.rgb(19, 9, 7)))
    }
    val brand = text("GHOSTLINE", 31, ember, true).apply {
      letterSpacing = 0.17f
      typeface = Typeface.create("sans-serif-black", Typeface.BOLD_ITALIC)
      setShadowLayer(18f, 0f, 0f, orange)
    }
    root.addView(brand, matchWrap(0, 0))
    root.addView(text("WE DO NOT FORGIVE  •  WE DO NOT FORGET", 9, Color.LTGRAY, true), matchWrap(0, 2))
    root.addView(text("EXPECT US.", 12, orange, true), matchWrap(0, 10))

    title = text("CALL", 18, Color.WHITE, true)
    root.addView(title, matchWrap(0, 8))
    number = text("", 22, Color.WHITE, true)
    root.addView(number, matchWrap(0, 4))
    state = text("Connecting", 12, ember, false)
    root.addView(state, matchWrap(0, 3))
    timer = text("", 17, ember, true)
    root.addView(timer, matchWrap(0, 10))

    val divider = View(this).apply {
      background = GradientDrawable().apply { setColor(Color.argb(180, orange)); cornerRadius = dp(2).toFloat() }
    }
    root.addView(divider, LinearLayout.LayoutParams(dp(90), dp(2)).apply { bottomMargin = dp(12) })

    val scroll = ScrollView(this).apply { isFillViewport = false; clipToPadding = false }
    controls = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
    scroll.addView(controls, ScrollView.LayoutParams(-1, -2))
    root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

    val footer = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER_VERTICAL
      setPadding(dp(4), dp(5), dp(4), dp(2))
    }
    val watch = text("◷", 38, ember, true).apply { setShadowLayer(14f, 0f, 0f, orange); setOnClickListener { } }
    footer.addView(watch, LinearLayout.LayoutParams(dp(56), dp(48)))
    val footerText = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    footerText.addView(text("CLOCKSTOPPER", 12, ember, true).apply { gravity = Gravity.START })
    footerText.addView(text("SILENCE ABOVE ALL ELSE", 8, Color.LTGRAY, true).apply { gravity = Gravity.START })
    footer.addView(footerText, LinearLayout.LayoutParams(0, -2, 1f))
    footer.addView(text("◉", 25, Color.argb(180, orange), true))
    root.addView(footer, matchWrap(8, 0))
    setContentView(root)
  }

  private fun refresh() {
    val call = GhostlineInCallService.primaryCall()
    if (call == null) { finish(); return }
    val incoming = call.state == android.telecom.Call.STATE_RINGING
    number.text = call.details.callerDisplayName ?: call.details.handle?.schemeSpecificPart ?: "Unknown caller"
    title.text = if (incoming) "INCOMING CALL" else "CALL IN PROGRESS"
    state.text = when (call.state) {
      android.telecom.Call.STATE_RINGING -> "INCOMING"
      android.telecom.Call.STATE_DIALING -> "CALLING…"
      android.telecom.Call.STATE_CONNECTING -> "CONNECTING…"
      android.telecom.Call.STATE_ACTIVE -> "CONNECTED"
      android.telecom.Call.STATE_HOLDING -> "ON HOLD"
      android.telecom.Call.STATE_DISCONNECTED -> "CALL ENDED"
      else -> "CALL UPDATE"
    }
    if (call.state == android.telecom.Call.STATE_ACTIVE && connectedAt == 0L) connectedAt = System.currentTimeMillis()
    timer.text = if (connectedAt > 0L && call.state == android.telecom.Call.STATE_ACTIVE) {
      val elapsed = ((System.currentTimeMillis() - connectedAt) / 1000L).coerceAtLeast(0)
      String.format(Locale.US, "%02d:%02d", elapsed / 60, elapsed % 60)
    } else ""
    renderControls(incoming, call.state == android.telecom.Call.STATE_ACTIVE || call.state == android.telecom.Call.STATE_HOLDING)
  }

  private fun renderControls(incoming: Boolean, connected: Boolean) {
    controls.removeAllViews()
    if (keypadVisible && connected && !incoming) { renderKeypad(); return }
    if (incoming) {
      addActionRow(
        button("DECLINE", crimson, true) { GhostlineInCallService.reject(); finish() },
        button("ANSWER", orange) { GhostlineInCallService.answer(); refresh() }
      )
      return
    }
    if (!connected) {
      addActionRow(button("END CALL", crimson, true) { GhostlineInCallService.disconnect(); finish() })
      return
    }
    val snapshot = GhostlineInCallService.snapshot()
    addActionRow(
      button(if (snapshot["muted"].toString().toBoolean()) "MIC ON" else "MUTE", orange) {
        val wasMuted = GhostlineInCallService.snapshot()["muted"].toString().toBoolean()
        GhostlineInCallService.setMicrophoneMuted(!wasMuted)
        refresh()
      },
      button(if (GhostlineInCallService.primaryCall()?.state == android.telecom.Call.STATE_HOLDING) "RESUME" else "HOLD", orange) {
        GhostlineInCallService.toggleHold(); refresh()
      }
    )
    addActionRow(
      button(if (snapshot["speaker"].toString().toBoolean()) "EARPIECE" else "SPEAKER", orange) {
        GhostlineInCallService.setSpeaker(!GhostlineInCallService.snapshot()["speaker"].toString().toBoolean())
        refresh()
      },
      button("KEYPAD", orange) { keypadVisible = true; renderKeypad() }
    )
    val audioRow = mutableListOf<View>()
    if (snapshot["bluetoothAvailable"].toString().toBoolean()) {
      audioRow.add(button("BLUETOOTH", orange) {
        val enabled = GhostlineInCallService.snapshot()["bluetooth"].toString().toBoolean()
        GhostlineInCallService.setBluetooth(!enabled); refresh()
      })
    }
    audioRow.add(button("ADD CALL", orange) {
      Toast.makeText(this, "Add a second call using your carrier's supported call flow.", Toast.LENGTH_LONG).show()
    })
    addActionRow(*audioRow.toTypedArray())
    addActionRow(
      button("TRANSFER", ember) {
        Toast.makeText(this, "Your carrier must expose native call-transfer support before Ghostline can complete a transfer.", Toast.LENGTH_LONG).show()
      },
      button("END CALL", crimson, true) { GhostlineInCallService.disconnect(); finish() }
    )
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
        width = 0
        height = dp(66)
        columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
        setMargins(dp(5), dp(4), dp(5), dp(4))
      })
    }
    controls.addView(grid, LinearLayout.LayoutParams(-1, -2))
    addActionRow(button("BACK TO CALL", orange) { keypadVisible = false; refresh() })
    addActionRow(button("END CALL", crimson, true) { GhostlineInCallService.disconnect(); finish() })
  }

  private fun addActionRow(vararg views: View) {
    val row = LinearLayout(this).apply {
      orientation = LinearLayout.HORIZONTAL
      gravity = Gravity.CENTER
    }
    views.forEach { view ->
      row.addView(view, LinearLayout.LayoutParams(0, dp(64), 1f).apply {
        setMargins(dp(5), dp(6), dp(5), dp(6))
      })
    }
    controls.addView(row, LinearLayout.LayoutParams(-1, -2))
  }

  private fun button(label: String, glow: Int, danger: Boolean = false, action: () -> Unit): Button =
    Button(this).apply {
      text = label
      textSize = 11f
      letterSpacing = 0.06f
      typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
      setTextColor(Color.WHITE)
      background = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(20).toFloat()
        setColor(if (danger) Color.argb(210, 83, 10, 20) else panel)
        setStroke(dp(1), if (danger) crimson else Color.argb(220, glow))
      }
      elevation = dp(7).toFloat()
      isAllCaps = true
      setOnClickListener { action() }
    }

  private fun text(value: String, size: Int, color: Int, bold: Boolean) =
    TextView(this).apply {
      text = value
      textSize = size.toFloat()
      setTextColor(color)
      gravity = Gravity.CENTER
      if (bold) typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
      if (color == orange || color == ember) setShadowLayer(12f, 0f, 0f, orange)
    }

  private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

  private fun matchWrap(top: Int = 0, bottom: Int = 0) =
    LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, dp(top), 0, dp(bottom)) }
}
