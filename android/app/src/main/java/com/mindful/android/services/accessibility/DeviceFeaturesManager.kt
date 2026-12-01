package com.mindful.android.services.accessibility

import android.content.Context
import android.view.accessibility.AccessibilityNodeInfo
import com.mindful.android.AppConstants.SYSTEM_SETTINGS_PACKAGE
import com.mindful.android.R
import com.mindful.android.data.local.entities.ParentalControlsEntity
import com.mindful.android.domain.parental.HardBlockPolicy
import com.mindful.android.domain.parental.HardLockedSetting
import com.mindful.android.helpers.device.PermissionsHelper
import com.mindful.android.helpers.storage.SharedPrefsHelper
import com.mindful.android.models.Wellbeing
import org.json.JSONObject

class DeviceFeaturesManager(
    private val context: Context,
    private val blockedContentGoBack: () -> Unit,
) {

    /**
     * Checks if a blocked feature is open and applies restrictions.
     *
     * @param packageName The package name of the current app in focus.
     * @param node The root `AccessibilityNodeInfo` of the current screen.
     * @param wellbeing The user's `WellBeingSettings`.
     */
    fun blockFeatures(
        packageName: String,
        node: AccessibilityNodeInfo,
        wellbeing: Wellbeing,
    ) {

        /// Check if blocking is enabled for platforms
        val isFeatureOpen = when (packageName) {
            SYSTEM_SETTINGS_PACKAGE -> isSettingsTamperFeatureOpen(context, node)

            else -> false
        }

        if (isFeatureOpen) {
            blockedContentGoBack.invoke()
        }
    }

    companion object {
        /**
         * Checks if Device Settings features (Admin or Accessibility) are open for mindful.
         */
        private fun isSettingsTamperFeatureOpen(
            context: Context,
            node: AccessibilityNodeInfo,
        ): Boolean {
            if (!shouldBlockSettingsNow(context)) {
                return false
            }

            val appName: String = context.getString(R.string.app_name)

            // Check for Admin section
            val isAdminSectionOpen =
                node.findAccessibilityNodeInfosByViewId("com.android.settings:id/admin_name")
                    .firstOrNull()?.text == appName


            // Check for Accessibility section
            val isAccessibilitySectionOpen =
                node.findAccessibilityNodeInfosByText(context.getString(R.string.accessibility_description))
                    .isNotEmpty() &&
                        node.findAccessibilityNodeInfosByText(appName)
                            .any { it.text == appName }

            return isAdminSectionOpen || isAccessibilitySectionOpen
        }

        fun shouldBlockSettingsNow(context: Context): Boolean {
            val isAdmin = PermissionsHelper.getAndAskAdminPermission(context, false)
            if (!isAdmin) return false
            val raw = SharedPrefsHelper.getSetTamperProtectionJson(context, null)
            val obj = runCatching { JSONObject(raw) }.getOrNull()
                ?: return false
            val parentalHardLockUntil = obj.optLong("parentalHardLockUntilMs", 0L)
            val activeHardBlockUntil = obj.optLong("activeHardBlockUntilMs", 0L)
            val controls = ParentalControlsEntity(
                uninstallWindowTime = obj.optInt("uninstallWindowTime", 0),
                blockUninstallInSettings = obj.optBoolean("blockUninstallInSettings", false),
                hardLockedSettings = if (parentalHardLockUntil > 0L) {
                    mapOf(HardLockedSetting.PARENTAL_CONTROLS.key to parentalHardLockUntil)
                } else {
                    emptyMap()
                },
            )
            return HardBlockPolicy.shouldBlockSystemSettings(
                isAdminGranted = true,
                controls = controls,
                hasActiveHardBlock = HardBlockPolicy.isActive(activeHardBlockUntil),
            )
        }
    }
}