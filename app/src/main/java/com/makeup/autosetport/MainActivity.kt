package com.makeup.autosetport

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.makeup.autosetport.ui.theme.AutoSetPortTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    companion object {
        const val TAG = "MainActivity"
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AutoSetPortTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    PortConfigScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun PortConfigScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val sharedPreferences = context.getSharedPreferences(PrefsConstants.PREFS_NAME, Context.MODE_PRIVATE)
    
    // 获取保存的端口或使用默认值
    val savedPort = sharedPreferences.getString(PrefsConstants.PORT_KEY, PrefsConstants.DEFAULT_PORT) 
        ?: PrefsConstants.DEFAULT_PORT
    var portText by remember { mutableStateOf(savedPort) }
    var isPortValid by remember { mutableStateOf(true) }
    
    // 获取IP地址
    var ipAddress by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    
    // 调试信息
    var showDebugInfo by remember { mutableStateOf(false) }
    var debugInfo by remember { mutableStateOf("") }
    
    // 获取IP地址的函数
    val refreshIpAddress = {
        scope.launch {
            ipAddress = withContext(Dispatchers.IO) {
                NetworkUtils.getDeviceIpAddress(context)
            }
            Log.d(MainActivity.TAG, "刷新IP地址: $ipAddress")
        }
    }
    
    // 在组件首次加载时获取IP地址
    LaunchedEffect(Unit) {
        refreshIpAddress()
    }
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.port_config_title),
            style = MaterialTheme.typography.headlineMedium
        )
        
        // 显示IP地址
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.connection_info),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.ip_address_label),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    
                    Text(
                        text = ipAddress.ifEmpty { stringResource(R.string.ip_address_unknown) },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Button(
                    onClick = { refreshIpAddress() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("刷新IP地址")
                }
                
                // 调试按钮
                TextButton(
                    onClick = {
                        scope.launch {
                            showDebugInfo = !showDebugInfo
                            if (showDebugInfo) {
                                debugInfo = withContext(Dispatchers.IO) {
                                    NetworkUtils.getAllNetworkInterfacesInfo()
                                }
                            }
                        }
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(if (showDebugInfo) "隐藏调试信息" else "显示调试信息")
                }
                
                // 调试信息
                if (showDebugInfo) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = debugInfo,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        OutlinedTextField(
            value = portText,
            onValueChange = { 
                portText = it
                isPortValid = it.isNotEmpty() && it.toIntOrNull() != null && it.toInt() in 1025..65535
            },
            label = { Text(stringResource(R.string.port_label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = !isPortValid,
            supportingText = {
                if (!isPortValid) {
                    Text(stringResource(R.string.port_error))
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Button(
            onClick = {
                if (isPortValid && portText.isNotEmpty()) {
                    // 保存端口到SharedPreferences
                    sharedPreferences.edit().putString(PrefsConstants.PORT_KEY, portText).apply()
                    
                    // 立即启动服务应用端口设置
                    val intent = Intent(context, PortSettingService::class.java)
                    context.startService(intent)
                    
                    Toast.makeText(
                        context, 
                        context.getString(R.string.port_set_success, portText), 
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            enabled = isPortValid && portText.isNotEmpty(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.apply_button))
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = stringResource(R.string.app_description),
            style = MaterialTheme.typography.bodyMedium
        )
        
        Text(
            text = stringResource(R.string.root_warning),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    }
}

@Preview(showBackground = true)
@Composable
fun PortConfigScreenPreview() {
    AutoSetPortTheme {
        PortConfigScreen()
    }
}