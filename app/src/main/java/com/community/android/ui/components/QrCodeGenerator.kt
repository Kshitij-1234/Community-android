package com.community.android.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

data class ParsedTicketQr(
    val bookingId: String?,
    val checkinCode: String
)

/** Builds the deterministic QR payload stored inside each offline ticket pass. */
fun buildTicketQrPayload(bookingId: String, checkinCode: String): String {
    return "community-checkin:$bookingId:$checkinCode"
}

/** Parses either a full community-checkin QR payload or a plain 6-digit backup code. */
fun parseTicketQrPayload(raw: String): ParsedTicketQr? {
    val trimmed = raw.trim()
    if (trimmed.startsWith("community-checkin:")) {
        val parts = trimmed.split(":")
        if (parts.size == 3 && parts[2].length == 6) {
            return ParsedTicketQr(bookingId = parts[1].takeIf { it.isNotBlank() }, checkinCode = parts[2])
        }
    }
    if (trimmed.length == 6 && trimmed.all { it.isDigit() }) {
        return ParsedTicketQr(bookingId = null, checkinCode = trimmed)
    }
    return null
}

/** Generates an offline QR Bitmap locally via ZXing without any network call. */
fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap {
    val hints = mapOf(EncodeHintType.MARGIN to 1)
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
    val pixels = IntArray(sizePx * sizePx)
    for (y in 0 until sizePx) {
        val rowOffset = y * sizePx
        for (x in 0 until sizePx) {
            pixels[rowOffset + x] = if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE
        }
    }
    return Bitmap.createBitmap(pixels, sizePx, sizePx, Bitmap.Config.ARGB_8888)
}
