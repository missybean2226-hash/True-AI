package com.clockstopper.ghostline.telecom

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telecom.TelecomManager
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition

class GhostlineTelecomModule : Module() {
  override fun definition() = ModuleDefinition {
    Name("GhostlineTelecom")
    Function("isDefaultDialer") {
      val context = appContext.reactContext ?: return@Function false
      val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
      telecom?.defaultDialerPackage == context.packageName
    }
    Function("requestDefaultDialer") {
      val activity = appContext.currentActivity ?: return@Function false
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@Function false
      val manager = activity.getSystemService(RoleManager::class.java) ?: return@Function false
      if (!manager.isRoleAvailable(RoleManager.ROLE_DIALER)) return@Function false
      activity.startActivity(manager.createRequestRoleIntent(RoleManager.ROLE_DIALER))
      true
    }
    Function("placeCall") { number: String ->
      val activity = appContext.currentActivity ?: return@Function false
      val context = activity.applicationContext
      val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager ?: return@Function false
      if (telecom.defaultDialerPackage != context.packageName) return@Function false
      val placed = GhostlineInCallService.placeCall(context, number)
      if (!placed) return@Function false
      // Launch from the foreground app activity. Android may block an
      // InCallService from starting an Activity in the background.
      try {
        activity.startActivity(Intent(activity, GhostlineCallActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        })
      } catch (_: Exception) { }
      true
    }
    Function("saveTransferSlots") { slotsJson: String ->
      val context = appContext.reactContext ?: return@Function false
      try {
        org.json.JSONArray(slotsJson)
        context.getSharedPreferences("ghostline_native", Context.MODE_PRIVATE)
          .edit().putString("transfer_slots", slotsJson).apply()
        true
      } catch (_: Exception) { false }
    }
    Function("getTransferSlots") {
      val context = appContext.reactContext ?: return@Function "[]"
      context.getSharedPreferences("ghostline_native", Context.MODE_PRIVATE)
        .getString("transfer_slots", "[]") ?: "[]"
    }
    Function("setMuted") { muted: Boolean -> GhostlineInCallService.setMicrophoneMuted(muted) }
    Function("getCallSnapshot") { GhostlineInCallService.snapshot() }
  }
}
