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
import android.widget.TextView
import android.graphics.Color
import android.graphics.Typeface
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
  private val crimson = Color.rgb(217, 4, 41)
  private val bg = Color.rgb(12, 12, 14)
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
      setPadding(28, 40, 28, 28)
      setBackgroundColor(bg)
    }
    root.addView(text("GHOSTLINE", 27, orange, true).apply { letterSpacing = 0.22f }, matchWrap())
    title = text("CALL", 20, Color.WHITE, true)
    root.addView(title, matchWrap(0, 32))
    number = text("", 16, Color.LTGRAY, false)
    root.addView(number, matchWrap(0, 8))
    state = text("Connecting", 13, orange, false)
    root.addView(state, matchWrap(0, 10))
    timer = text("", 16, orange, true)
    root.addView(timer, matchWrap(0, 18))
    controls = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
    root.addView(controls, LinearLayout.LayoutParams(-1, 0, 1f))
    setContentView(root)
  }

  private fun refresh() {
    val call = GhostlineInCallService.primaryCall()
    if (call == null) { finish(); return }
    val incoming = call.state == android.telecom.Call.STATE_RINGING
    number.text = call.details.callerDisplayName ?: call.details.handle?.schemeSpecificPart ?: "Unknown caller"
    title.text = if (incoming) "INCOMING CALL" else "CALL IN PROGRESS"
    state.text = when (call.state) {
      android.telecom.Call.STATE_RINGING -> "Ringing"
      android.telecom.Call.STATE_DIALING -> "Calling…"
      android.telecom.Call.STATE_CONNECTING -> "Connecting…"
      android.telecom.Call.STATE_ACTIVE -> "Connected"
      android.telecom.Call.STATE_HOLDING -> "On hold"
      android.telecom.Call.STATE_DISCONNECTED -> "Call ended"
      else -> "Call update"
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
        button("DECLINE", crimson) { GhostlineInCallService.reject(); finish() },
        button("ANSWER", orange) { GhostlineInCallService.answer(); refresh() }
      )
      return
    }
    if (!connected) {
      addActionRow(button("END CALL", crimson) { GhostlineInCallService.disconnect(); finish() })
      return
    }
    addActionRow(
      button("MUTE", orange) {
        val wasMuted = GhostlineInCallService.snapshot()["muted"].toString().toBoolean()
        GhostlineInCallService.setMicrophoneMuted(!wasMuted)
      },
      button(if (GhostlineInCallService.primaryCall()?.state == android.telecom.Call.STATE_HOLDING) "RESUME" else "HOLD", orange) {
        GhostlineInCallService.toggleHold()
      }
    )
    val audioRow = mutableListOf<View>()
    audioRow.add(button(if (GhostlineInCallService.snapshot()["speaker"].toString().toBoolean()) "EARPIECE" else "SPEAKER", orange) {
      GhostlineInCallService.setSpeaker(!GhostlineInCallService.snapshot()["speaker"].toString().toBoolean())
    })
    if (GhostlineInCallService.snapshot()["bluetoothAvailable"].toString().toBoolean()) {
      audioRow.add(button("BLUETOOTH", orange) {
        val enabled = GhostlineInCallService.snapshot()["bluetooth"].toString().toBoolean()
        GhostlineInCallService.setBluetooth(!enabled)
      })
    }
    addActionRow(*audioRow.toTypedArray())
    addActionRow(button("KEYPAD", orange) { keypadVisible = true; renderKeypad() })
    addActionRow(button("END CALL", crimson) { GhostlineInCallService.disconnect(); finish() })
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
        height = 64
        columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
        setMargins(5, 4, 5, 4)
      })
    }
    controls.addView(grid, LinearLayout.LayoutParams(-1, -2))
    addActionRow(button("BACK", orange) { keypadVisible = false; refresh() })
    addActionRow(button("END CALL", crimson) { GhostlineInCallService.disconnect(); finish() })
  }

  private fun addActionRow(vararg views: View) {
    val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
    views.forEach { view -> row.addView(view, LinearLayout.LayoutParams(0, 58, 1f).apply { setMargins(5, 7, 5, 7) }) }
    controls.addView(row, LinearLayout.LayoutParams(-1, -2))
  }

  private fun button(label: String, color: Int, action: () -> Unit): Button =
    Button(this).apply {
      text = label
      textSize = 12f
      setTextColor(Color.WHITE)
      setBackgroundTintList(android.content.res.ColorStateList.valueOf(if (label == "END CALL" || label == "DECLINE") crimson else Color.rgb(37, 24, 18)))
      isAllCaps = true
      setOnClickListener { action() }
    }

  private fun text(value: String, size: Int, color: Int, bold: Boolean) =
    TextView(this).apply {
      text = value
      textSize = size.toFloat()
      setTextColor(color)
      gravity = Gravity.CENTER
      if (bold) typeface = Typeface.DEFAULT_BOLD
    }

  private fun matchWrap(top: Int = 0, bottom: Int = 0) =
    LinearLayout.LayoutParams(-1, -2).apply { setMargins(0, top, 0, bottom) }
}
