package com.clockstopper.ghostline.telecom

import android.app.role.RoleManager
import android.content.Context
import android.net.Uri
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
      val roles = activity.getSystemService(RoleManager::class.java) ?: return@Function false
      if (!roles.isRoleAvailable(RoleManager.ROLE_DIALER) || roles.isRoleHeld(RoleManager.ROLE_DIALER)) {
        return@Function false
      }
      activity.startActivityForResult(roles.createRequestRoleIntent(RoleManager.ROLE_DIALER), 811)
      true
    }

    Function("placeCall") { number: String ->
      val context = appContext.reactContext ?: return@Function false
      if (number.isBlank()) return@Function false
      val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager ?: return@Function false
      try {
        telecom.placeCall(Uri.fromParts("tel", number, null), android.os.Bundle())
        true
      } catch (_: SecurityException) {
        false
      } catch (_: Exception) {
        false
      }
    }

    Function("setMuted") { muted: Boolean ->
      GhostlineInCallService.setMicrophoneMuted(muted)
    }

    Function("getCallSnapshot") {
      GhostlineInCallService.snapshot()
    }
  }
}
