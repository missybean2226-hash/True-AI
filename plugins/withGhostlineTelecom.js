const { withAndroidManifest } = require("@expo/config-plugins");
const SERVICE_NAME = "com.clockstopper.ghostline.telecom.GhostlineInCallService";
const ACTIVITY_NAME = "com.clockstopper.ghostline.telecom.GhostlineCallActivity";
function withGhostlineTelecom(config) {
  return withAndroidManifest(config, (config) => {
    const manifest = config.modResults.manifest;
    const application = manifest.application?.[0];
    if (!application) throw new Error("GhostlineTelecom: Android application node was not found.");
    manifest["uses-permission"] = manifest["uses-permission"] || [];
    ["android.permission.CALL_PHONE","android.permission.POST_NOTIFICATIONS","android.permission.USE_FULL_SCREEN_INTENT"].forEach(permission => {
      if (!manifest["uses-permission"].some(entry => entry.$?.["android:name"] === permission)) {
        manifest["uses-permission"].push({ $: { "android:name": permission } });
      }
    });
    application.service = application.service || [];
    let service = application.service.find(item => item.$?.["android:name"] === SERVICE_NAME);
    if (!service) {
      service = {
        $: { "android:name": SERVICE_NAME, "android:permission": "android.permission.BIND_INCALL_SERVICE", "android:exported": "true" },
        "intent-filter": [{ action: [{ $: { "android:name": "android.telecom.InCallService" } }] }],
        "meta-data": []
      };
      application.service.push(service);
    }
    service["meta-data"] = [
      { $: { "android:name": "android.telecom.IN_CALL_SERVICE_UI", "android:value": "true" } },
      { $: { "android:name": "android.telecom.IN_CALL_SERVICE_CAR_MODE_UI", "android:value": "false" } }
    ];
    application.activity = application.activity || [];
    if (!application.activity.some(item => item.$?.["android:name"] === ACTIVITY_NAME)) {
      application.activity.push({
        $: { "android:name": ACTIVITY_NAME, "android:exported": "false", "android:excludeFromRecents": "true",
          "android:showWhenLocked": "true", "android:turnScreenOn": "true", "android:screenOrientation": "portrait",
          "android:theme": "@android:style/Theme.Material.NoActionBar" }
      });
    }
    const main = application.activity.find(item => item.$?.["android:name"]?.includes("MainActivity"));
    if (!main) throw new Error("GhostlineTelecom: Expo MainActivity was not found.");
    main["intent-filter"] = main["intent-filter"] || [];
    const hasDialWithoutData = main["intent-filter"].some(filter =>
      filter.action?.some(action => action.$?.["android:name"] === "android.intent.action.DIAL") &&
      filter.category?.some(category => category.$?.["android:name"] === "android.intent.category.DEFAULT") &&
      !filter.data?.length
    );
    if (!hasDialWithoutData) main["intent-filter"].push({
      action: [{ $: { "android:name": "android.intent.action.DIAL" } }],
      category: [{ $: { "android:name": "android.intent.category.DEFAULT" } }]
    });
    const hasTelDial = main["intent-filter"].some(filter =>
      filter.action?.some(action => action.$?.["android:name"] === "android.intent.action.DIAL") &&
      filter.category?.some(category => category.$?.["android:name"] === "android.intent.category.DEFAULT") &&
      filter.data?.some(data => data.$?.["android:scheme"] === "tel")
    );
    if (!hasTelDial) main["intent-filter"].push({
      action: [{ $: { "android:name": "android.intent.action.DIAL" } }],
      category: [{ $: { "android:name": "android.intent.category.DEFAULT" } }],
      data: [{ $: { "android:scheme": "tel" } }]
    });
    return config;
  });
}
module.exports = withGhostlineTelecom;
