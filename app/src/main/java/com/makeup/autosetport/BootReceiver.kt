package com.makeup.autosetport

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * BroadcastReceiver that listens for the BOOT_COMPLETED action
 * and starts the PortSettingService when the device boots up.
 */
class BootReceiver : BroadcastReceiver() {
    
    companion object {
        private const val TAG = "BootReceiver"
    }
    
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.d(TAG, "Boot completed, starting port setting service")
            
            // Start the service that will set the port
            val serviceIntent = Intent(context, PortSettingService::class.java)
            context.startService(serviceIntent)
        }
    }
} 