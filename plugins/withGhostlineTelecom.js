const { withAndroidManifest } = require("@expo/config-plugins");

const SERVICE_NAME = "com.clockstopper.ghostline.telecom.GhostlineInCallService";
const ACTIVITY_NAME = "com.clockstopper.ghostline.telecom.GhostlineCallActivity";

function withGhostlineTelecom(config) {
  return withAndroidManifest(config, (config) => {
    const manifest = config.modResults.manifest;
    const application = manifest.application?.[0];
    if (!application) throw new Error("GhostlineTelecom: Android application node was not found.");

    manifest["uses-permission"] = manifest["uses-permission"] || [];
    const permissions = [
      "android.permission.CALL_PHONE",
      "android.permission.POST_NOTIFICATIONS",
      "android.permission.USE_FULL_SCREEN_INTENT"
    ];
    permissions.forEach((permission) => {
      if (!manifest["uses-permission"].some((entry) => entry.$?.["android:name"] === permission)) {
        manifest["uses-permission"].push({ $: { "android:name": permission } });
      }
    });

    application.service = application.service || [];
    const existingService = application.service.find((service) => service.$?.["android:name"] === SERVICE_NAME);
    if (!existingService) {
      application.service.push({
        $: {
          "android:name": SERVICE_NAME,
          "android:permission": "android.permission.BIND_INCALL_SERVICE",
          "android:exported": "true"
        },
        "intent-filter": [{ action: [{ $: { "android:name": "android.telecom.InCallService" } }] }],
        "meta-data": [{ $: { "android:name": "android.telecom.IN_CALL_SERVICE_UI", "android:value": "true" } }]
      });
    } else {
      existingService["meta-data"] = [{ $: { "android:name": "android.telecom.IN_CALL_SERVICE_UI", "android:value": "true" } }];
    }

    application.activity = application.activity || [];
    if (!application.activity.some((activity) => activity.$?.["android:name"] === ACTIVITY_NAME)) {
      application.activity.push({
        $: {
          "android:name": ACTIVITY_NAME,
          "android:exported": "false",
          "android:excludeFromRecents": "true",
          "android:showWhenLocked": "true",
          "android:turnScreenOn": "true",
          "android:screenOrientation": "portrait",
          "android:theme": "@android:style/Theme.Material.NoActionBar"
        }
      });
    }

    const mainActivity = application.activity.find((activity) =>
      activity.$?.["android:name"]?.includes("MainActivity")
    );
    if (!mainActivity) throw new Error("GhostlineTelecom: Expo MainActivity was not found.");
    mainActivity["intent-filter"] = mainActivity["intent-filter"] || [];
    const hasDialFilter = mainActivity["intent-filter"].some((filter) =>
      filter.action?.some((action) => action.$?.["android:name"] === "android.intent.action.DIAL")
    );
    if (!hasDialFilter) {
      mainActivity["intent-filter"].push({
        action: [{ $: { "android:name": "android.intent.action.DIAL" } }],
        category: [{ $: { "android:name": "android.intent.category.DEFAULT" } }],
        data: [{ $: { "android:scheme": "tel" } }]
      });
    }
    return config;
  });
}
module.exports = withGhostlineTelecom;
