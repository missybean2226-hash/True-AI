package com.clockstopper.ghostline.telecom

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telecom.Call
import android.telecom.InCallService
import android.telecom.VideoProfile
import java.util.concurrent.CopyOnWriteArrayList

class GhostlineInCallService : InCallService() {
  private val callbacks = mutableMapOf<Call, Call.Callback>()

  override fun onCreate() {
    super.onCreate()
    serviceInstance = this
  }

  override fun onCallAdded(call: Call) {
    super.onCallAdded(call)
    serviceInstance = this
    managedCalls.addIfAbsent(call)
    val callback = object : Call.Callback() {
      override fun onStateChanged(call: Call, state: Int) {
        publishState()
        updateCallNotification(call)
      }
      override fun onDetailsChanged(call: Call, details: Call.Details) {
        publishState()
        updateCallNotification(call)
      }
    }
    callbacks[call] = callback
    call.registerCallback(callback)
    updateCallNotification(call)
    publishState()
  }

  override fun onCallRemoved(call: Call) {
    callbacks.remove(call)?.let { call.unregisterCallback(it) }
    managedCalls.remove(call)
    notificationManager()?.cancel(NOTIFICATION_ID)
    if (managedCalls.isEmpty()) {
      if (serviceInstance === this) serviceInstance = null
      mutedState = false
    } else {
      managedCalls.lastOrNull()?.let { updateCallNotification(it) }
    }
    publishState()
    super.onCallRemoved(call)
  }

  override fun onMuteStateChanged(isMuted: Boolean) {
    super.onMuteStateChanged(isMuted)
    mutedState = isMuted
    publishState()
  }

  override fun onCallAudioStateChanged(audioState: android.telecom.CallAudioState) {
    super.onCallAudioStateChanged(audioState)
    speakerState = audioState.route == android.telecom.CallAudioState.ROUTE_SPEAKER
    bluetoothState = audioState.route == android.telecom.CallAudioState.ROUTE_BLUETOOTH
    publishState()
  }

  override fun onDestroy() {
    callbacks.forEach { (call, callback) -> call.unregisterCallback(callback) }
    callbacks.clear()
    if (serviceInstance === this) {
      serviceInstance = null
      managedCalls.clear()
      mutedState = false
    }
    notificationManager()?.cancel(NOTIFICATION_ID)
    super.onDestroy()
  }

