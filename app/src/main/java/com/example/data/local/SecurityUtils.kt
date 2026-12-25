package com.example.data.local

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object SecurityUtils {
    private val random = SecureRandom()

    fun hashPassword(password: String): String {
        val salt = ByteArray(16)
        random.nextBytes(salt)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val digest = sha256(saltB64, password)
        return "$saltB64:$digest"
    }

    fun verifyPassword(password: String, stored: String): Boolean {
        val parts = stored.split(":")
        if (parts.size != 2) return false
        val expected = sha256(parts[0], password)
        return MessageDigest.isEqual(
            expected.toByteArray(Charsets.UTF_8),
            parts[1].toByteArray(Charsets.UTF_8)
        )
    }

    private fun sha256(salt: String, password: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest("$salt:$password".toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.contains("@") && trimmed.contains(".") && trimmed.length >= 6
    }

    fun isValidMobile(mobile: String): Boolean {
        val digits = mobile.filter { it.isDigit() }
        return digits.length in 10..13
    }

    const val ADMIN_SETUP_CODE = "FARM-ADMIN-2026"
}

object FormatUtils {
    private val inrFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN")).apply {
        maximumFractionDigits = 0
    }
    private val inrDecimalFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN")).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 0
    }
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayDateTime = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
    private val displayDate = SimpleDateFormat("dd MMM yyyy", Locale.US)

    fun formatRupees(amount: Double): String {
        return if (amount % 1.0 == 0.0) inrFormat.format(amount)
        else inrDecimalFormat.format(amount)
    }

    fun formatQty(qty: Double): String {
        return if (qty % 1.0 == 0.0) qty.toInt().toString()
        else String.format(Locale.US, "%.2f", qty).trimEnd('0').trimEnd('.')
    }

    fun todayIso(): String = dateFormat.format(Date())

    fun formatDateTime(millis: Long): String = displayDateTime.format(Date(millis))

    fun formatDate(millis: Long): String = displayDate.format(Date(millis))

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun buildGoogleMapsDirectionsUrl(
        destLat: Double,
        destLng: Double,
        originLat: Double? = null,
        originLng: Double? = null
    ): String {
        val base = "https://www.google.com/maps/dir/?api=1&destination=$destLat,$destLng"
        return if (originLat != null && originLng != null) {
            "$base&origin=$originLat,$originLng"
        } else {
            base
        }
    }

    fun openGoogleMapsDirections(
        context: Context,
        destLat: Double,
        destLng: Double,
        originLat: Double? = null,
        originLng: Double? = null
    ): Boolean {
        return runCatching {
            val url = buildGoogleMapsDirectionsUrl(destLat, destLng, originLat, originLng)
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun dialPhone(context: Context, mobile: String): Boolean {
        return runCatching {
            val clean = mobile.filter { it.isDigit() || it == '+' }
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
