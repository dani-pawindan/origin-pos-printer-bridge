
package com.origin.posprinter

import android.content.Context

class PrinterConnection(context: Context) {

    private val bluetooth =
        PrinterBluetoothManager(context)

    fun getPrinters() =
        bluetooth.getPairedPrinters()

    fun connect(address: String): Boolean {
        return bluetooth.connect(address)
    }

    fun sendToPrinter(data: ByteArray): Boolean {
        return bluetooth.print(data)
    }

    fun disconnect() {
        bluetooth.disconnect()
    }

    fun isConnected(): Boolean {
        return bluetooth.isConnected()
    }
}