  private fun updateCallNotification(call: Call) {
    val manager = notificationManager() ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      manager.createNotificationChannel(
        NotificationChannel(CHANNEL_ID, "Ghostline calls", NotificationManager.IMPORTANCE_HIGH).apply {
          description = "Incoming and ongoing cellular calls"
          lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
      )
    }

    val incoming = call.state == Call.STATE_RINGING
    val name = call.details.callerDisplayName
      ?: call.details.handle?.schemeSpecificPart
      ?: "Unknown caller"
    val activityIntent = Intent(this, GhostlineCallActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    val content = PendingIntent.getActivity(
      this, 100, activityIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      Notification.Builder(this, CHANNEL_ID)
    } else {
      @Suppress("DEPRECATION")
      Notification.Builder(this)
    }
    val notification = builder
      .setSmallIcon(android.R.drawable.sym_action_call)
      .setContentTitle(if (incoming) "Incoming call" else "Ongoing call")
      .setContentText(name)
      .setCategory(Notification.CATEGORY_CALL)
      .setVisibility(Notification.VISIBILITY_PUBLIC)
      .setPriority(Notification.PRIORITY_MAX)
      .setOngoing(!incoming)
      .setAutoCancel(false)
      .setContentIntent(content)
      .setFullScreenIntent(content, incoming)
      .build()
    try {
      manager.notify(NOTIFICATION_ID, notification)
    } catch (_: SecurityException) {
      // Notification permission or full-screen-intent access may be unavailable.
      // Telecom call controls remain available when the user opens Ghostline.
    }
  }

  private fun notificationManager() =
    getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

  companion object {
    private const val CHANNEL_ID = "ghostline_calls"
    private const val NOTIFICATION_ID = 7301
    @Volatile private var serviceInstance: GhostlineInCallService? = null
    private val managedCalls = CopyOnWriteArrayList<Call>()
    @Volatile private var mutedState = false
    @Volatile private var speakerState = false
    @Volatile private var bluetoothState = false

    @JvmStatic
    fun primaryCall(): Call? = managedCalls.lastOrNull { it.state != Call.STATE_DISCONNECTED }

    @JvmStatic
    fun snapshot(): Map<String, Any> {
      val call = primaryCall()
      return mapOf(
        "serviceBound" to (serviceInstance != null),
        "callCount" to managedCalls.size,
        "hasLiveCall" to (call != null),
        "state" to (call?.state ?: Call.STATE_DISCONNECTED),
        "incoming" to (call?.state == Call.STATE_RINGING),
        "muted" to mutedState,
        "speaker" to speakerState,
        "bluetooth" to bluetoothState,
        "caller" to (call?.details?.callerDisplayName ?: call?.details?.handle?.schemeSpecificPart ?: "")
      )
    }

    @JvmStatic
    fun setMicrophoneMuted(muted: Boolean): Boolean {
      val service = serviceInstance ?: return false
      if (primaryCall() == null) return false
      service.setMuted(muted)
      mutedState = muted
      return true
    }

    @JvmStatic
    fun answer(): Boolean {
      val call = primaryCall() ?: return false
      if (call.state != Call.STATE_RINGING) return false
      call.answer(VideoProfile.STATE_AUDIO_ONLY)
      return true
    }

    @JvmStatic
    fun reject(): Boolean {
      val call = primaryCall() ?: return false
      if (call.state != Call.STATE_RINGING) return false
      call.reject(false, null)
      return true
    }

    @JvmStatic
    fun disconnect(): Boolean {
      val call = primaryCall() ?: return false
      call.disconnect()
      return true
    }

    @JvmStatic
    fun toggleHold(): Boolean {
      val call = primaryCall() ?: return false
      return try {
        if (call.state == Call.STATE_HOLDING) call.unhold() else call.hold()
        true
      } catch (_: SecurityException) { false }
    }

    @JvmStatic
    fun setSpeaker(enabled: Boolean): Boolean {
      val service = serviceInstance ?: return false
      return try {
        service.setAudioRoute(
          if (enabled) android.telecom.CallAudioState.ROUTE_SPEAKER
          else android.telecom.CallAudioState.ROUTE_EARPIECE
        )
        speakerState = enabled
        true
      } catch (_: SecurityException) { false }
    }

    @JvmStatic
    fun setBluetooth(enabled: Boolean): Boolean {
      val service = serviceInstance ?: return false
      val state = service.callAudioState ?: return false
      if (state.supportedRouteMask and android.telecom.CallAudioState.ROUTE_BLUETOOTH == 0) return false
      return try {
        service.setAudioRoute(
          if (enabled) android.telecom.CallAudioState.ROUTE_BLUETOOTH
          else android.telecom.CallAudioState.ROUTE_EARPIECE
        )
        bluetoothState = enabled
        true
      } catch (_: SecurityException) { false }
    }

    @JvmStatic
    fun playDtmf(digit: Char): Boolean {
      if (digit !in "0123456789*#") return false
      val call = primaryCall() ?: return false
      if (call.state != Call.STATE_ACTIVE) return false
      call.playDtmfTone(digit)
      return true
    }

    @JvmStatic
    fun stopDtmf(): Boolean {
      val call = primaryCall() ?: return false
      call.stopDtmfTone()
      return true
    }

    @JvmStatic
    fun placeCall(context: Context, number: String): Boolean {
      val cleaned = number.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
      if (cleaned.isBlank()) return false
      val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? android.telecom.TelecomManager ?: return false
      return try {
        telecom.placeCall(Uri.fromParts("tel", cleaned, null), Bundle())
        true
      } catch (_: SecurityException) { false }
      catch (_: IllegalStateException) { false }
    }

    private fun publishState() {
      val service = serviceInstance ?: return
      val intent = Intent("com.clockstopper.ghostline.CALL_STATE").setPackage(service.packageName)
      service.sendBroadcast(intent)
    }
  }
}
