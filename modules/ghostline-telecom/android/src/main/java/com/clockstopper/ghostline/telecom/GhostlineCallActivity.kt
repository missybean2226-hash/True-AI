package com.clockstopper.ghostline.telecom

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.telecom.Call
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

class GhostlineCallActivity : Activity() {
  private val handler = Handler(Looper.getMainLooper())
  private lateinit var caller: TextView
  private lateinit var number: TextView
  private lateinit var state: TextView
  private lateinit var timer: TextView
  private lateinit var controls: LinearLayout
  private var connectedAt = 0L

  private val ticker = object : Runnable {
    override fun run() { render(); handler.postDelayed(this, 750) }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    if (android.os.Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
    else {
      @Suppress("DEPRECATION")
      window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
    }
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    window.statusBarColor = Color.rgb(8, 8, 10)
    window.navigationBarColor = Color.rgb(8, 8, 10)
    buildUi()
    handleAction(intent?.action)
  }

  override fun onNewIntent(intent: android.content.Intent) {
    super.onNewIntent(intent); setIntent(intent); handleAction(intent.action); render()
  }
  override fun onResume() { super.onResume(); handler.removeCallbacks(ticker); handler.post(ticker) }
  override fun onPause() { handler.removeCallbacks(ticker); super.onPause() }

  private fun buildUi() {
    val root = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL
      setPadding(dp(22), dp(28), dp(22), dp(22)); setBackgroundColor(Color.rgb(8, 8, 10))
    }
    root.addView(label("GHOSTLINE", 27f, ORANGE, true).apply { letterSpacing = .2f }, match())
    caller = label("CELLULAR CALL", 25f, Color.WHITE, true).apply { gravity = Gravity.CENTER; letterSpacing = .06f }
    root.addView(caller, match().apply { topMargin = dp(58) })
    number = label("", 16f, Color.LTGRAY, false).apply { gravity = Gravity.CENTER }
    root.addView(number, match())
    state = label("", 12f, ORANGE, true).apply { gravity = Gravity.CENTER; letterSpacing = .12f }
    root.addView(state, match().apply { topMargin = dp(18) })
    timer = label("", 18f, ORANGE, true).apply { gravity = Gravity.CENTER }
    root.addView(timer, match().apply { topMargin = dp(8) })
    root.addView(LinearLayout(this), LinearLayout.LayoutParams(1, 0, 1f))
    controls = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
    root.addView(controls, match())
    root.addView(label("PRIVATE CELLULAR INTERFACE", 9f, MUTED, true).apply {
      gravity = Gravity.CENTER; letterSpacing = .16f
    }, match().apply { topMargin = dp(22) })
    setContentView(root)
    render()
  }

  private fun render() {
    if (!::controls.isInitialized) return
    val call = GhostlineInCallService.currentCall()
    if (call == null || call.state == Call.STATE_DISCONNECTED) {
      caller.text = "NO ACTIVE CALL"; number.text = ""; state.text = "CALL ENDED"; timer.text = ""
      controls.removeAllViews(); addRow(listOf(actionButton("CLOSE", 0xFF281812.toInt()) { finish() }))
      return
    }
    caller.text = call.details.callerDisplayName?.takeIf { it.isNotBlank() } ?: "CELLULAR CALL"
    number.text = call.details.handle?.schemeSpecificPart.orEmpty()
    state.text = when (call.state) {
      Call.STATE_RINGING -> "INCOMING CALL"
      Call.STATE_DIALING -> "CALLING"
      Call.STATE_CONNECTING -> "CONNECTING"
      Call.STATE_ACTIVE -> "CONNECTED"
      Call.STATE_HOLDING -> "ON HOLD"
      Call.STATE_DISCONNECTING -> "ENDING"
      else -> "CALL"
    }
    if (call.state == Call.STATE_ACTIVE && connectedAt == 0L) connectedAt = System.currentTimeMillis()
    timer.text = if (connectedAt > 0 && call.state == Call.STATE_ACTIVE) {
      val seconds = ((System.currentTimeMillis() - connectedAt) / 1000L).coerceAtLeast(0)
      String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60)
    } else ""
    controls.removeAllViews()
    if (call.state == Call.STATE_RINGING) {
      addRow(listOf(
        actionButton("DECLINE", 0xFF5F0C1B.toInt()) { GhostlineInCallService.reject(); finish() },
        actionButton("ANSWER", 0xFF5D2B08.toInt()) { GhostlineInCallService.answer(); render() }
      ))
      return
    }
    val muted = GhostlineInCallService.snapshot()["muted"] as? Boolean ?: false
    val held = call.state == Call.STATE_HOLDING
    addRow(listOf(
      actionButton(if (muted) "MIC" else "MUTE", 0xFF281812.toInt()) {
        GhostlineInCallService.setMicrophoneMuted(!muted); render()
      },
      actionButton(if (held) "RESUME" else "HOLD", 0xFF281812.toInt()) {
        GhostlineInCallService.setHeld(!held); render()
      }
    ))
    addRow(listOf(
      actionButton("SPEAKER", 0xFF281812.toInt()) { GhostlineInCallService.setRoute("speaker") },
      actionButton("EARPIECE", 0xFF281812.toInt()) { GhostlineInCallService.setRoute("earpiece") },
      actionButton("BLUETOOTH", 0xFF281812.toInt()) { GhostlineInCallService.setRoute("bluetooth") }
    ))
    addRow(listOf(
      actionButton("KEYPAD", 0xFF281812.toInt()) { showKeypad() },
      actionButton("END CALL", 0xFF5F0C1B.toInt()) { GhostlineInCallService.disconnect(); finish() }
    ))
  }

  private fun showKeypad() {
    val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(8), dp(8), dp(8), dp(8)) }
    listOf("123", "456", "789", "*0#").forEach { digits ->
      val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
      digits.forEach { digit ->
        line.addView(actionButton(digit.toString(), 0xFF281812.toInt()) {
          GhostlineInCallService.playDtmf(digit.toString())
        }, LinearLayout.LayoutParams(0, dp(52), 1f).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) })
      }
      panel.addView(line, match())
    }
    AlertDialog.Builder(this).setTitle("KEYPAD").setView(panel).setNegativeButton("CLOSE", null).show()
  }

  private fun handleAction(action: String?) {
    when (action) {
      GhostlineInCallService.ACTION_ANSWER -> GhostlineInCallService.answer()
      GhostlineInCallService.ACTION_DECLINE -> { GhostlineInCallService.reject(); finish() }
      GhostlineInCallService.ACTION_END -> { GhostlineInCallService.disconnect(); finish() }
    }
  }

  private fun addRow(buttons: List<Button>) {
    val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
    buttons.forEach { line.addView(it, LinearLayout.LayoutParams(0, dp(52), 1f).apply {
      setMargins(dp(4), dp(5), dp(4), dp(5))
    }) }
    controls.addView(line, match())
  }
  private fun actionButton(value: String, background: Int, action: () -> Unit) = Button(this).apply {
    text = value; textSize = 10f; isAllCaps = true; setTextColor(ORANGE)
    setBackgroundColor(background); typeface = Typeface.DEFAULT_BOLD; setOnClickListener { action() }
  }
  private fun label(value: String, size: Float, color: Int, bold: Boolean) = TextView(this).apply {
    text = value; textSize = size; setTextColor(color); if (bold) typeface = Typeface.DEFAULT_BOLD
  }
  private fun match() = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
  private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

  companion object {
    private const val ORANGE = 0xFFFF6B1A.toInt()
    private const val MUTED = 0xFF77717A.toInt()
  }
}
