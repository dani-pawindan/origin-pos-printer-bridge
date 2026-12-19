
package com.origin.posprinter

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Context
import java.io.IOException
import java.util.UUID

class PrinterBluetoothManager(context: Context) {

    private val adapter: BluetoothAdapter? =
        (context.getSystemService(Context.BLUETOOTH_SERVICE)
                as android.bluetooth.BluetoothManager).adapter

    private var socket: BluetoothSocket? = null

    private val sppUuid: UUID =
        UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    @SuppressLint("MissingPermission")
    fun getPairedPrinters(): List<BluetoothDevice> {
        return adapter?.bondedDevices
            ?.toList()
            ?: emptyList()
    }

    @SuppressLint("MissingPermission")
    fun connect(address: String): Boolean {
        return try {
            disconnect()

            val device = adapter?.getRemoteDevice(address)
                ?: return false

            val printerSocket =
                device.createRfcommSocketToServiceRecord(sppUuid)

            printerSocket.connect()
            socket = printerSocket

            true
        } catch (e: IOException) {
            disconnect()
            false
        } catch (e: SecurityException) {
            false
        }
    }

    fun print(data: ByteArray): Boolean {
        return try {
            val output = socket?.outputStream ?: return false
            output.write(data)
            output.flush()
            true
        } catch (e: IOException) {
            false
        }
    }

    fun disconnect() {
        try {
            socket?.close()
        } catch (_: IOException) {
        }

        socket = null
    }

    fun isConnected(): Boolean {
        return socket?.isConnected == true
    }
}
