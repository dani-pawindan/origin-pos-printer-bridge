
package com.origin.posprinter

import java.nio.charset.Charset

class EscPosPrinter {

    private val charset = Charset.forName("CP437")

    fun createReceipt(
        storeName: String,
        address: String,
        phone: String,
        transactionId: String,
        items: List<String>,
        total: String,
        payment: String,
        change: String,
        footer: String
    ): ByteArray {

        val output = mutableListOf<Byte>()

        fun add(vararg values: Int) {
            values.forEach {
                output.add(it.toByte())
            }
        }

        fun text(value: String) {
            output.addAll(value.toByteArray(charset).toList())
        }

        add(0x1B, 0x40)       // Initialize
        add(0x1B, 0x61, 0x01) // Center
        add(0x1B, 0x45, 0x01) // Bold

        text("$storeName\n")

        add(0x1B, 0x45, 0x00)
        text("$address\n")
        text("HP: $phone\n")
        text("STRUK PEMBELIAN\n")
        text("No: $transactionId\n")

        add(0x1B, 0x61, 0x00)
        text("--------------------------------\n")

        items.forEach {
            text("$it\n")
        }

        text("--------------------------------\n")
        add(0x1B, 0x45, 0x01)
        text("TOTAL: $total\n")
        add(0x1B, 0x45, 0x00)

        text("Pembayaran: $payment\n")
        text("Kembalian: $change\n")

        add(0x1B, 0x61, 0x01)
        text("\n$footer\n")
        text("Terima kasih\n\n\n")

        add(0x1D, 0x56, 0x00) // Cut paper if supported

        return output.toByteArray()
    }
}
