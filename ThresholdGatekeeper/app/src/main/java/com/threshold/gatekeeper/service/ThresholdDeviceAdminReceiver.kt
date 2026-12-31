package com.threshold.gatekeeper.service

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent

class ThresholdDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        return "Threshold Uninstall Guard is active to protect your focus during impulsive moments. " +
            "Are you sure you want to remove uninstall protection?"
    }
}
