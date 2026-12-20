package com.clockstopper.ghostline.telecom

import android.content.Context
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

    Function("setMuted") { muted: Boolean ->
      GhostlineInCallService.setMicrophoneMuted(muted)
    }

    Function("getCallSnapshot") {
      GhostlineInCallService.snapshot()
    }
  }
}
