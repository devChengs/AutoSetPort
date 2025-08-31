package com.makeup.autosetport

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.util.Log
import java.io.DataOutputStream
import java.io.IOException

/**
 * Service responsible for setting the port on device boot.
 * This service requires root access to execute shell commands.
 */
class PortSettingService : Service() {
    
    companion object {
        private const val TAG = "PortSettingService"
    }
    
    override fun onBind(intent: Intent?): IBinder? {
        return null // We don't provide binding
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "Service started")
        
        // Get the saved port from SharedPreferences
        val sharedPreferences = getSharedPreferences(PrefsConstants.PREFS_NAME, Context.MODE_PRIVATE)
        val port = sharedPreferences.getString(PrefsConstants.PORT_KEY, PrefsConstants.DEFAULT_PORT) 
            ?: PrefsConstants.DEFAULT_PORT
        
        // Set the port
        setPort(port)
        
        // Stop the service after setting the port
        stopSelf()
        
        return START_NOT_STICKY
    }
    
    private fun setPort(port: String) {
        try {
            // Execute shell command with root privileges
            val process = Runtime.getRuntime().exec("su")
            val outputStream = DataOutputStream(process.outputStream)
            
            // The actual command to set the port would depend on your specific requirements
            // This is just a placeholder example
            val command = "setprop service.adb.tcp.port $port\n"
            outputStream.writeBytes(command)
            
            // Start/restart the ADB service to apply the port change
            outputStream.writeBytes("stop adbd\n")
            outputStream.writeBytes("start adbd\n")
            
            outputStream.flush()
            outputStream.close()
            
            val exitValue = process.waitFor()
            if (exitValue == 0) {
                Log.d(TAG, "Successfully set port to $port")
            } else {
                Log.e(TAG, "Failed to set port, exit value: $exitValue")
            }
        } catch (e: IOException) {
            Log.e(TAG, "IOException when setting port: ${e.message}")
        } catch (e: InterruptedException) {
            Log.e(TAG, "InterruptedException when setting port: ${e.message}")
        }
    }
} 