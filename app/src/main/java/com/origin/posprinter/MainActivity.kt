package com.originpos.printerbridge

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.core.app.ActivityCompat
import java.io.OutputStream
import java.util.UUID
import java.util.concurrent.Executors
import android.util.Base64

class MainActivity : Activity() {
    private lateinit var web: WebView
    private val executor = Executors.newSingleThreadExecutor()
    private var socket: BluetoothSocket? = null
    private var output: OutputStream? = null
    private val sppUuid: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private val origin = "https://dani-pawindan.github.io"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        setContentView(web)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.webChromeClient = WebChromeClient()
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                return !url.startsWith("$origin/origin-pos-v4/")
            }
        }
        web.addJavascriptInterface(PrinterBridge(), "OriginPrinter")
        web.loadUrl("https://dani-pawindan.github.io/origin-pos-v4/")
        if (Build.VERSION.SDK_INT >= 31 && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 41)
        }
    }

    inner class PrinterBridge {
        @JavascriptInterface fun listPairedPrinters(): String {
            if (!hasBluetoothPermission()) return "[]"
            return try {
                val adapter = BluetoothAdapter.getDefaultAdapter() ?: return "[]"
                val names = adapter.bondedDevices.map { "{\"name\":\"${escape(it.name ?: "Bluetooth device")}\",\"address\":\"${it.address}\"}" }
                "[${names.joinToString(",")}]"
            } catch (_: Exception) { "[]" }
        }

        @JavascriptInterface fun connect(address: String) {
            if (!hasBluetoothPermission()) { notifyPage("permission", "Izin Bluetooth belum diberikan"); return }
            executor.execute {
                try {
                    closePrinter()
                    val adapter = BluetoothAdapter.getDefaultAdapter() ?: throw Exception("Bluetooth tidak tersedia")
                    val device: BluetoothDevice = adapter.getRemoteDevice(address)
                    val s = device.createRfcommSocketToServiceRecord(sppUuid)
                    adapter.cancelDiscovery()
                    s.connect()
                    socket = s
                    output = s.outputStream
                    notifyPage("connected", device.name ?: address)
                } catch (e: Exception) {
                    closePrinter()
                    notifyPage("error", e.message ?: "Gagal menghubungkan printer")
                }
            }
        }

        @JavascriptInterface fun printBase64(data: String) {
            executor.execute {
                try {
                    val stream = output ?: throw Exception("Printer belum terhubung")
                    val bytes = Base64.decode(data, Base64.DEFAULT)
                    stream.write(bytes)
                    stream.flush()
                    notifyPage("printed", "Data struk dikirim ke printer")
                } catch (e: Exception) {
                    notifyPage("error", e.message ?: "Gagal mencetak")
                }
            }
        }

        @JavascriptInterface fun disconnect() { executor.execute { closePrinter(); notifyPage("disconnected", "Printer terputus") } }
        @JavascriptInterface fun status(): String = if (socket?.isConnected == true) "connected" else "disconnected"
    }

    private fun hasBluetoothPermission(): Boolean = Build.VERSION.SDK_INT < 31 || checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    private fun notifyPage(event: String, message: String) {
        val safe = message.replace("\\", "\\\\").replace("'", "\\'").replace("\n", " ")
        runOnUiThread { web.evaluateJavascript("window.dispatchEvent(new CustomEvent('origin-printer', {detail:{event:'$event',message:'$safe'}}));", null) }
    }

    private fun escape(s: String) = s.replace("\\", "\\\\").replace("\"", "\\\"")
    private fun closePrinter() { try { output?.close() } catch (_: Exception) {}; try { socket?.close() } catch (_: Exception) {}; output = null; socket = null }
    override fun onDestroy() { closePrinter(); executor.shutdown(); web.destroy(); super.onDestroy() }
}
