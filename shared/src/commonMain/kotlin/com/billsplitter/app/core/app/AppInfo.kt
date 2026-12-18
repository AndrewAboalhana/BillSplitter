/**
 * AppInfo
 *
 * Which build is running: platform ("android" / "ios"), numeric build ([versionCode] = Android versionCode,
 * iOS CFBundleVersion) and display name. Passed in by each platform entry point; used by the update check.
 * The default (huge version) means "unknown" → never blocks.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.app

data class AppInfo(val platform: String = "unknown", val versionCode: Int = Int.MAX_VALUE, val versionName: String = "")
