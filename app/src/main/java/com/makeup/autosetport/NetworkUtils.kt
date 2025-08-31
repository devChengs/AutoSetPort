package com.makeup.autosetport

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.util.Log
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.Enumeration

/**
 * 网络工具类，用于获取设备IP地址
 */
object NetworkUtils {
    private const val TAG = "NetworkUtils"
    
    /**
     * 获取设备当前的IP地址
     * 优先获取WiFi的IP地址，如果WiFi未连接，则尝试获取移动网络的IP地址
     */
    fun getDeviceIpAddress(context: Context): String {
        Log.d(TAG, "开始获取设备IP地址")
        
        // 首先尝试获取WiFi的IP地址
        val wifiIp = getWifiIpAddress(context)
        if (wifiIp.isNotEmpty()) {
            Log.d(TAG, "获取到WiFi IP地址: $wifiIp")
            return wifiIp
        }
        
        // 如果WiFi未连接，尝试获取其他网络接口的IP地址
        val interfaceIp = getNetworkInterfaceIpAddress()
        Log.d(TAG, "获取到网络接口IP地址: $interfaceIp")
        return interfaceIp
    }
    
    /**
     * 获取WiFi的IP地址
     */
    private fun getWifiIpAddress(context: Context): String {
        try {
            val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            if (!wifiManager.isWifiEnabled) {
                Log.d(TAG, "WiFi未启用")
                return ""
            }
            
            val wifiInfo = wifiManager.connectionInfo
            if (wifiInfo == null || wifiInfo.ipAddress == 0) {
                Log.d(TAG, "WiFi未连接或IP地址无效")
                return ""
            }
            
            val ipInt = wifiInfo.ipAddress
            
            // 转换整数IP地址为字符串格式
            val ipAddress = String.format(
                "%d.%d.%d.%d",
                (ipInt and 0xff),
                (ipInt shr 8 and 0xff),
                (ipInt shr 16 and 0xff),
                (ipInt shr 24 and 0xff)
            )
            
            Log.d(TAG, "WiFi IP地址: $ipAddress")
            return ipAddress
        } catch (e: Exception) {
            Log.e(TAG, "获取WiFi IP地址时出错: ${e.message}")
            e.printStackTrace()
        }
        
        return ""
    }
    
    /**
     * 获取其他网络接口的IP地址
     */
    private fun getNetworkInterfaceIpAddress(): String {
        try {
            val networkInterfaces: Enumeration<NetworkInterface> = NetworkInterface.getNetworkInterfaces()
            Log.d(TAG, "开始遍历网络接口")
            
            // 首先尝试找wlan0接口
            while (networkInterfaces.hasMoreElements()) {
                val networkInterface = networkInterfaces.nextElement()
                val name = networkInterface.name
                
                Log.d(TAG, "检查网络接口: $name, 是否启用: ${networkInterface.isUp}, 是否回环: ${networkInterface.isLoopback}")
                
                // 优先检查wlan0接口（通常是WiFi）
                if (name == "wlan0" && networkInterface.isUp && !networkInterface.isLoopback) {
                    val addresses = networkInterface.inetAddresses
                    while (addresses.hasMoreElements()) {
                        val address = addresses.nextElement()
                        if (!address.isLoopbackAddress && address is Inet4Address) {
                            val ip = address.hostAddress ?: ""
                            Log.d(TAG, "从wlan0获取到IP: $ip")
                            return ip
                        }
                    }
                }
            }
            
            // 重新获取网络接口列表
            val allInterfaces: Enumeration<NetworkInterface> = NetworkInterface.getNetworkInterfaces()
            
            // 然后检查其他接口
            while (allInterfaces.hasMoreElements()) {
                val networkInterface = allInterfaces.nextElement()
                
                // 跳过回环接口、虚拟接口等
                if (networkInterface.isLoopback || !networkInterface.isUp) {
                    continue
                }
                
                Log.d(TAG, "检查其他网络接口: ${networkInterface.name}")
                
                val addresses = networkInterface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val address = addresses.nextElement()
                    
                    // 使用IPv4地址
                    if (!address.isLoopbackAddress && address is Inet4Address) {
                        val ip = address.hostAddress ?: ""
                        Log.d(TAG, "获取到IP: $ip 从接口: ${networkInterface.name}")
                        return ip
                    }
                }
            }
            
            Log.d(TAG, "未找到任何有效的IP地址")
        } catch (e: Exception) {
            Log.e(TAG, "获取网络接口IP地址时出错: ${e.message}")
            e.printStackTrace()
        }
        
        return "未知"
    }
    
    /**
     * 获取所有网络接口信息（用于调试）
     */
    fun getAllNetworkInterfacesInfo(): String {
        val sb = StringBuilder()
        try {
            val networkInterfaces: Enumeration<NetworkInterface> = NetworkInterface.getNetworkInterfaces()
            
            while (networkInterfaces.hasMoreElements()) {
                val networkInterface = networkInterfaces.nextElement()
                sb.append("接口: ${networkInterface.name}\n")
                sb.append("  启用: ${networkInterface.isUp}\n")
                sb.append("  回环: ${networkInterface.isLoopback}\n")
                
                val addresses = networkInterface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val address = addresses.nextElement()
                    sb.append("  地址: ${address.hostAddress}\n")
                    sb.append("    IPv4: ${address is Inet4Address}\n")
                    sb.append("    回环: ${address.isLoopbackAddress}\n")
                }
                sb.append("\n")
            }
        } catch (e: Exception) {
            sb.append("获取网络接口信息出错: ${e.message}")
        }
        
        return sb.toString()
    }
} 