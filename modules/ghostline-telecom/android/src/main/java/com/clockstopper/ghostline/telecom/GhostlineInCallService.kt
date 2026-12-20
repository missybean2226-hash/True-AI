package com.clockstopper.ghostline.telecom

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Person
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import java.util.concurrent.CopyOnWriteArrayList

class GhostlineInCallService : InCallService() {
  override fun onCallAdded(call: Call) {
    super.onCallAdded(call)
    serviceInstance = this
    calls.addIfAbsent(call)
    call.registerCallback(callback)
    updateCallNotification(call)
  }

  override fun onCallRemoved(call: Call) {
    call.unregisterCallback(callback)
    calls.remove(call)
    if (calls.isEmpty()) {
      if (serviceInstance === this) serviceInstance = null
      muted = false
      notificationManager()?.cancel(NOTIFICATION_ID)
    } else updateCallNotification(primaryCall())
    super.onCallRemoved(call)
  }

  override fun onCallAudioStateChanged(audioState: CallAudioState) {
    super.onCallAudioStateChanged(audioState)
    muted = audioState.isMuted
    route = audioState.route
  }

  override fun onDestroy() {
    calls.forEach { it.unregisterCallback(callback) }
    if (serviceInstance === this) {
      serviceInstance = null
      calls.clear()
      muted = false
    }
    notificationManager()?.cancel(NOTIFICATION_ID)
    super.onDestroy()
  }

  private val callback = object : Call.Callback() {
    override fun onStateChanged(call: Call, state: Int) { updateCallNotification(call) }
    override fun onDetailsChanged(call: Call, details: Call.Details) { updateCallNotification(call) }
  }

  private fun notificationManager() =
    getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

  private fun updateCallNotification(call: Call?) {
    if (call == null) return
    val manager = notificationManager() ?: return
    val channelId = "ghostline_calls"
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      manager.createNotificationChannel(NotificationChannel(
        channelId, "Phone calls", NotificationManager.IMPORTANCE_HIGH
      ).apply {
        description = "Incoming and ongoing Ghostline cellular calls"
        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
      })
    }

