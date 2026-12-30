package com.example.network

import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder

/**
 * ISO/IEC 18004 QR Code Matrix Generator powered by ZXing Core (Error Correction Level M, UTF-8).
 * Produces 100% standards-compliant, real-camera scannable QR matrices (Versions 1..40) readable by
 * Android Camera, Google Lens, iPhone Camera (iOS Safari), and the in-app CameraX + ZXing scanner.
 */
object QrCodeMatrixGenerator {

    /**
     * Generates a real scannable QR code boolean matrix (`true` = dark module, `false` = light module)
     * without quiet zone (callers add the ISO/IEC 18004 4-module quiet zone when rendering).
     */
    fun generate(text: String): Array<BooleanArray> {
        val safeText = text.ifEmpty { " " }
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val qrCode = Encoder.encode(safeText, ErrorCorrectionLevel.M, hints)
        val byteMatrix = qrCode.matrix
        val width = byteMatrix.width
        val height = byteMatrix.height
        return Array(height) { row ->
            BooleanArray(width) { col ->
                byteMatrix.get(col, row).toInt() == 1
            }
        }
    }
}
