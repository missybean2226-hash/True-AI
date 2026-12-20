const { withAndroidManifest } = require("@expo/config-plugins");

const SERVICE = "com.clockstopper.ghostline.telecom.GhostlineInCallService";
const CALL_ACTIVITY = "com.clockstopper.ghostline.telecom.GhostlineCallActivity";

function withGhostlineTelecom(config) {
  return withAndroidManifest(config, (config) => {
    const manifest = config.modResults.manifest;
    const application = manifest.application?.[0];
    if (!application) throw new Error("GhostlineTelecom: Android application node was not found.");

    manifest["uses-permission"] = manifest["uses-permission"] || [];
    ["android.permission.POST_NOTIFICATIONS", "android.permission.USE_FULL_SCREEN_INTENT"].forEach((permission) => {
      if (!manifest["uses-permission"].some((item) => item.$?.["android:name"] === permission)) {
        manifest["uses-permission"].push({ $: { "android:name": permission } });
      }
    });

    application.service = application.service || [];
    if (!application.service.some((item) => item.$?.["android:name"] === SERVICE)) {
      application.service.push({
        $: {
          "android:name": SERVICE,
          "android:permission": "android.permission.BIND_INCALL_SERVICE",
          "android:exported": "true"
        },
        "intent-filter": [
          { action: [{ $: { "android:name": "android.telecom.InCallService" } }] }
        ],
        "meta-data": [
          { $: { "android:name": "android.telecom.IN_CALL_SERVICE_UI", "android:value": "true" } }
        ]
      });
    }

    application.activity = application.activity || [];
    if (!application.activity.some((item) => item.$?.["android:name"] === CALL_ACTIVITY)) {
      application.activity.push({
        $: {
          "android:name": CALL_ACTIVITY,
          "android:exported": "false",
          "android:excludeFromRecents": "true",
          "android:launchMode": "singleTop",
          "android:showWhenLocked": "true",
          "android:turnScreenOn": "true",
          "android:theme": "@android:style/Theme.Material.NoActionBar"
        }
      });
    }

    const mainActivity = application.activity.find((item) =>
      item.$?.["android:name"]?.endsWith(".MainActivity")
    );
    if (mainActivity) {
      mainActivity["intent-filter"] = mainActivity["intent-filter"] || [];
      const alreadyHasDial = mainActivity["intent-filter"].some((filter) =>
        (filter.action || []).some((action) => action.$?.["android:name"] === "android.intent.action.DIAL")
      );
      if (!alreadyHasDial) {
        mainActivity["intent-filter"].push({
          action: [{ $: { "android:name": "android.intent.action.DIAL" } }],
          category: [{ $: { "android:name": "android.intent.category.DEFAULT" } }],
          data: [{ $: { "android:scheme": "tel" } }]
        });
      }
    }

    return config;
  });
}

module.exports = withGhostlineTelecom;
