package com.clockstopper.ghostline.telecom

import android.telecom.Call
import android.telecom.InCallService
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Telecom bridge only. Ghostline must not request the default-dialer role until
 * its incoming and ongoing call user interfaces are complete and verified.
 */
class GhostlineInCallService : InCallService() {
  override fun onCallAdded(call: Call) {
    super.onCallAdded(call)
    serviceInstance = this
    managedCalls.addIfAbsent(call)
  }

  override fun onCallRemoved(call: Call) {
    managedCalls.remove(call)
    if (managedCalls.isEmpty()) {
      if (serviceInstance === this) serviceInstance = null
      mutedState = false
    }
    super.onCallRemoved(call)
  }

  override fun onMuteStateChanged(isMuted: Boolean) {
    super.onMuteStateChanged(isMuted)
    mutedState = isMuted
  }

  override fun onDestroy() {
    if (serviceInstance === this) {
      serviceInstance = null
      managedCalls.clear()
      mutedState = false
    }
    super.onDestroy()
  }

  companion object {
    @Volatile private var serviceInstance: GhostlineInCallService? = null
    private val managedCalls = CopyOnWriteArrayList<Call>()
    @Volatile private var mutedState = false

    /**
     * Returns false unless Telecom has actually bound this service and there
     * is a live call to control. No simulated state is reported as success.
     */
    @JvmStatic
    fun setMicrophoneMuted(muted: Boolean): Boolean {
      val service = serviceInstance ?: return false
      val hasLiveCall = managedCalls.any { call ->
        call.state == Call.STATE_ACTIVE ||
          call.state == Call.STATE_DIALING ||
          call.state == Call.STATE_CONNECTING
      }
      if (!hasLiveCall) return false

      service.setMuted(muted)
      mutedState = muted
      return true
    }

    @JvmStatic
    fun snapshot(): Map<String, Any> {
      val hasLiveCall = managedCalls.any { call ->
        call.state == Call.STATE_ACTIVE ||
          call.state == Call.STATE_DIALING ||
          call.state == Call.STATE_CONNECTING
      }
      return mapOf(
        "serviceBound" to (serviceInstance != null),
        "callCount" to managedCalls.size,
        "hasLiveCall" to hasLiveCall,
        "muted" to mutedState
      )
    }
  }
}
