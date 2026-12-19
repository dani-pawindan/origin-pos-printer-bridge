
package com.origin.posprinter

import android.webkit.JavascriptInterface
import android.webkit.WebView

class WebAppBridge(
    private val webView: WebView,
    private val printer: PrinterConnection
) {

    @JavascriptInterface
    fun isPrinterConnected(): Boolean {
        return printer.isConnected()
    }

    @JavascriptInterface
    fun connectPrinter(address: String): Boolean {
        return printer.connect(address)
    }

    @JavascriptInterface
    fun printTest(): Boolean {
        val testData = EscPosPrinter().createReceipt(
            storeName = "ORIGIN POS",
            address = "Tes koneksi printer",
            phone = "",
            transactionId = "TEST-001",
            items = listOf("TES CETAK PRINTER"),
            total = "Rp0",
            payment = "TEST",
            change = "Rp0",
            footer = "Printer berhasil terhubung"
        )

        return printer.sendToPrinter(testData)
    }

    @JavascriptInterface
    fun disconnectPrinter() {
        printer.disconnect()
    }
}