    val display = call.details.callerDisplayName?.takeIf { it.isNotBlank() }
      ?: call.details.handle?.schemeSpecificPart?.takeIf { it.isNotBlank() }
      ?: "Unknown caller"
    val person = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      Person.Builder().setName(display).setImportant(true).build()
    } else null

    val content = pending(ACTION_VIEW, 100)
    val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      Notification.Builder(this, channelId)
    } else {
      @Suppress("DEPRECATION")
      Notification.Builder(this)
    }
    builder.setSmallIcon(android.R.drawable.sym_call_incoming)
      .setContentTitle(display)
      .setContentText(if (call.state == Call.STATE_RINGING) "Incoming call" else "Call in progress")
      .setCategory(Notification.CATEGORY_CALL)
      .setVisibility(Notification.VISIBILITY_PUBLIC)
      .setOngoing(call.state != Call.STATE_DISCONNECTED)
      .setContentIntent(content)
      .setFullScreenIntent(if (call.state == Call.STATE_RINGING) content else null, call.state == Call.STATE_RINGING)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && person != null) {
      if (call.state == Call.STATE_RINGING) {
        builder.setStyle(Notification.CallStyle.forIncomingCall(
          person, pending(ACTION_DECLINE, 102), pending(ACTION_ANSWER, 101)
        ))
      } else {
        builder.setStyle(Notification.CallStyle.forOngoingCall(person, pending(ACTION_END, 103)))
      }
    }
    try { manager.notify(NOTIFICATION_ID, builder.build()) } catch (_: SecurityException) { }
  }

  private fun pending(action: String, requestCode: Int): PendingIntent {
    val intent = Intent(this, GhostlineCallActivity::class.java).setAction(action)
    return PendingIntent.getActivity(
      this, requestCode, intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
  }

  companion object {
    const val ACTION_VIEW = "com.clockstopper.ghostline.CALL_VIEW"
    const val ACTION_ANSWER = "com.clockstopper.ghostline.CALL_ANSWER"
    const val ACTION_DECLINE = "com.clockstopper.ghostline.CALL_DECLINE"
    const val ACTION_END = "com.clockstopper.ghostline.CALL_END"
    private const val NOTIFICATION_ID = 4401

    @Volatile private var serviceInstance: GhostlineInCallService? = null
    private val calls = CopyOnWriteArrayList<Call>()
    @Volatile private var muted = false
    @Volatile private var route = CallAudioState.ROUTE_EARPIECE

    private fun primaryCall(): Call? =
      calls.firstOrNull { it.state != Call.STATE_DISCONNECTED } ?: calls.firstOrNull()

    @JvmStatic fun currentCall(): Call? = primaryCall()

    @JvmStatic fun setMicrophoneMuted(value: Boolean): Boolean {
      val service = serviceInstance ?: return false
      val call = primaryCall() ?: return false
      if (call.state == Call.STATE_DISCONNECTED || call.state == Call.STATE_DISCONNECTING) return false
      return try { service.setMuted(value); muted = value; true } catch (_: Exception) { false }
    }

    @JvmStatic fun setHeld(value: Boolean): Boolean {
      val call = primaryCall() ?: return false
      if (call.details.callCapabilities and Call.Details.CAPABILITY_HOLD == 0) return false
      return try { if (value) call.hold() else call.unhold(); true } catch (_: Exception) { false }
    }

    @JvmStatic fun setRoute(name: String): Boolean {
      val service = serviceInstance ?: return false
      val target = when (name.lowercase()) {
        "speaker" -> CallAudioState.ROUTE_SPEAKER
        "earpiece" -> CallAudioState.ROUTE_EARPIECE
        "bluetooth" -> CallAudioState.ROUTE_BLUETOOTH
        "wired" -> CallAudioState.ROUTE_WIRED_HEADSET
        else -> return false
      }
      val audio = service.callAudioState ?: return false
      if (target and audio.supportedRouteMask == 0) return false
      return try { service.setAudioRoute(target); route = target; true } catch (_: Exception) { false }
    }

    @JvmStatic fun playDtmf(digit: String): Boolean {
      val call = primaryCall() ?: return false
      if (digit.length != 1 || digit[0] !in "0123456789*#") return false
      return try { call.playDtmfTone(digit[0]); true } catch (_: Exception) { false }
    }

    @JvmStatic fun answer(): Boolean {
      val call = primaryCall() ?: return false
      if (call.state != Call.STATE_RINGING) return false
      return try { call.answer(android.telecom.VideoProfile.STATE_AUDIO_ONLY); true } catch (_: Exception) { false }
    }

    @JvmStatic fun reject(): Boolean {
      val call = primaryCall() ?: return false
      if (call.state != Call.STATE_RINGING) return false
      return try { call.reject(false, null); true } catch (_: Exception) { false }
    }

    @JvmStatic fun disconnect(): Boolean {
      val call = primaryCall() ?: return false
      if (call.state == Call.STATE_DISCONNECTED) return false
      return try { call.disconnect(); true } catch (_: Exception) { false }
    }

    @JvmStatic fun snapshot(): Map<String, Any?> {
      val call = primaryCall()
      val details = call?.details
      val state = when (call?.state) {
        Call.STATE_NEW -> "new"
        Call.STATE_CONNECTING -> "connecting"
        Call.STATE_DIALING -> "dialing"
        Call.STATE_RINGING -> "ringing"
        Call.STATE_ACTIVE -> "active"
        Call.STATE_HOLDING -> "holding"
        Call.STATE_DISCONNECTING -> "disconnecting"
        Call.STATE_DISCONNECTED -> "disconnected"
        else -> "none"
      }
      val capabilities = details?.callCapabilities ?: 0
      return mapOf(
        "serviceBound" to (serviceInstance != null),
        "callCount" to calls.size,
        "hasLiveCall" to (call != null && call.state != Call.STATE_DISCONNECTED),
        "state" to state,
        "displayName" to details?.callerDisplayName,
        "number" to details?.handle?.schemeSpecificPart,
        "muted" to muted,
        "held" to (call?.state == Call.STATE_HOLDING),
        "canHold" to (capabilities and Call.Details.CAPABILITY_HOLD != 0),
        "audioRoute" to route,
        "supportedAudioRoutes" to (serviceInstance?.callAudioState?.supportedRouteMask ?: 0)
      )
    }
  }
}
