const { withAndroidManifest } = require("@expo/config-plugins");

const SERVICE_NAME = "com.clockstopper.ghostline.telecom.GhostlineInCallService";

function withGhostlineTelecom(config) {
  return withAndroidManifest(config, (config) => {
    const application = config.modResults.manifest.application?.[0];
    if (!application) {
      throw new Error("GhostlineTelecom: Android application node was not found.");
    }

    application.service = application.service || [];
    const alreadyRegistered = application.service.some(
      (service) => service.$?.["android:name"] === SERVICE_NAME
    );

    if (!alreadyRegistered) {
      application.service.push({
        $: {
          "android:name": SERVICE_NAME,
          "android:permission": "android.permission.BIND_INCALL_SERVICE",
          "android:exported": "true"
        },
        "intent-filter": [
          {
            action: [
              { $: { "android:name": "android.telecom.InCallService" } }
            ]
          }
        ],
        "meta-data": [
          {
            $: {
              "android:name": "android.telecom.IN_CALL_SERVICE_UI",
              "android:value": "false"
            }
          }
        ]
      });
    }

    return config;
  });
}

module.exports = withGhostlineTelecom;
