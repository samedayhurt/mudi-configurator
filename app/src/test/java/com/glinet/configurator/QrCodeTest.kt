package com.glinet.configurator

import androidx.camera.core.ImageProxy
import com.glinet.configurator.presentation.ui.components.decodeQrCode
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.nio.ByteBuffer

class QrCodeTest {

    /** A camera frame whose rows are padded, and whose last row is not. */
    private fun frame(width: Int, height: Int, stride: Int, isDark: (Int, Int) -> Boolean): ImageProxy {
        val bytes = ByteArray(stride * (height - 1) + width) { i ->
            val x = i % stride
            if (x < width && isDark(x, i / stride)) 20 else 230.toByte()
        }
        return mockk {
            every { this@mockk.width } returns width
            every { this@mockk.height } returns height
            every { planes } returns arrayOf(
                mockk {
                    every { rowStride } returns stride
                    every { buffer } returns ByteBuffer.wrap(bytes)
                }
            )
        }
    }

    @Test
    fun `reads a WireGuard QR code from a camera frame`() {
        val text = "[Interface]\nPrivateKey = ${"A".repeat(43)}=\nAddress = 10.0.0.2/32\n" +
            "[Peer]\nPublicKey = ${"B".repeat(43)}=\nAllowedIPs = 0.0.0.0/0\nEndpoint = vpn.example.com:51820"
        val code = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 420, 420)
        val image = frame(640, 480, 704) { x, y -> x in 100 until 520 && y in 30 until 450 && code[x - 100, y - 30] }
        assertEquals(text, decodeQrCode(image))
    }

    @Test
    fun `a frame without a QR code gives nothing`() {
        assertNull(decodeQrCode(frame(640, 480, 640) { _, _ -> false }))
    }
}
