package com.arpit.facetouchlock.service

import android.app.admin.DeviceAdminReceiver

/**
 * Enables native double-tap-to-sleep on empty lock screen space via DevicePolicyManager.lockNow().
 */
class LockDeviceAdminReceiver : DeviceAdminReceiver()
